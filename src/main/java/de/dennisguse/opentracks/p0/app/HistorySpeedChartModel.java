package de.dennisguse.opentracks.p0.app;

import java.util.ArrayList;
import java.util.List;

/** Bounded display data in SI units. Extrema survive reduction; omitted gaps propagate. */
public final class HistorySpeedChartModel {
    public record Point(long elapsedMillis, double metersPerSecond, boolean breakBefore, boolean estimated) {}
    public static final int BUDGET = 2000;
    private final List<Point> points = new ArrayList<>();
    private boolean estimated;
    public void add(Point point) {
        estimated |= point.estimated();
        points.add(point);
        if (points.size() >= BUDGET * 2) reduce();
    }
    private void reduce() {
        List<Point> reduced = new ArrayList<>();
        reduced.add(points.get(0));
        // Retain the min and max in temporal order in each bucket, including discontinuities.
        for (int start = 1; start < points.size() - 1; start += 8) {
            int end = Math.min(points.size() - 1, start + 8), min = start, max = start;
            for (int i = start; i < end; i++) {
                if (points.get(i).metersPerSecond() < points.get(min).metersPerSecond()) min = i;
                if (points.get(i).metersPerSecond() > points.get(max).metersPerSecond()) max = i;
            }
            int first = Math.min(min, max), second = Math.max(min, max);
            append(reduced, start, first);
            if (second != first) append(reduced, first + 1, second);
            // An omitted gap after the last extremum must reach the next bucket.
            boolean gap = false;
            for (int i = second + 1; i < end; i++) gap |= points.get(i).breakBefore();
            if (gap) {
                Point p = points.get(end - 1);
                reduced.add(new Point(p.elapsedMillis(), p.metersPerSecond(), true, p.estimated()));
            }
        }
        reduced.add(points.get(points.size() - 1));
        points.clear(); points.addAll(reduced);
    }
    private void append(List<Point> target, int from, int index) {
        Point p = points.get(index); boolean gap = p.breakBefore();
        for (int i = from; i < index; i++) gap |= points.get(i).breakBefore();
        target.add(new Point(p.elapsedMillis(), p.metersPerSecond(), gap, p.estimated()));
    }
    public List<Point> points() {
        while (points.size() > BUDGET) reduce();
        return List.copyOf(points);
    }
    public boolean includesEstimates() { return estimated; }
}
