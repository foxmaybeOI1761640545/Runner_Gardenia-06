/*
 * Copyright 2008 Google Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 */

package de.dennisguse.opentracks.services;

import de.dennisguse.opentracks.R;

import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.core.app.ServiceCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Duration;
import android.location.Location;
import android.os.SystemClock;
import de.dennisguse.opentracks.p0.gps.GpsReadiness;
import de.dennisguse.opentracks.p0.gps.GpsPreparation;

import de.dennisguse.opentracks.data.ContentProviderUtils;
import de.dennisguse.opentracks.data.models.Distance;
import de.dennisguse.opentracks.data.models.ActivityType;
import de.dennisguse.opentracks.p0.gps.*;
import de.dennisguse.opentracks.p0.data.SessionStore;
import de.dennisguse.opentracks.p0.recording.RecordingSession;
import de.dennisguse.opentracks.data.models.Marker;
import de.dennisguse.opentracks.data.models.Track;
import de.dennisguse.opentracks.data.models.TrackPoint;
import de.dennisguse.opentracks.sensors.GpsStatusValue;
import de.dennisguse.opentracks.services.handlers.TrackPointCreator;
import de.dennisguse.opentracks.settings.PreferencesUtils;

public class TrackRecordingService extends Service implements TrackPointCreator.Callback, SharedPreferences.OnSharedPreferenceChangeListener, TrackRecordingManager.IdleObserver {

    private static final String TAG = TrackRecordingService.class.getSimpleName();

    @VisibleForTesting
    public static final Duration RECORDING_DATA_UPDATE_INTERVAL = Duration.ofSeconds(1);

    public static final RecordingStatus STATUS_DEFAULT = RecordingStatus.notRecording();
    public static final GpsStatusValue STATUS_GPS_DEFAULT = GpsStatusValue.GPS_NONE;

    public TrackPoint getLastStoredTrackPointWithLocation() {
        return trackRecordingManager.getLastStoredTrackPointWithLocation();
    }

    public class Binder extends android.os.Binder {

        private Binder() {
            super();
        }

        public TrackRecordingService getService() {
            return TrackRecordingService.this;
        }
    }

    private final Binder binder = new Binder();

    private final Runnable updateRecordingData = new Runnable() {
        @Override
        public void run() {
            updateRecordingDataWhileRecording();

            TrackRecordingService.this.handler.postDelayed(this, RECORDING_DATA_UPDATE_INTERVAL.toMillis());
        }
    };

    // The following variables are set in onCreate:
    private RecordingStatus recordingStatus;
    private MutableLiveData<RecordingStatus> recordingStatusObservable;
    private MutableLiveData<GpsStatusValue> gpsStatusObservable;
    private MutableLiveData<RecordingData> recordingDataObservable;

    private Handler handler;
    private final MutableLiveData<GpsPreparation> gpsPreparationObservable = new MutableLiveData<>(GpsPreparation.idle());
    private GpsReadiness gpsReadiness;
    private boolean previewBeforePreparation;
    private boolean p0GpsGuard;
    private final java.util.Set<Object> mapGpsOwners=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private boolean previewBeforeMap;
    private boolean foregroundGpsPreview;
    private boolean explicitHeartPreview;

    /** Application visibility is a demand flag, never a second map owner or GPS listener. */
    public void setForegroundGpsPreview(boolean requested) {
        GpsDiagnostics.foreground=requested;
        requested = requested && de.dennisguse.opentracks.util.PermissionRequester.GPS.hasPermission(this);
        if (foregroundGpsPreview == requested) return;
        foregroundGpsPreview = requested;
        if (requested || isRecording() || isAcquiringGps() || !mapGpsOwners.isEmpty()) startSensors();
        else if (explicitHeartPreview && de.dennisguse.opentracks.p0.ble.HeartRateCommands.connectionEnabled(this)
                && de.dennisguse.opentracks.p0.recording.RecordingPermissions.hasBluetooth(this)) startSensors();
        else stopIdleSensors();
    }
    @androidx.annotation.VisibleForTesting public boolean hasForegroundGpsRequest() { return foregroundGpsPreview; }

