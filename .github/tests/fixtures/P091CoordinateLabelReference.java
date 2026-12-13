import de.dennisguse.opentracks.p0.routes.planner.PlannerDraft;
import de.dennisguse.opentracks.p0.routes.planner.RoadGraph;

/** Test-only reference: execute the application's original coordinate formatter. */
public final class P091CoordinateLabelReference {
    public static void main(String[] args) {
        for (String text : args) {
            String[] pair = text.split(",", -1);
            var point = new RoadGraph.Geo(Double.parseDouble(pair[0]), Double.parseDouble(pair[1]));
            System.out.println(new PlannerDraft.Stop(point, "").coordinates());
        }
    }
}
