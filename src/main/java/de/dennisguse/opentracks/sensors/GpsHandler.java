package de.dennisguse.opentracks.sensors;

import android.content.SharedPreferences;
import android.location.Location;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;

import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.p0.gps.*;
import de.dennisguse.opentracks.data.models.Distance;
import de.dennisguse.opentracks.data.models.Position;
import de.dennisguse.opentracks.sensors.driver.Driver;
import de.dennisguse.opentracks.sensors.driver.GpsInternal;
import de.dennisguse.opentracks.sensors.driver.SensorType;
import de.dennisguse.opentracks.sensors.sensorData.AggregatorGPS;
import de.dennisguse.opentracks.services.handlers.TrackPointCreator;
import de.dennisguse.opentracks.settings.PreferencesUtils;

@VisibleForTesting(otherwise = VisibleForTesting.PACKAGE_PRIVATE)
public class GpsHandler extends SensorHandler<Location, Position> {

    private final String TAG = GpsHandler.class.getSimpleName();

    //TODO Refactor to just pass information via SensorManager.
    private TrackPointCreator trackPointCreator;

    private GpsStatusManager gpsStatusManager;
    private Distance thresholdHorizontalAccuracy;
    private volatile long latestElapsedNanos;
    private GpsMotionFilter motionFilter = new GpsMotionFilter();
    private GpsMotionFilter previewMotionFilter = new GpsMotionFilter();

    public void useProfile(GpsActivityProfile profile) {
        motionFilter = new GpsMotionFilter(profile);
    }

    private GpsActivityProfile previewProfile = GpsActivityProfile.RUN;
    public void usePreviewProfile(GpsActivityProfile profile) {
        if (previewProfile.equals(profile)) return;
        previewProfile = profile;
        previewMotionFilter = new GpsMotionFilter(profile);
    }

    /** A manual recording boundary can occur while a visible map keeps GPS connected. */
    public void beginRecordingSegment() {
        resetAggregated(); // An idle preview must not become GPS data on a BLE-only update.
        motionFilter.reset();
        segmentAfterReconnect = false;
        recordingFixSeen = false;
    }
    /** A finished workout must not inherit the old pre-workout preview anchor. */
    public void beginPreviewSegment() { previewMotionFilter.reset(); }
    private volatile Position latestRecordingPosition;
    private boolean recordingFixSeen;
    private boolean segmentAfterReconnect;

    private void resetConnectionMotion() {
        // Keep the discontinuity across reset; the first trusted new GPS point
        // must carry it even when BLE notifications arrive in the meantime.
        if (recordingFixSeen && trackPointCreator.isRecording()) segmentAfterReconnect = true;
        motionFilter.reset();
        latestRecordingPosition = null;
        latestElapsedNanos = 0;
        previewMotionFilter.reset();
    }

    public boolean hasFreshPreview() {
        long now = android.os.SystemClock.elapsedRealtimeNanos();
        return latestElapsedNanos > 0 && now >= latestElapsedNanos
                && now - latestElapsedNanos <= de.dennisguse.opentracks.p0.gps.GpsReadiness.DEFAULT.maxAgeNanos();
    }

    private final SharedPreferences.OnSharedPreferenceChangeListener sharedPreferenceChangeListener = (sharedPreferences, key) -> {
        if (PreferencesUtils.isKey(R.string.recording_gps_accuracy_key, key)) {
            thresholdHorizontalAccuracy = PreferencesUtils.getThresholdHorizontalAccuracy();
            if(gpsStatusManager!=null)gpsStatusManager.onRequiredAccuracyChanged(thresholdHorizontalAccuracy);
        }

        if (PreferencesUtils.isKey(R.string.min_sampling_interval_key, key)) {
            if (gpsStatusManager != null) {
                gpsStatusManager.onMinSamplingIntervalChanged(PreferencesUtils.getMinSamplingInterval());
            }

            if (driver != null) {
                driver.updateDriverParameters(getContext(), sensorManager.getHandler());
            }
        }
    };

    public GpsHandler(SensorManager sensorManager, TrackPointCreator trackPointCreator) {
        super(sensorManager);
        this.trackPointCreator = trackPointCreator;
        gpsStatusManager = new GpsStatusManager(sensorManager.getContext(), trackPointCreator::sendGpsStatus, sensorManager.getHandler());

        sharedPreferenceChangeListener.onSharedPreferenceChanged(null, null);
    }

    /** Last actual GPS measurement, with its original timestamp/accuracy; never consumes recording data. */
    public Position latestPosition() {
        Position current = latestRecordingPosition;
        return current;
    }

    @Override
    public void onConnected(String sensorAddress, String sensorName) {
        resetConnectionMotion();
        super.onConnected(sensorAddress, sensorName);
        gpsStatusManager.onGpsEnabled();
        gpsStatusManager.start();
    }

    @Override
    public void onDisconnected() {
        resetConnectionMotion();
        super.onDisconnected();
        gpsStatusManager.stop();
    }

    @Override
    public void onSensorDeactivated() {
        resetConnectionMotion();
        super.onSensorDeactivated();
        gpsStatusManager.onGpsDisabled();
    }

