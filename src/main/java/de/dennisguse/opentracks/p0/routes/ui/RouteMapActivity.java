package de.dennisguse.opentracks.p0.routes.ui;

import android.content.Context;
import android.content.Intent;
import android.os.*;
import android.view.View;
import de.dennisguse.opentracks.AbstractActivity;
import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.databinding.P08RouteMapBinding;
import de.dennisguse.opentracks.data.models.Position;
import de.dennisguse.opentracks.p0.map.*;
import de.dennisguse.opentracks.p0.routes.*;
import de.dennisguse.opentracks.p0.routes.follow.*;
import java.io.File;
import java.util.UUID;
import java.util.concurrent.*;

/** Static planned geometry only. No GPS owner, recording model, service bind or location permission request. */
public final class RouteMapActivity extends AbstractActivity {
    private P08RouteMapBinding binding;
    private OfflineMapView map;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private boolean closed;
    private Bundle restored;
    private RouteFollowController follow;
    private Position position;
    private RouteCoverage.Bounds mapBounds;
    public static Intent intent(Context context,UUID id){return new Intent(context,RouteMapActivity.class).putExtra(RouteDetailActivity.ID,id.toString()).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);}
    @Override protected View createRootView(){binding=P08RouteMapBinding.inflate(getLayoutInflater());return binding.getRoot();}
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);restored=saved;setSupportActionBar(binding.p08MapToolbar);if(getSupportActionBar()!=null){getSupportActionBar().setTitle(R.string.p08_static_map_title);getSupportActionBar().setDisplayHomeAsUpEnabled(true);}
        map=new OfflineMapView(this);binding.p08MapContainer.addView(map,new android.widget.FrameLayout.LayoutParams(-1,-1));binding.p08MapFit.setOnClickListener(v->map.fitPlanned());binding.p08MapStatus.setText(R.string.p08_library_loading);
        follow=RouteFollowController.get(this);follow.preview().observe(this,this::showPosition);
        binding.p08MapLocate.setOnClickListener(v->{
            if(position==null||!fresh(position)){showPosition(null);return;}
            // Updates never move this static viewport; only an explicit click recenters it.
            map.centerPosition();
        });
        worker.execute(()->{
            org.mapsforge.map.reader.MapFile file=null;Route route=null;RouteMapGeometry geometry=null;RouteCoverage.Coverage coverage=null;String error=null;
            try{
                UUID id=UUID.fromString(getIntent().getStringExtra(RouteDetailActivity.ID));route=new RouteRepository(new File(getFilesDir(),"route-library")).get(id);if(route==null)throw new java.io.IOException("Route no longer exists");geometry=new RouteMapGeometry(route);
                OfflineMapRepository repository=new OfflineMapRepository(this);var maps=repository.read();if(maps.current()!=null){file=repository.open(maps.current());var b=file.boundingBox();coverage=RouteCoverage.inspect(geometry,new RouteCoverage.Bounds(b.minLatitude,b.minLongitude,b.maxLatitude,b.maxLongitude));}
            }catch(Exception failure){android.util.Log.w("RouteMap","Unable to read planned route or offline map",failure);error=failure.getClass().getSimpleName()+": "+failure.getMessage();if(file!=null){file.close();file=null;}}
            var opened=file;var data=route;var shape=geometry;var region=coverage;var problem=error;
            main.post(()->{
                if(closed){if(opened!=null)opened.close();return;}binding.p08MapProgress.setVisibility(View.GONE);
                if(data==null||shape==null){binding.p08MapStatus.setText(getString(R.string.p08_detail_error,problem));return;}
                binding.p08MapName.setText(data.displayName());
                try{if(opened!=null){var b=opened.boundingBox();mapBounds=new RouteCoverage.Bounds(b.minLatitude,b.minLongitude,b.maxLatitude,b.maxLongitude);map.load(opened);}else map.loadEmpty();map.bindPlanned(shape);showPosition(position);}
                catch(RuntimeException failure){android.util.Log.w("RouteMap","Unable to render offline map preview",failure);if(opened!=null)opened.close();map.clear();binding.p08MapStatus.setText(R.string.p08_map_render_error);return;}
                int message=opened==null?(problem==null?R.string.p08_map_no_basemap:R.string.p08_map_unreadable):region==RouteCoverage.Coverage.INSIDE?R.string.p08_map_inside:region==RouteCoverage.Coverage.PARTIAL?R.string.p08_map_partial:R.string.p08_map_outside;
                String status=getString(message);if(shape.mercatorLimited())status+="\n"+getString(R.string.p08_map_projection_limit);binding.p08MapStatus.setText(status);binding.p08MapFit.setEnabled(true);
                if(restored!=null&&restored.containsKey("zoom")){map.mapView().setCenter(new org.mapsforge.core.model.LatLong(restored.getDouble("lat"),restored.getDouble("lon")));map.mapView().setZoomLevel(restored.getByte("zoom"));restored=null;}
                else map.post(map::fitPlanned);
            });
        });
    }
    private boolean fresh(Position fix){if(fix==null||!fix.hasValidLocation()||fix.time()==null)return false;long age=System.currentTimeMillis()-fix.time().toEpochMilli();return age<=RouteMatcher.MAX_FIX_AGE_MILLIS&&age>=-RouteMatcher.MAX_FUTURE_MILLIS;}
    private void showPosition(Position fix){
        position=fresh(fix)?fix:null;map.bind(java.util.List.of(),position);
        binding.p08MapLocate.setEnabled(position!=null&&map.mapView()!=null);
        boolean outside=position!=null&&mapBounds!=null&&(position.latitude()<mapBounds.minLatitude()||position.latitude()>mapBounds.maxLatitude()||position.longitude()<mapBounds.minLongitude()||position.longitude()>mapBounds.maxLongitude());
        binding.p08MapPositionStatus.setText(position==null?R.string.p08_map_position_unavailable:outside?R.string.p08_map_position_outside:R.string.p08_map_position_ready);
    }
    @Override protected void onStart(){super.onStart();follow.attachPreviewReader(this);}
    @Override protected void onStop(){follow.detachPreviewReader(this);showPosition(null);super.onStop();}
    @Override protected void onSaveInstanceState(Bundle state){if(map.mapView()!=null){var viewport=map.mapView().getModel().mapViewPosition;state.putDouble("lat",viewport.getCenter().latitude);state.putDouble("lon",viewport.getCenter().longitude);state.putByte("zoom",viewport.getZoomLevel());}super.onSaveInstanceState(state);}
    @Override protected void onDestroy(){closed=true;worker.shutdownNow();map.bindPlanned(null);map.clear();super.onDestroy();}
    public OfflineMapView offlineMap(){return map;}
}
