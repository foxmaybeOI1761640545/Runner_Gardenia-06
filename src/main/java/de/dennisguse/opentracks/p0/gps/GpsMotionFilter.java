package de.dennisguse.opentracks.p0.gps;

/**
 * Stateful, transport-independent GPS quality and motion filter.
 *
 * It preserves one-Hz samples while stationary, but pins their coordinates to a stable
 * anchor so GNSS drift cannot inflate distance. Motion transitions use hysteresis; isolated
 * jumps are rejected and a persistent relocation starts a new automatic track segment.
 */
public final class GpsMotionFilter {
    public static final double STOP_SPEED_MPS = 0.4;
    public static final double START_SPEED_MPS = 0.9;
    public static final double MIN_DISPLAY_SPEED_MPS = 0.3;

    private static final double SLOW_START_SPEED_MPS = 0.45;
    private static final double STOP_RADIUS_METERS = 3.0;
    private static final double START_RADIUS_METERS = 4.0;
    private static final double START_WITHOUT_SPEED_METERS = 10.0;
    private static final long START_WITHOUT_SPEED_NANOS = 5_000_000_000L;
    private static final long MAX_FIX_GAP_NANOS = 15_000_000_000L;
    private final GpsActivityProfile policy;
    private GpsEvent decision = GpsEvent.GPS_ACQUIRING;
    private Fix penultimate;

    public GpsMotionFilter() { this(GpsActivityProfile.RUN); }
    public GpsMotionFilter(GpsActivityProfile policy) { this.policy = policy; }
    public synchronized GpsEvent decision() { return decision; }

    private Result reject(GpsEvent reason) {
        decision = reason;
        return Result.rejected();
    }
    private static final double BASE_JUMP_ALLOWANCE_METERS = 8.0;
    private static final double MAX_ACCURACY_ALLOWANCE_METERS = 15.0;
    private static final int STOP_CONFIRMATION_FIXES = 4;
    private static final int START_CONFIRMATION_FIXES = 2;
    private static final int MAX_JUMP_REJECTIONS = 3;

    private enum State { UNKNOWN, STATIONARY, MOVING }

    public record Fix(double latitude, double longitude, boolean hasAccuracy, double accuracyMeters,
                      boolean hasSpeed, double speedMetersPerSecond, long elapsedRealtimeNanos,
                      double speedAccuracy) {
        public Fix(double lat, double lon, boolean accurate, double accuracy, boolean speed,
                   double mps, long elapsed) {
            this(lat, lon, accurate, accuracy, speed, mps, elapsed, Double.NaN);
        }
        boolean trustedSpeed() {
            return hasSpeed && (Double.isNaN(speedAccuracy) || (speedAccuracy >= 0 && speedAccuracy <= 3));
        }
    }

    public record Result(boolean accepted, boolean stationary, double latitude, double longitude,
                         boolean hasSpeed, double speedMetersPerSecond, boolean segmentStart) {
        private static Result rejected() {
            return new Result(false, false, Double.NaN, Double.NaN, false, Double.NaN, false);
        }
    }

    private State state = State.UNKNOWN;
    private Fix previous;
    private Fix stationaryAnchor;
    private Fix stopCandidateStart;
    private int lowSpeedFixes;
    private int startFixes;
    private int jumpRejections;
    private Fix relocationCandidate;
    private long lastSeenNanos;

