import java.util.*;
import de.dennisguse.opentracks.p0.gps.*;
public class Probe {
    public static void main(String[] args) {
        var f = new GpsMotionFilter(GpsActivityProfile.CAR);
        var events = new EnumMap<GpsEvent,Integer>(GpsEvent.class);
        var input = new Scanner(System.in);
        int total=0, accepted=0, starts=0;
        while(input.hasNextLine()) {
            String line=input.nextLine();
            if (line.equals("segment")) { f.reset(); starts++; continue; }
            String[] v=line.split(",");
            var r=f.update(new GpsMotionFilter.Fix(Double.parseDouble(v[1]),Double.parseDouble(v[2]),true,
                    Double.parseDouble(v[3]),true,Double.parseDouble(v[4]),Long.parseLong(v[0])*1000000L));
            events.merge(f.decision(),1,Integer::sum);
            total++;
            if(r.accepted()) accepted++;
            if(r.segmentStart()) starts++;
        }
        System.out.println("input="+total+" accepted="+accepted+" segments="+starts+" events="+events);
    }
}
