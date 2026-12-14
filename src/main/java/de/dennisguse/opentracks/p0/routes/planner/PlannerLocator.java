package de.dennisguse.opentracks.p0.routes.planner;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
import java.util.function.BiConsumer;
import static de.dennisguse.opentracks.p0.routes.planner.PlannerLocation.*;

/** Foreground one-shot only. Own listener; never touches recording or network providers. */
final class PlannerLocator {
    private final Context context;
    private final LocationManager manager;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final long timeoutMillis;
    private LocationListener listener;
    private Runnable timeout;
    PlannerLocator(Context context){this(context,30000);}
    PlannerLocator(Context context,long timeoutMillis){this.context=context;this.timeoutMillis=timeoutMillis;manager=context.getSystemService(LocationManager.class);if(timeoutMillis<=0)throw new IllegalArgumentException("Invalid timeout");}
    boolean permitted(){return context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED||precise();}
    boolean precise(){return context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    boolean gpsAvailable(){return manager!=null&&manager.getAllProviders().contains(LocationManager.GPS_PROVIDER);}
    void cancel(){if(timeout!=null)main.removeCallbacks(timeout);timeout=null;if(listener!=null&&manager!=null)manager.removeUpdates(listener);listener=null;}
    private Fix fix(Location l,boolean cached){return new Fix(new RoadGraph.Geo(l.getLatitude(),l.getLongitude()),l.getAccuracy(),l.getProvider()==null?"unknown":l.getProvider(),l.getTime(),l.getElapsedRealtimeNanos(),cached,!precise());}
    @SuppressWarnings("MissingPermission")
    void request(BiConsumer<Fix,Status> callback){
        cancel();if(!permitted()){callback.accept(null,Status.LOCATION_PERMISSION_DENIED);return;}
        if(manager==null||!androidx.core.location.LocationManagerCompat.isLocationEnabled(manager)){callback.accept(null,Status.LOCATION_SERVICE_DISABLED);return;}
        if(!gpsAvailable()){callback.accept(null,Status.LOCATION_UNAVAILABLE);return;}
        try {
            Location old=manager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if(old!=null&&old.hasAccuracy()) {Fix f=fix(old,true);if(recent(f,SystemClock.elapsedRealtimeNanos()))callback.accept(f,classify(f,SystemClock.elapsedRealtimeNanos()));}
            if(!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)){callback.accept(null,Status.LOCATION_SERVICE_DISABLED);return;}
            callback.accept(null,Status.LOCATION_REQUESTING);
            listener=new LocationListener(){
                @Override public void onLocationChanged(Location value){
                    if(!value.hasAccuracy())return;
                    Fix f;try{f=fix(value,false);}catch(IllegalArgumentException invalid){return;}
                    if(!recent(f,SystemClock.elapsedRealtimeNanos()))return;
                    callback.accept(f,classify(f,SystemClock.elapsedRealtimeNanos()));
                    if(f.accuracy()<=150&&!f.approximate())cancel();
                }
                @Override public void onProviderDisabled(String provider){cancel();callback.accept(null,Status.LOCATION_SERVICE_DISABLED);}
                @Override public void onProviderEnabled(String provider){}
                @Override public void onStatusChanged(String provider,int status,Bundle extras){}
            };
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,listener,Looper.getMainLooper());
            timeout=()->{cancel();callback.accept(null,Status.LOCATION_TIMEOUT);};main.postDelayed(timeout,timeoutMillis);
        } catch(SecurityException denied){cancel();callback.accept(null,Status.LOCATION_PERMISSION_DENIED);}
          catch(IllegalArgumentException unavailable){cancel();callback.accept(null,Status.LOCATION_UNAVAILABLE);}
    }
}
