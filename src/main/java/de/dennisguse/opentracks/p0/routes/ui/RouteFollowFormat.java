package de.dennisguse.opentracks.p0.routes.ui;

import android.content.Context;
import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.p0.gps.MotionFormat;
import de.dennisguse.opentracks.p0.routes.follow.RouteMatcher;
import java.util.Locale;

public final class RouteFollowFormat {
    private RouteFollowFormat(){}
    public static String status(Context c,RouteFollowController.State state){
        if(state.loading())return c.getString(R.string.p08_library_loading);
        if(state.error()!=null)return c.getString(R.string.p08_follow_error,state.error());
        if(state.restored())return c.getString(R.string.p08_follow_restored);
        if(state.phase()==RouteFollowController.Phase.NONE)return c.getString(R.string.p08_follow_none);
        if(state.progress()!=null&&state.progress().status()==RouteMatcher.Status.UNSUPPORTED_GEOMETRY)return c.getString(R.string.p08_follow_unsupported);
        if(state.phase()==RouteFollowController.Phase.SELECTED)return c.getString(R.string.p08_follow_selected);
        if(state.phase()==RouteFollowController.Phase.PAUSED)return c.getString(R.string.p08_follow_paused);
        if(state.phase()==RouteFollowController.Phase.ENDED)return c.getString(R.string.p08_follow_ended);
        RouteMatcher.Result r=state.progress();if(r==null)return c.getString(R.string.p08_follow_waiting);
        return c.getString(switch(r.status()){
            case TRACKING->R.string.p08_follow_tracking;case OFF_ROUTE->R.string.p08_follow_off_route;case POOR_ACCURACY->R.string.p08_follow_accuracy;
            case AMBIGUOUS->R.string.p08_follow_ambiguous;case REACQUIRING->R.string.p08_follow_reacquiring;case UNSUPPORTED_GEOMETRY->R.string.p08_follow_unsupported;
            case JUMP_REJECTED->R.string.p08_follow_jump;case INVALID_FIX,STALE_FIX,WAITING_FIX->R.string.p08_follow_waiting;
        });
    }
    private static String distance(Context c,Double value){return value==null?c.getString(R.string.p08_unavailable):MotionFormat.distance(value);}
    public static String metrics(Context c,RouteMatcher.Result r){
        String unavailable=c.getString(R.string.p08_unavailable);return c.getString(R.string.p08_follow_metrics,distance(c,r==null?null:r.totalMeters()),distance(c,r==null?null:r.completedMeters()),distance(c,r==null?null:r.remainingMeters()),r==null||r.fraction()==null?unavailable:String.format(Locale.getDefault(),"%.1f%%",100*r.fraction()),distance(c,r==null?null:r.deviationMeters()));
    }
    public static String compact(Context c,RouteFollowController.State state){
        String name=state.route()==null?"":state.route().displayName();if(name.length()>16){int n=16;if(Character.isHighSurrogate(name.charAt(n-1)))n--;name=name.substring(0,n)+"…";}
        int label=switch(state.phase()){case NONE->R.string.p08_follow_none;case SELECTED->R.string.p08_short_selected;case PAUSED->R.string.p08_short_paused;case ENDED->R.string.p08_short_ended;case FOLLOWING->state.progress()==null?R.string.p08_short_waiting:switch(state.progress().status()){case TRACKING->R.string.p08_short_following;case OFF_ROUTE->R.string.p08_short_offroute;case AMBIGUOUS->R.string.p08_short_ambiguous;case REACQUIRING->R.string.p08_short_reacquiring;default->R.string.p08_short_waiting;};};
        var r=state.progress();return name+" · "+c.getString(label)+(r!=null&&r.fraction()!=null?" · "+String.format(Locale.getDefault(),"%.0f%%",100*r.fraction()):"");
    }
}