    /** Visible map lifetime only; never begins a workout, clock or associated HR samples. */
    public void acquireMapGps(Object owner) {
        if (!de.dennisguse.opentracks.util.PermissionRequester.GPS.hasPermission(this))
            throw new SecurityException("Fine location permission required");
        if (mapGpsOwners.isEmpty()) previewBeforeMap=areSensorsStarted()&&!isRecording()&&!isAcquiringGps()
                && (!foregroundGpsPreview || explicitHeartPreview);
        mapGpsOwners.add(owner);
        try { startSensors(); } catch (RuntimeException failure) { mapGpsOwners.remove(owner);throw failure; }
    }
    @androidx.annotation.VisibleForTesting public int mapGpsOwnerCount() { return mapGpsOwners.size(); }

    public void releaseMapGps(Object owner) {
        if (!mapGpsOwners.remove(owner)) return;
        if (isRecording() || isAcquiringGps() || !mapGpsOwners.isEmpty() || foregroundGpsPreview) startSensors();
        else if (previewBeforeMap && de.dennisguse.opentracks.p0.ble.HeartRateCommands.connectionEnabled(this)
                && de.dennisguse.opentracks.p0.recording.RecordingPermissions.hasBluetooth(this)) startSensors();
        else stopIdleSensors();
    }
    private final Runnable gpsPreparationTimeout = () -> {
        GpsPreparation current = gpsPreparationObservable.getValue();
        if (gpsReadiness != null && current != null && current.active())
            gpsPreparationObservable.setValue(new GpsPreparation(GpsPreparation.State.TIMED_OUT, current.startedElapsedNanos()));
    };

    public LiveData<GpsPreparation> getGpsPreparationObservable() { return gpsPreparationObservable; }
    public GpsPreparation getGpsPreparation() { return gpsPreparationObservable.getValue(); }
    public boolean isAcquiringGps() { return gpsReadiness != null; }
    public boolean hasFreshGpsPreview() {
        return areSensorsStarted() && trackPointCreator.getSensorManager().getGpsHandler().hasFreshPreview();
    }
    private ActivityType acquiringType;
    public void setPreviewActivity(ActivityType type) {
        if (!isRecording() && !isAcquiringGps() && areSensorsStarted())
            trackPointCreator.getSensorManager().getGpsHandler().usePreviewProfile(GpsActivityProfile.forActivity(type.name()));
    }

