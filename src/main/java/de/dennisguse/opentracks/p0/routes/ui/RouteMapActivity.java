package de.dennisguse.opentracks.p0.routes.ui;

import android.content.Context;
import android.content.Intent;
import android.os.*;
import android.view.View;
import de.dennisguse.opentracks.AbstractActivity;
import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.databinding.P08RouteMapBinding;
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
    public static Intent intent(Context context,UUID id){return new Intent(context,RouteMapActivity.class).putExtra(RouteDetailActivity.ID,id.toString()).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);}
    @Override protected View createRootView(){binding=P08RouteMapBinding.inflate(getLayoutInflater());return binding.getRoot();}
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);restored=saved;setSupportActionBar(binding.p08MapToolbar);if(getSupportActionBar()!=null){getSupportActionBar().setTitle(R.string.p08_static_map_title);getSupportActionBar().setDisplayHomeAsUpEnabled(true);}
        map=new OfflineMapView(this);binding.p08MapContainer.addView(map,new android.widget.FrameLayout.LayoutParams(-1,-1));binding.p08MapFit.setOnClickListener(v->map.fitPlanned());binding.p08MapStatus.setText(R.string.p08_library_loading);
        worker.execute(()->{
            org.mapsforge.map.reader.MapFile file=null;Route route=null;RouteMapGeometry geometry=null;RouteCoverage.Coverage coverage=null;String error=null;
            try{
                UUID id=UUID.fromString(getIntent().getStringExtra(RouteDetailActivity.ID));route=new RouteRepository(new File(getFilesDir(),"route-library")).get(id);if(route==null)throw new java.io.IOException("Route no longer exists");geometry=new RouteMapGeometry(route);
                OfflineMapRepository repository=new OfflineMapRepository(this);var maps=repository.read();if(maps.current()!=null){file=repository.open(maps.current());var b=file.boundingBox();coverage=RouteCoverage.inspect(geometry,new RouteCoverage.Bounds(b.minLatitude,b.minLongitude,b.maxLatitude,b.maxLongitude));}
            }catch(Exception failure){error=failure.getClass().getSimpleName()+": "+failure.getMessage();if(file!=null){file.close();file=null;}}
            var opened=file;var data=route;var shape=geometry;var region=coverage;var problem=error;
            main.post(()->{
                if(closed){if(opened!=null)opened.close();return;}binding.p08MapProgress.setVisibility(View.GONE);
                if(data==null||shape==null){binding.p08MapStatus.setText(getString(R.string.p08_detail_error,problem));return;}
                binding.p08MapName.setText(data.displayName());
                try{if(opened!=null)map.load(opened);else map.loadEmpty();map.bindPlanned(shape);map.bind(java.util.List.of(),null);}
                catch(RuntimeException failure){if(opened!=null)opened.close();map.clear();binding.p08MapStatus.setText(getString(R.string.p08_detail_error,failure.getMessage()));return;}
                int message=opened==null?R.string.p08_map_no_basemap:region==RouteCoverage.Coverage.INSIDE?R.string.p08_map_inside:region==RouteCoverage.Coverage.PARTIAL?R.string.p08_map_partial:R.string.p08_map_outside;
                String status=getString(message);if(problem!=null)status+="\n"+getString(R.string.p08_library_error,problem);if(shape.mercatorLimited())status+="\n"+getString(R.string.p08_map_projection_limit);binding.p08MapStatus.setText(status);binding.p08MapFit.setEnabled(true);
                if(restored!=null&&restored.containsKey("zoom")){map.mapView().setCenter(new org.mapsforge.core.model.LatLong(restored.getDouble("lat"),restored.getDouble("lon")));map.mapView().setZoomLevel(restored.getByte("zoom"));restored=null;}
                else map.post(map::fitPlanned);
            });
        });
    }
    @Override protected void onSaveInstanceState(Bundle state){if(map.mapView()!=null){var viewport=map.mapView().getModel().mapViewPosition;state.putDouble("lat",viewport.getCenter().latitude);state.putDouble("lon",viewport.getCenter().longitude);state.putByte("zoom",viewport.getZoomLevel());}super.onSaveInstanceState(state);}
    @Override protected void onDestroy(){closed=true;worker.shutdownNow();map.bindPlanned(null);map.clear();super.onDestroy();}
    public OfflineMapView offlineMap(){return map;}
}