    @Override
    public void onDataReceived(Location location) {
        // Unregistering a driver cannot turn an already queued callback into
        // data for a new sensor lifetime, including rapid foreground re-entry.
        if (aggregator == null || sensorManager.getGpsHandler() != this) return;
        GpsDiagnostics.raw(location);
        if (!trackPointCreator.acceptGpsLocation(location, thresholdHorizontalAccuracy)) return;

        // Keep the status path honest: invalid/weak fixes remain visible as GPS warnings,
        // but they are never sent to the recorder or motion filter.
        Position rawPosition = Position.of(location, trackPointCreator.getNow());

        if (!rawPosition.hasValidLocation()) {
            GpsDiagnostics.reject(GpsEvent.GPS_INVALID_COORDINATES);
            Log.w(TAG, "Ignore newTrackPoint. Location is invalid.");
            return;
        }
        if (!rawPosition.fulfillsAccuracy(thresholdHorizontalAccuracy)) {
            GpsDiagnostics.reject(GpsEvent.GPS_LOW_ACCURACY);
            Log.d(TAG, "Ignore newTrackPoint. Poor accuracy.");
            return;
        }

        Location recordingLocation = location;
        if (sensorManager.isMapGpsPreview() && !trackPointCreator.isRecording() && location.getElapsedRealtimeNanos() > 0) {
            var filtered = previewMotionFilter.update(new GpsMotionFilter.Fix(
                    location.getLatitude(), location.getLongitude(), location.hasAccuracy(), location.getAccuracy(),
                    location.hasSpeed(), location.hasSpeed() ? location.getSpeed() : Double.NaN,
                    location.getElapsedRealtimeNanos(),
                    location.hasSpeedAccuracy() ? location.getSpeedAccuracyMetersPerSecond() : Double.NaN));
            if (!filtered.accepted()) {
                GpsDiagnostics.reject(previewMotionFilter.decision());
                trackPointCreator.sendGpsStatus(GpsStatusValue.GPS_SIGNAL_BAD);
                return;
            }
            recordingLocation = new Location(location);
            recordingLocation.setLatitude(filtered.latitude());
            recordingLocation.setLongitude(filtered.longitude());
        }
        // P0's acquisition guard already rejects live fixes without monotonic
        // metadata. Untimed legacy Locations have no such time axis: never
        // substitute callback arrival time and infer a bogus movement interval.
        if (trackPointCreator.isRecording() && location.getElapsedRealtimeNanos() > 0) {
            long elapsed = location.getElapsedRealtimeNanos();
            GpsMotionFilter.Result filtered = motionFilter.update(new GpsMotionFilter.Fix(
                    location.getLatitude(), location.getLongitude(),
                    location.hasAccuracy(), location.getAccuracy(),
                    location.hasSpeed(), location.hasSpeed() ? location.getSpeed() : Double.NaN,
                    elapsed, location.hasSpeedAccuracy() ? location.getSpeedAccuracyMetersPerSecond() : Double.NaN));
            if (!filtered.accepted()) {
                GpsDiagnostics.reject(motionFilter.decision());
                trackPointCreator.sendGpsStatus(GpsStatusValue.GPS_SIGNAL_BAD);
                return;
            }

            recordingLocation = new Location(location);
            recordingLocation.setLatitude(filtered.latitude());
            recordingLocation.setLongitude(filtered.longitude());
            if (location.hasSpeed() && filtered.hasSpeed() && filtered.speedMetersPerSecond() == 0)
                recordingLocation.setSpeed(0);
            // Missing measurements stay missing in SQLite. History marks its own estimates.
            if (filtered.segmentStart() || segmentAfterReconnect) trackPointCreator.requestAutomaticSegmentStart();
            segmentAfterReconnect = false;
            recordingFixSeen = true;
        }

        GpsDiagnostics.accept(trackPointCreator.isRecording() && motionFilter.decision() == GpsEvent.GPS_RECOVERED);
        Position position = Position.of(recordingLocation, trackPointCreator.getNow());
        latestRecordingPosition = position;
        long elapsed = recordingLocation.getElapsedRealtimeNanos();
        latestElapsedNanos = elapsed > 0 ? elapsed : android.os.SystemClock.elapsedRealtimeNanos();
        gpsStatusManager.onNewTrackPoint(position);
        // The acquisition guard can publish BAD directly while the status
        // manager still remembers FIX. An accepted fresh measurement must
        // explicitly clear that warning, including after invalid metadata.
        trackPointCreator.sendGpsStatus(GpsStatusValue.GPS_SIGNAL_FIX);
        super.onDataReceived(recordingLocation);
    }

    @NonNull
    @Override
    protected Driver createDriverInternal() {
        return new GpsInternal(this, this::samplingIntervalMillis);
    }

    @NonNull
    @Override
    protected AggregatorGPS createAggregator(String sensorAddress, String sensorName) {
        return new AggregatorGPS(sensorAddress, sensorName);
    }

    long samplingIntervalMillis() { return sensorManager.usesInternalOneHzGps() ? 1000L : PreferencesUtils.getMinSamplingInterval().toMillis(); }

    @Override
    protected String getSensorAddress() {
        return sensorManager.usesInternalOneHzGps() ? SensorType.INTERNAL.getPreferenceValue() : super.getSensorAddress();
    }

    @Override
    protected int getSensorPreferenceKey() {
        return R.string.settings_sensor_gps_key;
    }

    @Override
    protected String getSensorPreferenceDefaultValue() {
        return SensorType.INTERNAL.getPreferenceValue();
    }
}
