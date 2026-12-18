import de.dennisguse.opentracks.p0.gps.GpsMotionFilter;
class Boundary {
    public static void main(String[] args) {
        for (double kmh : new double[]{0,5,10,20,30,50,60,70,71.9,72,72.1,75,80,90,100,110,120,130,140,160,180,200}) {
            GpsMotionFilter filter = new GpsMotionFilter();
            double speed = kmh / 3.6;
            int accepted = 0;
            for (int i=1; i<=60; i++) {
                var fix = new GpsMotionFilter.Fix(Math.toDegrees(i*speed/6371000),0,true,4,true,speed,i*1000000000L);
                if (filter.update(fix).accepted()) accepted++;
            }
            System.out.println(kmh+","+accepted+",60");
        }
    }
}