    public synchronized Result update(Fix fix) {
        GpsEvent invalid = validate(fix);
        if (invalid != null) return reject(invalid);
        if (fix.elapsedRealtimeNanos() <= lastSeenNanos)
            return reject(fix.elapsedRealtimeNanos() == lastSeenNanos ? GpsEvent.GPS_DUPLICATE : GpsEvent.GPS_TIME_REVERSED);
        decision = GpsEvent.GPS_FIX_ACCEPTED;
        long receivedGap = lastSeenNanos == 0 ? 0 : fix.elapsedRealtimeNanos() - lastSeenNanos;
        lastSeenNanos = fix.elapsedRealtimeNanos();

        boolean segmentStart = false;
        double distanceFromPrevious = 0;
        double secondsFromPrevious = 0;
        if (previous != null) {
            long gapNanos = fix.elapsedRealtimeNanos() - previous.elapsedRealtimeNanos();
            if (gapNanos <= 0) return Result.rejected();
            if (receivedGap > MAX_FIX_GAP_NANOS) {
                resetState();
                segmentStart = true;
            } else {
                secondsFromPrevious = gapNanos / 1_000_000_000.0;
                distanceFromPrevious = distanceMeters(previous, fix);
                double accuracyAllowance = Math.min(MAX_ACCURACY_ALLOWANCE_METERS,
                        previous.accuracyMeters() + fix.accuracyMeters());
                // A run of rejected updates is not a period of GPS silence.
                // Do not let its growing age eventually legitimize an arbitrary jump.
                double plausibilitySeconds = jumpRejections > 0
                        ? Math.min(secondsFromPrevious, Math.max(3, receivedGap / 1_000_000_000.0))
                        : secondsFromPrevious;
                double allowed = Math.max(BASE_JUMP_ALLOWANCE_METERS, accuracyAllowance)
                        + policy.speedLimit() * plausibilitySeconds;
                GpsEvent reason = distanceFromPrevious > allowed ? GpsEvent.GPS_JUMP_REJECTED
                        : dynamics(previous, fix, secondsFromPrevious, distanceFromPrevious, accuracyAllowance);
                if (reason != null) {
                    // Count a relocation only when the rejected fixes themselves form
                    // a credible local sequence. Three unrelated jumps are not a new track.
                    if (relocationCandidate == null || !consistent(relocationCandidate, fix)) {
                        jumpRejections = 1;
                    } else {
                        jumpRejections++;
                    }
                    relocationCandidate = fix;
                    if (jumpRejections < MAX_JUMP_REJECTIONS) return reject(reason);
                    // Three consecutive, spatially consistent fixes at a new location are
                    // treated as a real relocation. The recorder marks a segment boundary.
                    resetState();
                    segmentStart = true;
                } else {
                    jumpRejections = 0;
                    relocationCandidate = null;
                }
            }
        }

        lastSeenNanos = fix.elapsedRealtimeNanos();
        penultimate = previous;
        if (segmentStart) decision = GpsEvent.GPS_RECOVERED;
        double observedSpeed = fix.trustedSpeed() ? fix.speedMetersPerSecond()
                : previous != null && secondsFromPrevious > 0
                ? distanceFromPrevious / secondsFromPrevious : Double.NaN;

        if (state == State.UNKNOWN) {
            state = Double.isFinite(observedSpeed) && observedSpeed >= START_SPEED_MPS
                    ? State.MOVING : State.STATIONARY;
            stationaryAnchor = state == State.STATIONARY ? fix : null;
            previous = fix;
            return state == State.STATIONARY ? stationary(fix, segmentStart)
                    : moving(fix, observedSpeed, segmentStart);
        }

        if (state == State.STATIONARY) {
            double fromAnchor = distanceMeters(stationaryAnchor, fix);
            boolean movementEvidence;
            if (fix.trustedSpeed()) {
                movementEvidence = observedSpeed >= START_SPEED_MPS
                        || (observedSpeed >= SLOW_START_SPEED_MPS
                        && fromAnchor >= Math.max(START_RADIUS_METERS,
                        Math.min(10, stationaryAnchor.accuracyMeters() + fix.accuracyMeters())));
            } else {
                movementEvidence = (policy.equals(GpsActivityProfile.CAR) && fromAnchor > 2 * Math.max(8, fix.accuracyMeters()))
                        || fromAnchor >= START_WITHOUT_SPEED_METERS
                        && fix.elapsedRealtimeNanos() - stationaryAnchor.elapsedRealtimeNanos()
                        >= START_WITHOUT_SPEED_NANOS;
            }
            startFixes = movementEvidence ? startFixes + 1 : 0;
            previous = fix;
            if (startFixes >= START_CONFIRMATION_FIXES) {
                state = State.MOVING;
                stationaryAnchor = null;
                startFixes = 0;
                return moving(fix, observedSpeed, segmentStart);
            }
            return stationary(stationaryAnchor, segmentStart);
        }

        boolean slow = Double.isFinite(observedSpeed) && observedSpeed <= STOP_SPEED_MPS;
        if (slow) {
            if (stopCandidateStart == null) stopCandidateStart = previous;
            // Hold coordinates during stop confirmation as well. If motion
            // resumes, the next trusted point recovers the short displacement;
            // a stopped runner never accumulates the confirmation jitter.
            lowSpeedFixes++;
            if (distanceMeters(stopCandidateStart, fix) > STOP_RADIUS_METERS) {
                stopCandidateStart = fix;
                lowSpeedFixes = 1;
            }
            previous = fix;
            if (lowSpeedFixes >= STOP_CONFIRMATION_FIXES) {
                state = State.STATIONARY;
                stationaryAnchor = stopCandidateStart;
                stopCandidateStart = null;
                lowSpeedFixes = 0;
                return stationary(stationaryAnchor, segmentStart);
            }
            return new Result(true, false, stopCandidateStart.latitude(), stopCandidateStart.longitude(),
                    true, 0, segmentStart);
        }

        lowSpeedFixes = 0;
        stopCandidateStart = null;
        previous = fix;
        return moving(fix, observedSpeed, segmentStart);
    }

