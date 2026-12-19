import de.dennisguse.opentracks.p0.gps.*;
import java.util.EnumMap;

/** Synthetic inputs. Never accepts external files or prints point information. */
class Rejections {
    static final EnumMap<GpsEvent,Integer> counts = new EnumMap<>(GpsEvent.class);
    static GpsMotionFilter filter;
    static void input(double meters, double accuracy, double speed, long seconds) {
        filter.update(new GpsMotionFilter.Fix(Math.toDegrees(meters/6371000),0,true,accuracy,
                true,speed,seconds*1_000_000_000L));
        counts.merge(filter.decision(),1,Integer::sum);
    }
    public static void main(String[] args) {
        for (int i=0;i<10;i++) {
            filter = new GpsMotionFilter(GpsActivityProfile.CAR);
            input(Double.NaN,3,30,1);
            input(0,3,30,0);
            input(0,3,30,2);
            input(0,3,30,2);
            input(0,3,30,1);
            input(0,100,30,3);
            input(0,3,300,3);
            input(30,3,30,3);
            input(0,3,30,4);
            input(6000,3,30,5);
            input(90,3,0,6);
            input(800,3,30,26);
            input(820,3,0,27);
        }
        counts.forEach((event,n)->System.out.println(event+","+n));
    }
}
