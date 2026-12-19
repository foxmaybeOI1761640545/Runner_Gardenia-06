package de.dennisguse.opentracks.sensors.driver;

import android.content.Context;
import android.location.GnssStatus;
import de.dennisguse.opentracks.BuildConfig;
import de.dennisguse.opentracks.p0.gps.GpsDiagnostics;
import de.dennisguse.opentracks.p0.gps.GpsEvent;
import android.location.Location;
import android.location.LocationManager;
import android.os.Handler;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;
import androidx.core.location.LocationListenerCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.core.location.LocationRequestCompat;

import de.dennisguse.opentracks.settings.PreferencesUtils;
import de.dennisguse.opentracks.util.PermissionRequester;

public class GpsInternal implements Driver {

    private static final String TAG = GpsInternal.class.getSimpleName();

    public static final String LOCATION_PROVIDER = LocationManager.GPS_PROVIDER;

    @VisibleForTesting
    public final LocationListenerCompat locationListenerCompat = new LocationListenerCompat() {
        @Override
        public void onLocationChanged(@NonNull Location location) {
            driverObserver.onDataReceived(location);
        }

        @Override
        public void onProviderEnabled(@NonNull String provider) {
            driverObserver.onConnected(null, provider);
        }

        @Override
        public void onProviderDisabled(@NonNull String provider) {
            GpsDiagnostics.event(GpsEvent.GPS_PROVIDER_DISABLED);
            driverObserver.onSensorDeactivated();
        }
    };

    private final GnssStatus.Callback sky = new GnssStatus.Callback() {
        @Override public void onFirstFix(int millis) { GpsDiagnostics.ttff = millis; }
        @Override public void onSatelliteStatusChanged(GnssStatus status) {
            int used = 0, gps = 0, beidou = 0, galileo = 0, glonass = 0;
            double cn = 0;
            int n = status.getSatelliteCount();
            for (int i=0; i<n; i++) {
                if (status.usedInFix(i)) used++;
                cn += status.getCn0DbHz(i);
                switch (status.getConstellationType(i)) {
                    case GnssStatus.CONSTELLATION_GPS -> gps++;
                    case GnssStatus.CONSTELLATION_BEIDOU -> beidou++;
                    case GnssStatus.CONSTELLATION_GALILEO -> galileo++;
                    case GnssStatus.CONSTELLATION_GLONASS -> glonass++;
                }
            }
            GpsDiagnostics.satellites = "visible=" + n + " used=" + used + " GPS=" + gps + " BeiDou=" + beidou
                    + " Galileo=" + galileo + " GLONASS=" + glonass + " mean C/N0 dB-Hz=" + (n==0 ? "—" : Math.round(cn/n));
        }
    };
    // Keep optional GNSS binder calls out of the service lifecycle on the main thread.
    // Serialize register/unregister even if the provider reconnects immediately.
    private static final java.util.concurrent.Executor SKY_OPERATIONS =
            java.util.concurrent.Executors.newSingleThreadExecutor();
    private volatile int generation;
    private boolean observing; // only on SKY_OPERATIONS

    @SuppressWarnings({"MissingPermission"})
    private void observeSky(LocationManager manager, Handler handler) {
        int token = ++generation;
        handler.post(() -> {
            if (token != generation) return;
            SKY_OPERATIONS.execute(() -> {
                if (token != generation || observing) return;
                try {
                    observing = manager.registerGnssStatusCallback(sky, handler);
                } catch (RuntimeException unavailable) {
                    GpsDiagnostics.satellites = "GNSS unavailable";
                }
            });
        });
    }

    private void stopSky(LocationManager manager) {
        generation++;
        SKY_OPERATIONS.execute(() -> {
            if (!observing) return;
            try {
                manager.unregisterGnssStatusCallback(sky);
            } catch (RuntimeException unavailable) {
                GpsDiagnostics.satellites = "GNSS unavailable";
            } finally {
                observing = false;
            }
        });
    }
    private final DriverObserver<Location> driverObserver;
    private final java.util.function.LongSupplier intervalMillis;

    @VisibleForTesting
    public LocationManager locationManager;

    public GpsInternal(DriverObserver<Location> driverObserver) {
        this(driverObserver, () -> PreferencesUtils.getMinSamplingInterval().toMillis());
    }

    public GpsInternal(DriverObserver<Location> driverObserver, java.util.function.LongSupplier intervalMillis) {
        this.driverObserver = driverObserver;
        this.intervalMillis = intervalMillis;
    }

    @Override
    public void connect(Context context, Handler handler, String address) {
        locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);

        if (!LocationManagerCompat.hasProvider(locationManager, LOCATION_PROVIDER)) {
            GpsDiagnostics.event(GpsEvent.GPS_PROVIDER_DISABLED);
            Log.e(TAG, "Device doesn't have GPS.");
            return;
        }

        if (PermissionRequester.GPS.hasPermission(context)) {
            try {
                Log.i(TAG, "Register for location updates");
                driverObserver.onConnected(null, null);
                LocationManagerCompat.requestLocationUpdates(locationManager, LOCATION_PROVIDER, createLocationRequest(), handler::post, locationListenerCompat);
                if (BuildConfig.ROUTING_LAB) observeSky(locationManager, handler);
                if (!locationManager.isProviderEnabled(LOCATION_PROVIDER)) GpsDiagnostics.event(GpsEvent.GPS_PROVIDER_DISABLED);
                return;
            } catch (SecurityException e) {
                Log.e(TAG, "Could not register location listener; permissions not granted.", e);
            }
        }

        GpsDiagnostics.event(GpsEvent.GPS_PERMISSION_DENIED);
        driverObserver.onDisconnected();
    }

    @SuppressWarnings({"MissingPermission"})
    @Override
    public void updateDriverParameters(Context context, Handler handler) {
        if (!isConnected()) return;

        Log.i(TAG, "Update for location updates");
        driverObserver.onConnected(null, null);
        LocationManagerCompat.requestLocationUpdates(locationManager, LOCATION_PROVIDER, createLocationRequest(), handler::post, locationListenerCompat);
    }

    @SuppressWarnings({"MissingPermission"})
    @Override
    public void disconnect() {
        if (!isConnected()) return;

        if (BuildConfig.ROUTING_LAB) stopSky(locationManager);
        LocationManagerCompat.removeUpdates(locationManager, locationListenerCompat);

        locationManager = null;
        driverObserver.onDisconnected();
    }

    @Override
    public boolean isConnected() {
        return locationManager != null;
    }

    @VisibleForTesting
    public LocationRequestCompat createLocationRequest() {
        return new LocationRequestCompat.Builder(intervalMillis.getAsLong())
                .setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY)
                .setMaxUpdateDelayMillis(0)
                .build();
    }
}
