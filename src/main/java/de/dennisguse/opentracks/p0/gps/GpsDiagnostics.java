package de.dennisguse.opentracks.p0.gps;

import android.location.Location;
import android.os.SystemClock;
import java.util.EnumMap;
import static de.dennisguse.opentracks.p0.gps.GpsEvent.*;

/** In-memory counters only. No latitude, longitude, track name or device identifiers. */
public final class GpsDiagnostics {
    private GpsDiagnostics() {}
    private static final EnumMap<GpsEvent,Long> rejected = new EnumMap<>(GpsEvent.class);
    private static GpsEvent status = GPS_ACQUIRING;
    private static long started;
    private static long first, raw, valid, callbacks, accepted, writes, dbErrors, map;
    private static float speed, speedAccuracy, accuracy;
    private static String profile = "preview";
    private static boolean recovering;
    public static volatile boolean service, foreground;
    public static volatile String satellites = "GNSS unavailable", export = "—";
    public static volatile int ttff = -1;

    public static synchronized void begin(String activity) {
        rejected.clear();
        started = SystemClock.elapsedRealtime();
        speed = speedAccuracy = accuracy = Float.NaN;
        first = raw = valid = callbacks = accepted = writes = dbErrors = map = 0;
        status = GPS_ACQUIRING;
        recovering = false;
        profile = activity;
    }
    public static synchronized void recording(String activity) { profile = activity; }
    public static synchronized void event(GpsEvent value) { status = value; }
    public static synchronized void raw(Location location) {
        long now = SystemClock.elapsedRealtime();
        if (raw > 0 && now - raw > 15000) recovering = true;
        if (callbacks++ == 0) first = now;
        raw = now;
        status = recovering ? GPS_RECOVERING : GPS_RAW_FIX_RECEIVED;
        accuracy = location.hasAccuracy() ? location.getAccuracy() : Float.NaN;
        speed = location.hasSpeed() ? location.getSpeed() : Float.NaN;
        speedAccuracy = location.hasSpeedAccuracy() ? location.getSpeedAccuracyMetersPerSecond() : Float.NaN;
    }
    public static GpsEvent invalid(GpsReadiness.Fix f, double limit) {
        if (!Double.isFinite(f.latitude()) || Math.abs(f.latitude()) > 90
                || !Double.isFinite(f.longitude()) || Math.abs(f.longitude()) > 180) return GPS_INVALID_COORDINATES;
        if (!f.hasAccuracy() || !Double.isFinite(f.accuracyMeters()) || f.accuracyMeters() < 0
                || f.accuracyMeters() > limit) return GPS_LOW_ACCURACY;
        return GPS_STALE_FIX;
    }
    public static synchronized void accept(boolean segment) {
        status = segment || recovering ? GPS_RECOVERED : GPS_FIX_ACCEPTED;
        recovering = false;
        valid = SystemClock.elapsedRealtime();
        accepted++;
    }
    public static synchronized void reject(GpsEvent reason) {
        status = reason;
        rejected.merge(reason,1L,Long::sum);
    }
    public static synchronized void stored() { writes++; }
    public static synchronized void displayed() { map = valid; }
    public static synchronized void storageError() { dbErrors++; status = GPS_STORAGE_FAILURE; }
    public static synchronized GpsEvent state() {
        if (dbErrors > 0) return GPS_STORAGE_FAILURE;
        if (status == GPS_PROVIDER_DISABLED || status == GPS_PERMISSION_DENIED || status == GPS_STORAGE_FAILURE) return status;
        long gap = SystemClock.elapsedRealtime() - raw;
        if (raw == 0) return started > 0 && SystemClock.elapsedRealtime() - started > 5000 ? GPS_NO_CALLBACK : status;
        if (gap > 15000) return GPS_SIGNAL_LOST;
        if (gap > 5000) return GPS_NO_CALLBACK;
        return status;
    }
    public static synchronized String report() {
        return "GNSS Diagnostics\n" + profile + " · " + state() + "\n" + GpsActivityProfile.forActivity(profile)
                + "\nservice=" + service + " foreground=" + foreground + "\n" + satellites + "\nTTFF ms=" + ttff
                + "\nElapsed ms · raw=" + raw + " accepted=" + valid + " map=" + map
                + "\nHz=" + (raw > first ? 1000d*(callbacks-1)/(raw-first) : 0)
                + "\nspeed m/s=" + speed + " ±" + speedAccuracy + " accuracy m=" + accuracy
                + "\ncallbacks=" + callbacks + " accepted=" + accepted + " rejected=" + rejected
                + "\nDB GPS=" + writes + " errors=" + dbErrors + "\nGPX=" + export;
    }
}
