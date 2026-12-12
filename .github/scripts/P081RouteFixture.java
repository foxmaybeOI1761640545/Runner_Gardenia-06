import de.dennisguse.opentracks.p0.routes.*;
import java.io.File;
import java.util.*;

/** Host-only controlled upgrade fixture using the unchanged production codec/repository. */
public class P081RouteFixture {
    public static void main(String[] args) throws Exception {
        var points = List.of(new RoutePoint(23.1291,113.2644,null,Map.of()),
                             new RoutePoint(23.1292,113.2645,null,Map.of()));
        var route = new Route(UUID.fromString("08108108-1081-4081-8081-081081081081"),
                "P081 retained planned route","P081-retained.gpx",args[1],1,Route.SourceType.TRK,
                1762308000000L,Map.of("name","P081 retained planned route"),List.of(new RouteSegment(points)));
        var repository = new RouteRepository(new File(args[0]));
        repository.add(List.of(route),false);
        if (!route.equals(repository.get(route.id())) || repository.verifyAll().entries().size()!=1)
            throw new AssertionError("Controlled route fixture did not round trip");
    }
}