    public void beginGpsAcquisition() {
        beginGpsAcquisition(ActivityType.findByLocalizedString(this,
                de.dennisguse.opentracks.settings.PreferencesUtils.getDefaultActivityTypeLocalized()));
    }
    public void beginGpsAcquisition(ActivityType type) {
        if (isRecording() || isAcquiringGps()) return;
        if (!de.dennisguse.opentracks.util.PermissionRequester.GPS.hasPermission(this))
            throw new SecurityException("Fine location permission required for GPS preparation");
        previewBeforePreparation = areSensorsStarted() && (!foregroundGpsPreview || explicitHeartPreview);
        long started = SystemClock.elapsedRealtimeNanos();
        acquiringType = type;
        gpsReadiness = new GpsReadiness(started, GpsActivityProfile.forActivity(type.name()).readiness());
        GpsDiagnostics.begin(type.name());
        p0GpsGuard = true;
        gpsPreparationObservable.setValue(new GpsPreparation(GpsPreparation.State.ACQUIRING, started));
        try {
            startSensors();
            handler.postDelayed(gpsPreparationTimeout, GpsReadiness.DEFAULT.timeoutNanos() / 1_000_000);
        } catch (RuntimeException failure) {
            cancelGpsAcquisition();
            throw failure;
        }
    }
    public void continueGpsAcquisition() {
        if (!isAcquiringGps()) return;
        GpsPreparation current = getGpsPreparation();
        gpsPreparationObservable.setValue(new GpsPreparation(GpsPreparation.State.ACQUIRING, current.startedElapsedNanos()));
        handler.removeCallbacks(gpsPreparationTimeout);
        handler.postDelayed(gpsPreparationTimeout, GpsReadiness.DEFAULT.timeoutNanos() / 1_000_000);
    }
    public void cancelGpsAcquisition() {
        if (!isAcquiringGps()) return;
        gpsReadiness = null;
        p0GpsGuard = false;
        handler.removeCallbacks(gpsPreparationTimeout);
        gpsPreparationObservable.setValue(GpsPreparation.idle());
        if (foregroundGpsPreview || !mapGpsOwners.isEmpty() || previewBeforePreparation && de.dennisguse.opentracks.p0.recording.RecordingPermissions.hasBluetooth(this))
            startSensors(); // Turns GPS off while preserving an existing explicit HR preview.
        else stopIdleSensors();
    }
    @Override public boolean acceptGpsLocation(Location location, Distance requiredAccuracy) {
        // A previously queued driver callback can arrive after the last GPS
        // request was released, while a binding or HR preview keeps us alive.
        if (!preferenceCallbacksEnabled || !areSensorsStarted()
                || !isRecording() && !isAcquiringGps() && mapGpsOwners.isEmpty() && !foregroundGpsPreview) return false;
        GpsReadiness.Fix fix = new GpsReadiness.Fix(location.getLatitude(), location.getLongitude(),
                location.hasAccuracy() && location.getAccuracy() < requiredAccuracy.toM(),
                location.getAccuracy(), location.getElapsedRealtimeNanos());
        long now = SystemClock.elapsedRealtimeNanos();
        if (gpsReadiness != null) {
            var profile = GpsActivityProfile.forActivity(acquiringType.name());
            if (location.hasSpeed() && (!Float.isFinite(location.getSpeed()) || location.getSpeed() < 0
                    || location.getSpeed() > profile.speedLimit())) {
                GpsDiagnostics.reject(GpsEvent.GPS_SPEED_REJECTED);
                gpsReadiness.add(null, now);
                return false;
            }
            if (!de.dennisguse.opentracks.util.PermissionRequester.GPS.hasPermission(this)) {
                GpsDiagnostics.reject(GpsEvent.GPS_PERMISSION_DENIED);
                cancelGpsAcquisition();
                gpsPreparationObservable.setValue(new GpsPreparation(GpsPreparation.State.UNAVAILABLE, 0));
                return false;
            }
            if (!gpsReadiness.add(fix, now)) {
                if (!GpsReadiness.usable(fix, now, getGpsPreparation().startedElapsedNanos(), profile.readiness()))
                    GpsDiagnostics.reject(GpsDiagnostics.invalid(fix, profile.accuracyLimit()));
                else GpsDiagnostics.event(GpsEvent.GPS_ACQUIRING);
                return false;
            }
            // No workout/clock/raw HR association exists before this exact transition.
            gpsReadiness = null;
            handler.removeCallbacks(gpsPreparationTimeout);
            try {
                if (startNewTrack() == null) throw new IllegalStateException("Unable to begin GPS workout");
            } catch (RuntimeException failure) {
                if (isRecording()) endCurrentTrack();
                p0GpsGuard = false;
                stopIdleSensors();
                gpsPreparationObservable.setValue(new GpsPreparation(GpsPreparation.State.UNAVAILABLE, 0));
                Log.e(TAG, "GPS preparation could not start recording", failure);
                return false;
            }
            gpsPreparationObservable.setValue(GpsPreparation.idle());
            return true; // The newest validated fix initializes the existing recorder.
        }
        if ((p0GpsGuard && isRecording() || !mapGpsOwners.isEmpty() || foregroundGpsPreview && !isRecording()) && !GpsReadiness.usable(fix, now, 0, GpsReadiness.DEFAULT)) {
            GpsDiagnostics.reject(GpsDiagnostics.invalid(fix, 30));
            newGpsStatus(GpsStatusValue.GPS_SIGNAL_BAD);
            return false;
        }
        return true;
    }


