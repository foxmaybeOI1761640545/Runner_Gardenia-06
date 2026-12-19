package de.dennisguse.opentracks.p0.gps;

/** SI units. Policy values are selected from the persisted ActivityType name. */
public record GpsActivityProfile(double speedLimit, double accelerationLimit, double accuracyLimit) {
    public static final GpsActivityProfile WALK = new GpsActivityProfile(5, 3, 25);
    public static final GpsActivityProfile RUN = new GpsActivityProfile(20, 7, 30);
    public static final GpsActivityProfile BIKE = new GpsActivityProfile(35, 9, 30);
    public static final GpsActivityProfile CAR = new GpsActivityProfile(70, 12, 30);

    public static GpsActivityProfile forActivity(String name) {
        return switch (name) {
            case "WALKING" -> WALK;
            case "CYCLING" -> BIKE;
            case "DRIVING", "DRIVING_CAR", "DRIVING_BUS" -> CAR;
            default -> RUN;
        };
    }

    public GpsReadiness.Policy readiness() {
        var base = GpsReadiness.DEFAULT;
        return new GpsReadiness.Policy(accuracyLimit, base.maxAgeNanos(), base.consecutiveFixes(),
                base.stableSpanNanos(), speedLimit, base.timeoutNanos());
    }
}
