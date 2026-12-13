package de.dennisguse.opentracks.p0.routes.planner;

import java.util.*;
import de.dennisguse.opentracks.p0.routes.planner.RoadGraph.Geo;

/** Immutable editable stops; their order is the route contract, not a nearest-neighbour tour. */
public record PlannerDraft(Stop start,Stop end,List<Stop> vias) {
    public record Stop(Geo point,String name) {
        public Stop { Objects.requireNonNull(point);name=name==null?"":name.strip();if(name.length()>80)name=name.substring(0,Character.isHighSurrogate(name.charAt(79))?79:80); }
        public String coordinates(){return String.format(Locale.ROOT,"%.6f,%.6f",point.latitude(),point.longitude());}
        public String label(){return name.isEmpty()?coordinates():name+" · "+coordinates();}
    }
    public PlannerDraft { vias=List.copyOf(vias);if(vias.size()>RoadGraph.Limits.DEFAULT.waypoints())throw new IllegalArgumentException("At most 20 waypoints"); }
    public static PlannerDraft empty(){return new PlannerDraft(null,null,List.of());}
    public boolean complete(){return start!=null&&end!=null;}
    public List<Stop> ordered(){var result=new ArrayList<Stop>();if(start!=null)result.add(start);result.addAll(vias);if(end!=null)result.add(end);return List.copyOf(result);}
    /** index: 0=start, -1=end, 1..N=current via. */
    public PlannerDraft replace(int index,Stop stop){
        if(index==0)return new PlannerDraft(stop,end,vias);if(index==-1)return new PlannerDraft(start,stop,vias);
        var next=new ArrayList<>(vias);next.set(index-1,Objects.requireNonNull(stop));return new PlannerDraft(start,end,next);
    }
    public PlannerDraft insert(int index,Stop stop){var next=new ArrayList<>(vias);next.add(index,stop);return new PlannerDraft(start,end,next);}
    public PlannerDraft remove(int index){var next=new ArrayList<>(vias);next.remove(index);return new PlannerDraft(start,end,next);}
    public PlannerDraft move(int from,int to){var next=new ArrayList<>(vias);var stop=next.remove(from);next.add(to,stop);return new PlannerDraft(start,end,next);}
    public static Stop coordinates(String input){
        String[] parts=input.strip().split(",",-1);if(parts.length!=2)return null;
        try{return new Stop(new Geo(Double.parseDouble(parts[0].strip()),Double.parseDouble(parts[1].strip())),"");}catch(IllegalArgumentException invalid){return null;}
    }
}
