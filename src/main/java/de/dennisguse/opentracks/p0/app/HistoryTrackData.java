package de.dennisguse.opentracks.p0.app;

import java.util.ArrayList;
import java.util.List;
import de.dennisguse.opentracks.p0.map.HistoryMapCoverage;

/** Read-only history projection. Never changes saved coordinates, statistics or sensor state. */
public final class HistoryTrackData {
    public record Sample(int type, long timeMillis, long elapsedMillis, Double latitude,
                         Double longitude, Double speed, Double accuracy) {}
    private final List<RouteGeometry.Point> route = new ArrayList<>();
    private final HistorySpeedChartModel speeds = new HistorySpeedChartModel();
    private final HistoryMapCoverage coverage = new HistoryMapCoverage();
    private Sample gps;
    private boolean routeGap = true, speedGap = true;
    private long lastSpeedTime = Long.MIN_VALUE;
    private final double limit;
    public HistoryTrackData() { this("RUNNING"); }
    public HistoryTrackData(String activity) {
        limit = de.dennisguse.opentracks.p0.gps.GpsActivityProfile.forActivity(activity).speedLimit();
    }
    // History does not run its stationary pinning/hysteresis over already recorded positions.
    public void accept(Sample p) {
        if (p.type() == 1 || p.type() == 3) { gap(); return; }
        if (p.type() == -2 || p.type() == -1) gap();
        if (p.type() != 0 && p.type() != 2 && p.type() != -2 && p.type() != -1) return;
        boolean gpsSample = p.type() != 2; // RoutePreviewModel excludes legacy SENSORPOINT geometry.
        boolean hasCoordinates = gpsSample && (p.latitude() != null || p.longitude() != null);
        boolean valid = gpsSample && p.latitude() != null && p.longitude() != null
                && new RouteGeometry.Point(p.latitude(), p.longitude(), false).valid();
        boolean nearby = valid && gps != null && p.timeMillis() > gps.timeMillis()
                && p.timeMillis() - gps.timeMillis() <= 15000;
        boolean connected = nearby && !routeGap;
        double distance = nearby ? distance(gps, p) : 0;
        double seconds = nearby ? (p.timeMillis() - gps.timeMillis()) / 1000d : 0;
        double allowance = Math.max(8, Math.min(15, accuracy(gps) + accuracy(p)));
        if (hasCoordinates && (!valid || (nearby && distance > allowance + limit * seconds))) {
            routeGap = true; speedGap = true; return;
        }
        if (valid && gps != null && !connected) speedGap = true;
        if (valid) {
            var point = new RouteGeometry.Point(p.latitude(), p.longitude(), !connected);
            route.add(point); coverage.add(point);
            if (route.size() > 8000) {
                var bounded = RouteGeometry.bounded(route, 2000); route.clear(); route.addAll(bounded);
            }
        }
        Double speed = p.speed(); boolean estimated = false;
        if (speed == null && connected) {
            double calculated = distance / seconds;
            if (reliable(calculated)) { speed = calculated; estimated = true; }
        }
        if (speed != null && reliable(speed)) {
            boolean gap = speedGap || lastSpeedTime == Long.MIN_VALUE || p.timeMillis() <= lastSpeedTime
                    || p.timeMillis() - lastSpeedTime > 15000;
            speeds.add(new HistorySpeedChartModel.Point(p.elapsedMillis(), speed, gap, estimated));
            lastSpeedTime = p.timeMillis(); speedGap = false;
        } else if (valid || speed != null) speedGap = true;
        if (valid) { gps = p; routeGap = false; }
    }
    public void gap() { routeGap = true; speedGap = true; gps = null; }
    private boolean reliable(double speed) { return Double.isFinite(speed) && speed >= 0 && speed <= limit; }
    private static double accuracy(Sample p) { return p == null || p.accuracy() == null || !Double.isFinite(p.accuracy()) ? 0 : Math.max(0, p.accuracy()); }
    private static double distance(Sample a, Sample b) {
        double lat1 = Math.toRadians(a.latitude()), lat2 = Math.toRadians(b.latitude());
        double dLat = lat2 - lat1, dLon = Math.toRadians(b.longitude() - a.longitude());
        double h = Math.pow(Math.sin(dLat / 2), 2) + Math.cos(lat1) * Math.cos(lat2) * Math.pow(Math.sin(dLon / 2), 2);
        return 6371000 * 2 * Math.asin(Math.sqrt(Math.min(1, h)));
    }
    public List<RouteGeometry.Point> route() { return RouteGeometry.bounded(route, 2000); }
    public HistorySpeedChartModel speeds() { return speeds; }
    public HistoryMapCoverage coverage() { return coverage; }
}
