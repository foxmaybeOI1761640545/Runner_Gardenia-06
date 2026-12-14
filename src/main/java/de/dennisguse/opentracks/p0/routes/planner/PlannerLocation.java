package de.dennisguse.opentracks.p0.routes.planner;

/** Monotonic foreground fix policy, independent of Android/recording/BLE. */
public final class PlannerLocation {
    public enum Status { LOCATION_FRESH, LOCATION_CACHED, LOCATION_APPROXIMATE,
        LOCATION_LOW_ACCURACY, LOCATION_TIMEOUT, LOCATION_PERMISSION_DENIED,
        LOCATION_SERVICE_DISABLED, LOCATION_UNAVAILABLE, LOCATION_CANCELLED, LOCATION_REQUESTING }
    public record Fix(RoadGraph.Geo point, float accuracy, String provider, long timeMillis,
                      long elapsedNanos, boolean cached, boolean approximate) {
        public Fix { if(!Float.isFinite(accuracy)||accuracy<=0||provider==null)throw new IllegalArgumentException("Invalid fix"); }
    }
    public static final long MAX_AGE_NANOS=120_000_000_000L;
    public static boolean recent(Fix fix,long nowNanos){return fix!=null&&fix.elapsedNanos()>0&&nowNanos>=fix.elapsedNanos()&&nowNanos-fix.elapsedNanos()<=MAX_AGE_NANOS;}
    public static Status classify(Fix fix,long nowNanos){
        if(!recent(fix,nowNanos))return Status.LOCATION_UNAVAILABLE;
        if(fix.approximate())return Status.LOCATION_APPROXIMATE;
        if(fix.accuracy()>150)return Status.LOCATION_LOW_ACCURACY;
        return fix.cached()?Status.LOCATION_CACHED:Status.LOCATION_FRESH;
    }
    private PlannerLocation(){}
}