    private TrackPointCreator trackPointCreator;
    private TrackRecordingManager trackRecordingManager;

    // Guarded by this, together with lifecycle initialization/teardown and preference callbacks.
    // SharedPreferences can deliver a queued listener snapshot after unregistering it.
    private boolean preferenceCallbacksEnabled;

    private TrackRecordingServiceNotificationManager notificationManager;

    @Override
    public synchronized void onCreate() {
        super.onCreate();
        GpsDiagnostics.service = true;
        Log.d(TAG, "Create");

        handler = new Handler(Looper.getMainLooper());

        recordingStatusObservable = new MutableLiveData<>();
        updateRecordingStatus(STATUS_DEFAULT);
        gpsStatusObservable = new MutableLiveData<>(STATUS_GPS_DEFAULT);
        recordingDataObservable = new MutableLiveData<>(RecordingData.NOT_RECORDING);

        trackPointCreator = new TrackPointCreator(this);
        trackRecordingManager = new TrackRecordingManager(this, trackPointCreator, this, handler);

        notificationManager = new TrackRecordingServiceNotificationManager(this);

        preferenceCallbacksEnabled = true;
        PreferencesUtils.registerOnSharedPreferenceChangeListener(this);
    }

    @Override
    public synchronized void onDestroy() {
        Log.d(TAG, "Destroying");
        // Stop accepting callbacks before releasing any dependency or stopping sensors.
        preferenceCallbacksEnabled = false;
        gpsReadiness = null;
        gpsPreparationObservable.postValue(GpsPreparation.idle());
        PreferencesUtils.unregisterOnSharedPreferenceChangeListener(this);
        if (trackPointCreator != null && trackPointCreator.isStarted()) {
            stopSensors();
        }

        trackPointCreator = null;

        handler.removeCallbacksAndMessages(null); //Some tests do not finish the recording completely
        handler = null;

        trackRecordingManager = null;

        // Reverse order from onCreate
        notificationManager = null;


        recordingStatusObservable = null;
        gpsStatusObservable = null;
        recordingDataObservable = null;

        Log.d(TAG, "Destroyed");
        GpsDiagnostics.service = false;
        super.onDestroy();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!de.dennisguse.opentracks.p0.recording.RecordingPermissions.hasAny(this)) { stopSelf(startId); return START_NOT_STICKY; }
        if (intent == null) {
            Log.i(TAG, "Service got killed and is restarting");

            //Best guess: do we need to resume a recording?
            Track.Id trackId = TrackIdStorage.get(this);
            if(trackId==null) {stopSelf(startId);return START_NOT_STICKY;}
            boolean p0Session = TrackIdStorage.isP0GpsSession(this);
            if (p0Session && !de.dennisguse.opentracks.util.PermissionRequester.GPS.hasPermission(this)) {
                // A retained P0 workout cannot silently resume without GPS just because
                // Bluetooth permission is still granted. Keep the saved workout available.
                TrackIdStorage.unset(this);
                gpsPreparationObservable.setValue(new GpsPreparation(GpsPreparation.State.UNAVAILABLE, 0));
                stopSelf(startId);
                return START_NOT_STICKY;
            }
            if (trackId != null) {
                // System recovery is not an explicit Connect action when automatic retry is off.
                if(!de.dennisguse.opentracks.p0.ble.HeartRateCommands.autoReconnectEnabled(this))
                    de.dennisguse.opentracks.p0.ble.HeartRateCommands.setConnectionEnabled(this,false);
                Log.i(TAG, "After restart: resuming recording for " + trackId);
                resumeTrack(trackId, p0Session);
                if(!isRecording()){TrackIdStorage.unset(this);stopSelf(startId);return START_NOT_STICKY;}
            }
        }
        return START_STICKY;
    }

    @Override
    public Binder onBind(Intent intent) {
        return binder;
    }

    public Track.Id startNewTrack() {
        if (!de.dennisguse.opentracks.p0.recording.RecordingPermissions.hasAny(this)) return null;
        if (isRecording()) {
            Log.w(TAG, "Ignore startNewTrack. Already recording.");
            return null;
        }
        Log.i(TAG, "startNewTrack");

        // Set recording status
        Track.Id trackId = trackRecordingManager.startNewTrack(p0GpsGuard ? acquiringType : null);
        startRecording(trackId);
        return trackId;
    }

    public static Track.Id activeTrackId(android.content.Context context) {return TrackIdStorage.get(context);}

    public void resumeTrack(Track.Id trackId) {
        resumeTrack(trackId, false);
    }

    /** Explicit P0 UI resume; direct legacy recording APIs keep the user's configured GPS. */
    public void resumeP0Track(Track.Id trackId) {
        if (!de.dennisguse.opentracks.util.PermissionRequester.GPS.hasPermission(this))
            throw new SecurityException("Fine location permission required for P0 recording");
        resumeTrack(trackId, true);
    }

    private void resumeTrack(Track.Id trackId, boolean p0Session) {
        if (isRecording()) return;
        if (!de.dennisguse.opentracks.p0.recording.RecordingPermissions.hasAny(this)) return;
        if (!trackRecordingManager.resumeExistingTrack(trackId)) {
            Log.w(TAG, "Cannot resume a non-existing track.");
            return;
        }
        Log.i(TAG, "resumeTrack");
        p0GpsGuard = p0Session;
        startRecording(trackId);
    }

    private void startRecording(Track.Id trackId) {
        TrackIdStorage.set(this, trackId, p0GpsGuard);
        updateRecordingStatus(RecordingStatus.record(trackId));
        if (p0GpsGuard) new SessionStore(this).save(RecordingSession.recover(trackId.id(), true));
        trackRecordingManager.setP0GpsSession(p0GpsGuard);

        // A Bluetooth-only preview may have started before GPS permission was granted.
        // Reopen only GPS when beginning a workout; keep the selected HR connection alive.
        if (areSensorsStarted()) {
            if (p0GpsGuard || !mapGpsOwners.isEmpty() || foregroundGpsPreview) trackPointCreator.beginGpsRecordingSegment();
            trackPointCreator.getSensorManager().getHeartRateHandler().beginRecordingSegment(trackPointCreator.getNow());
        }
        startSensors();
        var activity = trackRecordingManager.recordedType();
        if (activity != null) {
            trackPointCreator.getSensorManager().getGpsHandler().useProfile(GpsActivityProfile.forActivity(activity.name()));
            GpsDiagnostics.recording(activity.name());
        }

        notificationManager.onRecordingStarted(this, recordingStatus.trackId());

        // Update instance variables
        updateRecordingData.run();
        handler.postDelayed(updateRecordingData, RECORDING_DATA_UPDATE_INTERVAL.toMillis());
    }

    public void tryStartSensors() {
        if (!isRecording()&&!isAcquiringGps()&&!de.dennisguse.opentracks.p0.recording.RecordingPermissions.hasBluetooth(this)) {stopSelf();return;}
        Log.i(TAG, "tryStartSensors");
        explicitHeartPreview=true;
        if (!mapGpsOwners.isEmpty()) previewBeforeMap=true; // Explicit existing HR preview command.
        startSensors();
    }

    private synchronized void startSensors() {
        boolean gpsNeeded=isRecording() || isAcquiringGps() || !mapGpsOwners.isEmpty() || foregroundGpsPreview;
        trackPointCreator.getSensorManager().setHeartRateRequested(isRecording() || isAcquiringGps() || explicitHeartPreview);
        // Stop an unneeded preview before restoring the configured GPS source: an idle
        // HR preview must never attempt to connect a user's remote/disabled GPS driver.
        if (!gpsNeeded) trackPointCreator.getSensorManager().setGpsRecording(false);
        var mode = p0GpsGuard && (isRecording() || isAcquiringGps())
                ? de.dennisguse.opentracks.sensors.SensorManager.GpsMode.P0_SESSION
                : (!mapGpsOwners.isEmpty() || foregroundGpsPreview) && !isRecording() && !isAcquiringGps()
                ? de.dennisguse.opentracks.sensors.SensorManager.GpsMode.PREVIEW
                : de.dennisguse.opentracks.sensors.SensorManager.GpsMode.CONFIGURED;
        trackPointCreator.getSensorManager().setGpsMode(mode);
        trackPointCreator.getSensorManager().setGpsRecording(gpsNeeded);
        if (!trackPointCreator.isStarted()) {
            Log.i(TAG, "startSensors");
            trackPointCreator.start(this, handler);
        }
        // Refresh the foreground capabilities after a newly granted GPS/Bluetooth permission.
        ServiceCompat.startForeground(this, TrackRecordingServiceNotificationManager.NOTIFICATION_ID, notificationManager.onSensorsStarted(this,gpsNeeded,isRecording()), de.dennisguse.opentracks.p0.recording.RecordingPermissions.foregroundTypes(this,gpsNeeded));
    }

    public synchronized void stopIdleSensors() {
        explicitHeartPreview=false;
        if (isRecording() || isAcquiringGps()) return;
        if (!mapGpsOwners.isEmpty() || foregroundGpsPreview) { startSensors(); return; }
        if (areSensorsStarted()) stopSensors();
        stopSelf();
    }

    public void closeWorkout(long expected, boolean pause) {
        var journal = new SessionStore(this);
        Long current = journal.recover().trackId();
        if (current == null || current != expected || (isRecording() && recordingStatus.trackId().id() != expected))
            throw new IllegalStateException("Stale workout command");
        if (isRecording()) {
            endCurrentTrack(pause);
        } else {
            if (TrackIdStorage.get(this) != null || pause) throw new IllegalStateException("Pending service recovery");
            journal.save(RecordingSession.recover(expected, false).finish());
        }
    }

    public void endCurrentTrack() { endCurrentTrack(false); }

    private void endCurrentTrack(boolean pause) {
        if (!isRecording()) {
            Log.w(TAG, "Ignore endCurrentTrack. Not recording.");
            return;
        }

        long id = recordingStatus.trackId().id();
        // Keep the active ID and status until the last point and statistics have been written.
        trackRecordingManager.endCurrentTrack();
        updateRecordingStatus(STATUS_DEFAULT);
        stopUpdateRecordingData();
        TrackIdStorage.unset(this);
        if (p0GpsGuard) {
            var saved = RecordingSession.recover(id, false);
            new SessionStore(this).save(pause ? saved : saved.finish());
        }
        p0GpsGuard = false;
        trackRecordingManager.setP0GpsSession(false);

        if (mapGpsOwners.isEmpty() && !foregroundGpsPreview) stopSensors(); else startSensors();
    }

    void stopSensors() {
        trackPointCreator.stop();
        stopForeground(true);
        notificationManager.stop();
        gpsStatusObservable.postValue(STATUS_GPS_DEFAULT);
    }

    public Marker.Id createMarker() {
        if (!isRecording()) {
            return null;
        }

        //TODO This contains some duplication to TrackRecodingActivity's Marker creation
        TrackPoint trackPoint = trackRecordingManager.getLastStoredTrackPointWithLocation();
        if (trackPoint == null) {
            return null;
        }
        Marker marker = new Marker(
                null,
                recordingStatus.trackId(),
                "",
                "",
                "",
                trackPoint.position(),
                null
        );
        return new ContentProviderUtils(this).insertMarker(marker);
    }

    @Override
    public boolean newTrackPoint(TrackPoint trackPoint, Distance thresholdHorizontalAccuracy) {
        if (!isRecording()) {
            Log.w(TAG, "Ignore newTrackPoint. Not recording.");
            return false;
        }

        boolean stored = trackRecordingManager.onNewTrackPoint(trackPoint);
        //TODO Should be done during updateRecordingDataWhileRecording()
        notificationManager.updateTrackPoint(this, trackRecordingManager.getDataForUI(), thresholdHorizontalAccuracy);
        return stored;
    }

    @Override
    public void newGpsStatus(GpsStatusValue gpsStatusValue) {
        Log.i(TAG, "newGpsStatus: " + gpsStatusValue.message);

        if (notificationManager == null) {

            StringWriter writer = new StringWriter();
            Exception e = new RuntimeException("TrackRecording.newGpsStatus() called after onDestroy(); objectID: " + this + " with thread: " + Thread.currentThread());
            e.printStackTrace(new PrintWriter(writer));

            Log.e(TAG, e.getMessage() + " " + writer);
            return;
        }
        notificationManager.updateGPSStatus(getString(gpsStatusValue.message));
        gpsStatusObservable.postValue(gpsStatusValue);
    }

    public synchronized boolean areSensorsStarted() {
        return trackPointCreator != null && trackPointCreator.isStarted();
    }

    public synchronized de.dennisguse.opentracks.sensors.HeartRatePreview getHeartRatePreview() {
        return areSensorsStarted() ? trackPointCreator.getHeartRatePreview()
                : new de.dennisguse.opentracks.sensors.HeartRatePreview(null,de.dennisguse.opentracks.sensors.HeartRateStatus.disconnected());
    }

    @Nullable
    public synchronized de.dennisguse.opentracks.data.models.Position getGpsPreview() {
        return areSensorsStarted() ? trackPointCreator.getSensorManager().getGpsHandler().latestPosition() : null;
    }

    @Deprecated
    @VisibleForTesting
    public TrackPointCreator getTrackPointCreator() {
        return trackPointCreator;
    }

    @Deprecated
    @VisibleForTesting
    public TrackRecordingManager getTrackRecordingManager() {
        return trackRecordingManager;
    }

    public LiveData<GpsStatusValue> getGpsStatusObservable() {
        return gpsStatusObservable;
    }

    public LiveData<RecordingData> getRecordingDataObservable() {
        return recordingDataObservable;
    }

    private void updateRecordingDataWhileRecording() {
        if (!isRecording()) {
            Log.w(TAG, "Currently not recording; cannot update data.");
            return;
        }

        // Compute temporary track statistics using sensorData and update time.
        RecordingData data = trackRecordingManager.getDataForUI();


        recordingDataObservable.postValue(data);
    }

    public void onIdle() {
        // P0 keeps recording local and does not invoke an external text-to-speech engine.
    }

    @VisibleForTesting
    public void stopUpdateRecordingData() {
        handler.removeCallbacks(updateRecordingData);
    }

    public synchronized RecordingStatus getRecordingStatus() { return recordingStatus; }

    public LiveData<RecordingStatus> getRecordingStatusObservable() {
        return recordingStatusObservable;
    }

    private void updateRecordingStatus(RecordingStatus status) {
        Log.i(TAG, "new status " + recordingStatus + " -> " + status);
        recordingStatus = status;
        recordingStatusObservable.postValue(recordingStatus);
    }

    @Deprecated //TODO Should be @VisibleForTesting
    public boolean isRecording() {
        return recordingStatus.isRecording();
    }


    @Override
    public synchronized void onSharedPreferenceChanged(SharedPreferences sharedPreferences, @Nullable String key) {
        if (!preferenceCallbacksEnabled) {
            return;
        }
        trackRecordingManager.onSharedPreferenceChanged(sharedPreferences, key);
        trackPointCreator.onSharedPreferenceChanged(sharedPreferences, key);
        notificationManager.onSharedPreferenceChanged(sharedPreferences, key);
    }
}
