package de.dennisguse.opentracks.p0.routes.planner;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;
import static de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;

public class P093RoutingTest {
    private Geo p(double x,double y){ return new Geo(y/111195,x/111195); }
    private Road way(Geo a,Geo b){ return new Road(List.of(a,b),Map.of("highway","footway"),0); }
    @Test public void sharedJunctionDoesNotConsumeAllCandidates() throws Exception {
        var budget=new Budget(Limits.DEFAULT);
        var b=new Builder(budget);
        for(int i=0;i<5;i++)b.add(way(p(0,0),p(-10,i)));
        b.add(way(p(0,40),p(500,40)));
        var g=b.build();
        assertEquals(2,g.candidates(p(1,0),3,budget).size());
        assertTrue(g.planWalking(List.of(p(1,0),p(500,40)),budget).meters()>490);
    }
    @Test public void orderedViaCanUseFourthCandidateWithinOriginalRadius() throws Exception {
        var budget=new Budget(Limits.DEFAULT);
        var b=new Builder(budget);
        for(int i=1;i<4;i++)b.add(way(p(495,i*5),p(505,i*5)));
        b.add(way(p(0,60),p(1000,60)));
        var g=b.build();
        var stops=List.of(p(0,60),p(500,0),p(1000,60));
        assertThrows(Failure.class,()->g.plan(stops,budget,3));
        var plan=g.planWalking(stops,budget);
        assertEquals(2,plan.legs().size());assertEquals(60,plan.snaps().get(1).meters(),1);
        assertThrows(Failure.class,()->g.planWalking(List.of(p(0,60),p(500,-200)),budget));
    }
}
