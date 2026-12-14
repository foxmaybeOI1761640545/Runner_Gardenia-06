package de.dennisguse.opentracks.p0.routes.planner;

import android.content.Context;
import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.p0.routes.Route;
import de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;

/** Locale-aware presentation only. Engine diagnostics and persisted metadata stay language-neutral. */
public final class PlannerMessages {
    private PlannerMessages() {}
    public static String failure(Context context, Exception problem) {
        if (!(problem instanceof Failure failure)) return context.getString(R.string.p09_error_unknown);
        int text = switch (failure.reason) {
            case NO_MAP -> R.string.p09_error_no_map;
            case CORRUPT_MAP -> R.string.p09_error_corrupt_map;
            case OUTSIDE_MAP -> R.string.p09_error_outside_map;
            case NO_ROADS -> R.string.p09_error_no_roads;
            case SNAP_FAILED -> R.string.p09_error_snap;
            case DISCONNECTED -> R.string.p09_error_disconnected;
            case RESOURCE_LIMIT -> R.string.p09_error_limit;
            case CANCELLED -> R.string.p09_error_cancelled;
            case SNAP_TOO_FAR -> R.string.p09_error_snap;
            case MAP_FILE_INVALID -> R.string.p09_error_corrupt_map;
            case MAP_COVERAGE_LIMIT -> R.string.p09_error_outside_map;
            case NO_ROAD_DATA, NO_WALKABLE_ROAD -> R.string.p09_error_no_roads;
            case SNAP_CANDIDATES_DISCONNECTED, GRAPH_DISCONNECTED, NO_LEGAL_PATH -> R.string.p09_error_disconnected;
            case MEMORY_LIMIT, TIMEOUT -> R.string.p09_error_limit;
            default -> R.string.p09_error_unknown;
        };
        String description = context.getString(text);
        return failure.pointIndex < 0
                ? context.getString(R.string.p09_error, failure.reason.name(), description)
                : context.getString(R.string.p09_error_point, failure.reason.name(), failure.pointIndex + 1, description);
    }
    public static boolean planned(Route route) { return "p09".equals(route.metadata().get("planner")); }
    public static String description(Context context, Route route) {
        if (!planned(route)) return route.description();
        var text = new StringBuilder(context.getString(R.string.p09_planner_description));
        var metadata = route.metadata();
        if (metadata.containsKey("planner.S")) text.append('\n').append(context.getString(R.string.p09_detail_start, metadata.get("planner.S")));
        for (int i = 1; i <= 20; i++) {
            String point = metadata.get("planner.W" + i);
            if (point != null) text.append('\n').append(context.getString(R.string.p09_detail_via, i, point));
        }
        if (metadata.containsKey("planner.E")) text.append('\n').append(context.getString(R.string.p09_detail_end, metadata.get("planner.E")));
        return text.toString();
    }
    public static String type(Context context, Route route) {
        return planned(route) ? context.getString(R.string.p09_planner_type) : route.metadata().get("type");
    }
}
