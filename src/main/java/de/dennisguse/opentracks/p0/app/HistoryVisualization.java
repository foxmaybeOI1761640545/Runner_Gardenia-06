package de.dennisguse.opentracks.p0.app;

import java.time.Instant;
import java.util.List;
import de.dennisguse.opentracks.chart.ChartPoint;
import de.dennisguse.opentracks.data.models.*;
import de.dennisguse.opentracks.data.statistics.TrackStatisticsUpdater;
import de.dennisguse.opentracks.p0.data.WorkoutRepository;
import de.dennisguse.opentracks.settings.UnitSystem;

/** Single repository traversal on the history worker; never reuses/mutates saved statistics. */
final class HistoryVisualization {
    private HistoryVisualization() {}
    static HistoryTrackData load(WorkoutRepository repository, Track.Id id, Runnable checkCancelled) {
        HistoryTrackData data = new HistoryTrackData(repository.find(id).track().activityType().name());
        TrackStatisticsUpdater[] clock = {null};
        Instant[] last = {null}; boolean[] paused = {false};
        repository.forEachPoint(id, point -> {
            checkCancelled.run();
            Instant time = point.getTime();
            if (time == null || (last[0] != null && time.isBefore(last[0]))) { data.gap(); return; }
            last[0] = time;
            if (point.isSegmentManualStart()) paused[0] = false;
            if (paused[0]) { data.gap(); return; }
            // Only the clock is needed. Excluding coordinates/sensors avoids deriving
            // distance, HR averages, or changing any of the saved workout statistics.
            TrackPoint clockPoint = new TrackPoint(point.type(), Position.of(time));
            if (clock[0] == null) clock[0] = new TrackStatisticsUpdater(clockPoint);
            else clock[0].addTrackPoint(clockPoint);
            long elapsed = clock[0].getTrackStatistics().totalDuration().toMillis();
            Position p = point.position();
            data.accept(new HistoryTrackData.Sample(point.type().type_db, time.toEpochMilli(), elapsed,
                    p.latitude(), p.longitude(), p.speed() == null ? null : p.speed().toMPS(),
                    p.horizontalAccuracy() == null ? null : p.horizontalAccuracy().toM()));
            if (point.isSegmentManualEnd()) paused[0] = true;
        });
        return data;
    }
    static List<ChartPoint> chart(HistoryTrackData data, UnitSystem units) {
        var result = new java.util.ArrayList<ChartPoint>();
        for (var p : data.speeds().points()) {
            if (p.breakBefore()) result.add(new ChartPoint(p.elapsedMillis(), null, null, null, null, null, null));
            result.add(new ChartPoint(p.elapsedMillis(), null, Speed.of(p.metersPerSecond()).to(units), null, null, null, null));
        }
        return List.copyOf(result);
    }
}