    public synchronized void reset() {
        resetState();
    }

    private void resetState() {
        state = State.UNKNOWN;
        previous = null;
        penultimate = null;
        stationaryAnchor = null;
        stopCandidateStart = null;
        lowSpeedFixes = 0;
        startFixes = 0;
        jumpRejections = 0;
        relocationCandidate = null;
        lastSeenNanos = 0;
    }

    private boolean consistent(Fix first, Fix next) {
        long gap = next.elapsedRealtimeNanos() - first.elapsedRealtimeNanos();
        double allowance = Math.max(BASE_JUMP_ALLOWANCE_METERS,
                Math.min(MAX_ACCURACY_ALLOWANCE_METERS, first.accuracyMeters() + next.accuracyMeters()));
        return gap > 0 && gap <= MAX_FIX_GAP_NANOS
                && distanceMeters(first, next) <= allowance + policy.speedLimit() * gap / 1_000_000_000.0;
    }

    public GpsEvent validate(Fix f) {
        if (f == null || !Double.isFinite(f.latitude) || Math.abs(f.latitude) > 90
                || !Double.isFinite(f.longitude) || Math.abs(f.longitude) > 180)
            return GpsEvent.GPS_INVALID_COORDINATES;
        if (f.elapsedRealtimeNanos <= 0) return GpsEvent.GPS_STALE_FIX;
        if (!f.hasAccuracy || !Double.isFinite(f.accuracyMeters) || f.accuracyMeters < 0
                || f.accuracyMeters > policy.accuracyLimit()) return GpsEvent.GPS_LOW_ACCURACY;
        if (f.hasSpeed && (!Double.isFinite(f.speedMetersPerSecond)
                || f.speedMetersPerSecond < 0 || f.speedMetersPerSecond > policy.speedLimit()))
            return GpsEvent.GPS_SPEED_REJECTED;
        return null;
    }

    private GpsEvent dynamics(Fix a, Fix b, double seconds, double distance, double uncertainty) {
        double dv = policy.accelerationLimit() * seconds;
        if (a.trustedSpeed() && b.trustedSpeed()) {
            double delta = Math.abs(b.speedMetersPerSecond - a.speedMetersPerSecond);
            if (delta > dv + 5) return GpsEvent.GPS_ACCELERATION_REJECTED;
            double expected = (a.speedMetersPerSecond + b.speedMetersPerSecond) * seconds / 2;
            if (distance > expected + Math.max(15, uncertainty * 2) + dv * seconds / 2)
                return GpsEvent.GPS_JUMP_REJECTED;
        }
        // A high speed reversal in one sample is characteristic of a reflected fix.
        if (penultimate != null && seconds <= 2 && distance > Math.max(18, uncertainty * 2)) {
            double before = distanceMeters(penultimate, a);
            double dt = (a.elapsedRealtimeNanos - penultimate.elapsedRealtimeNanos) / 1e9;
            if (dt > 0 && dt <= 2 && before > 18 && distanceMeters(penultimate, b) < .5 * (before + distance)
                    && before / dt + distance / seconds > dv + 15)
                return GpsEvent.GPS_DIRECTION_REJECTED;
        }
        return null;
    }

    private static Result stationary(Fix anchor, boolean segmentStart) {
        return new Result(true, true, anchor.latitude(), anchor.longitude(), true, 0, segmentStart);
    }

    private static Result moving(Fix fix, double speed, boolean segmentStart) {
        if (!Double.isFinite(speed)) {
            return new Result(true, false, fix.latitude(), fix.longitude(),
                    false, Double.NaN, segmentStart);
        }
        double displaySpeed = speed <= MIN_DISPLAY_SPEED_MPS ? 0 : speed;
        return new Result(true, false, fix.latitude(), fix.longitude(),
                true, displaySpeed, segmentStart);
    }

    private static double distanceMeters(Fix a, Fix b) {
        if (a == null || b == null) return 0;
        double lat1 = Math.toRadians(a.latitude());
        double lat2 = Math.toRadians(b.latitude());
        double dLat = lat2 - lat1;
        double dLon = Math.toRadians(b.longitude() - a.longitude());
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.pow(Math.sin(dLon / 2), 2);
        return 6_371_000 * 2 * Math.asin(Math.sqrt(Math.min(1, h)));
    }
}
