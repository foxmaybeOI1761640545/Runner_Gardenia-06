package de.dennisguse.opentracks.p0.routes.planner;

import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import de.dennisguse.opentracks.AbstractActivity;
import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.databinding.P09RoutePlannerBinding;
import de.dennisguse.opentracks.p0.map.*;
import de.dennisguse.opentracks.p0.routes.ui.*;
import de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;
import java.util.*;
import java.util.concurrent.*;
import org.mapsforge.core.model.LatLong;

/** Foreground destination planning. Own location listener; no recording, workout or follow-state mutation. */
public final class RoutePlannerActivity extends AbstractActivity {
    private P09RoutePlannerBinding binding;
    private PlannerViewModel model;
    private OfflineMapView map;
    private PlannerPointsLayer overlay;
    private final ExecutorService loader=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private volatile boolean closed;
    private final Runnable locationExpiry=()->{if(!closed&&model!=null)renderLocation(model.location().getValue());};
    private boolean bindingTarget;
    private Bundle viewport;
    private List<Integer> targetValues=List.of();
    private AlertDialog searchDialog;
    private final androidx.activity.result.ActivityResultLauncher<String[]> importTopology=registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),uri->{if(uri==null)return;loader.execute(()->{try{var repo=new OfflineMapRepository(this);var current=repo.read().current();if(current==null)throw new java.io.IOException("Select a map first");String sha=PersistentPlaceIndex.sha256(new java.io.File(getFilesDir(),"offline-maps/"+current.id()+".map"));try(var stream=getContentResolver().openInputStream(uri)){if(stream==null)throw new java.io.IOException("Cannot read topology");RoadTopologyStore.importFile(getFilesDir(),stream,sha);}main.post(()->{if(!closed)message("OSM topology imported; map SHA verified");});}catch(Exception failure){main.post(()->{if(!closed)message("Topology import failed: "+failure.getMessage());});}});});
    private boolean pendingLocationStart;
    private final androidx.activity.result.ActivityResultLauncher<String[]> locationPermission=registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),result->{if(model!=null)model.requestLocation(pendingLocationStart);});
    private void locate(boolean asStart){
        if(model.saving())return;
        pendingLocationStart=asStart;model.mapMoved(false);map.setFollowing(true);
        if(model.locationPermitted())model.requestLocation(asStart);
        else locationPermission.launch(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION});
    }
    private void renderLocation(PlannerViewModel.LocationState value){
        main.removeCallbacks(locationExpiry);if(value==null)return;var fix=value.fix();String label;
        if(fix!=null&&PlannerLocation.recent(fix,SystemClock.elapsedRealtimeNanos())){
            long remaining=PlannerLocation.MAX_AGE_NANOS-(SystemClock.elapsedRealtimeNanos()-fix.elapsedNanos());main.postDelayed(locationExpiry,Math.max(1,remaining/1000000+1));
            String origin=getString(fix.cached()?R.string.p092_cached:R.string.p092_fresh);if(fix.approximate())origin+=" · "+getString(R.string.p092_approximate);
            label=getString(R.string.p092_accuracy,fix.accuracy(),origin,android.text.format.DateFormat.getTimeFormat(this).format(new java.util.Date(fix.timeMillis())));
            if(fix.accuracy()>150||fix.approximate())label+="\n"+getString(R.string.p092_warning);
            if(map.mapView()!=null&&!model.mapMoved()&&map.isFollowing()){
                map.mapView().setCenter(new LatLong(fix.point().latitude(),fix.point().longitude()));map.mapView().setZoomLevel((byte)16);
            }
        }else label=getString(fix==null?R.string.p092_unavailable:R.string.p092_stale);
        int detail=switch(value.status()){
            case LOCATION_PERMISSION_DENIED->R.string.p092_permission;
            case LOCATION_SERVICE_DISABLED->R.string.p092_disabled;
            case LOCATION_TIMEOUT->R.string.p092_timeout;
            case LOCATION_CANCELLED->R.string.p092_cancelled;
            case LOCATION_REQUESTING->R.string.p092_locating;
            default->0;
        };
        if(detail!=0)label+="\n"+getString(detail);
        binding.p092LocationStatus.setText(label);
        if(overlay!=null)overlay.location(PlannerLocation.recent(fix,SystemClock.elapsedRealtimeNanos())?fix:null);
        binding.p09Cancel.setEnabled(!model.saving()&&(value.busy()||model.state().getValue().busy()||model.search().getValue().busy()));
    }
    public static Intent intent(Context context){return new Intent(context,RoutePlannerActivity.class).putExtra("p09.fromLibrary",context instanceof RouteLibraryActivity).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);}
    @Override protected View createRootView(){binding=P09RoutePlannerBinding.inflate(getLayoutInflater());return binding.getRoot();}
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);viewport=saved;if(saved!=null)pendingLocationStart=saved.getBoolean("p092.pendingStart");setSupportActionBar(binding.p09Toolbar);
        if(getSupportActionBar()!=null){getSupportActionBar().setTitle(R.string.p09_title);getSupportActionBar().setDisplayHomeAsUpEnabled(true);}
        model=new ViewModelProvider(this).get(PlannerViewModel.class);map=new OfflineMapView(this);binding.p09Map.addView(map,new FrameLayout.LayoutParams(-1,-1));
        binding.getRoot().getViewTreeObserver().addOnGlobalLayoutListener(()->{
            float density=getResources().getDisplayMetrics().density;int available=binding.getRoot().getHeight()-binding.getRoot().getPaddingTop()-binding.getRoot().getPaddingBottom()-binding.p09Toolbar.getHeight();
            int height=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE?ViewGroup.LayoutParams.MATCH_PARENT:Math.min(Math.round(224*density),Math.max(Math.round(96*density),available-Math.round(100*density)));var params=binding.p09Panel.getLayoutParams();
            if(params.height!=height){params.height=height;binding.p09Panel.setLayoutParams(params);}
        });
        binding.p09Target.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> a){}public void onItemSelected(AdapterView<?> p,View v,int index,long id){if(!bindingTarget&&index==binding.p09Target.getSelectedItemPosition()&&index<targetValues.size())model.target(targetValues.get(index));}});
        binding.p09Calculate.setOnClickListener(v->model.calculate());binding.p09Cancel.setOnClickListener(v->model.cancel());binding.p09Manage.setOnClickListener(v->showStops());binding.p09Save.setOnClickListener(v->save());binding.p09Segments.setOnClickListener(v->segments());binding.p09Search.setOnClickListener(v->search());
        binding.p09Input.setOnEditorActionListener((v,action,event)->{if(action==android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH){search();return true;}return false;});
        binding.p092Locate.setOnClickListener(v->locate(false));binding.p092UseLocation.setOnClickListener(v->locate(true));
        model.location().observe(this,this::renderLocation);
        model.state().observe(this,this::render);model.search().observe(this,this::showSearch);
    }
    @Override protected void onResume(){super.onResume();renderLocation(model.location().getValue());loadMap();if(model.locationPermitted())model.requestLocation(false);}
    @Override protected void onStop(){model.cancelLocation();main.removeCallbacks(locationExpiry);super.onStop();}
    private void loadMap(){
        if(map.mapView()!=null){var position=map.mapView().getModel().mapViewPosition;viewport=new Bundle();viewport.putDouble("p09.lat",position.getCenter().latitude);viewport.putDouble("p09.lon",position.getCenter().longitude);viewport.putByte("p09.zoom",position.getZoomLevel());}
        loader.execute(()->{
            org.mapsforge.map.reader.MapFile opened=null;String error=null;
            try{var repository=new OfflineMapRepository(this);var maps=repository.read();if(maps.current()==null)throw new Failure(Reason.NO_MAP,-1,"");try{opened=repository.open(maps.current());}catch(Exception invalid){throw new Failure(Reason.CORRUPT_MAP,-1,"");}}
            catch(Exception problem){error=PlannerMessages.failure(this,problem);}
            var file=opened;String problem=error;main.post(()->{
                if(closed){if(file!=null)file.close();return;}
                if(file==null){map.clear();overlay=null;binding.p09Status.setText(problem);return;}
                try{
                    map.load(file);map.setOnViewportChanged(()->{if(!map.isFollowing())model.mapMoved(true);});int color=de.dennisguse.opentracks.ui.util.ThemeUtils.color(this,R.attr.gardeniaAccent);
                    overlay=new PlannerPointsLayer(getResources().getDisplayMetrics().density,color,(p,longPress)->{if(longPress)context(p);else select(p,model.target(),"");});
                    map.mapView().getLayerManager().getLayers().add(overlay);render(model.state().getValue());
                    if(viewport!=null&&viewport.containsKey("p09.zoom")){map.mapView().setCenter(new LatLong(viewport.getDouble("p09.lat"),viewport.getDouble("p09.lon")));map.mapView().setZoomLevel(viewport.getByte("p09.zoom"));viewport=null;}
                    else if(!model.state().getValue().draft().ordered().isEmpty())fit();
                    else map.mapView().setZoomLevel((byte)16);
                    renderLocation(model.location().getValue());
                }catch(RuntimeException invalid){file.close();map.clear();overlay=null;binding.p09Status.setText(R.string.p09_error_corrupt_map);}
            });
        });
    }
    private void render(PlannerViewModel.State value){
        if(value==null)return;if(value.saved()!=null&&getIntent().getBooleanExtra("p09.fromLibrary",false)){Toast.makeText(this,R.string.p09_saved,Toast.LENGTH_LONG).show();finish();return;}binding.p09Status.setText(value.status());binding.p09Cancel.setEnabled(!model.saving()&&(value.busy()||model.location().getValue().busy()||model.search().getValue().busy()));binding.p09Save.setEnabled(!value.busy()&&value.plan()!=null&&value.saved()==null);binding.p09Segments.setEnabled(value.plan()!=null);binding.p09Calculate.setEnabled(!model.saving()&&value.draft().complete());binding.p09Manage.setEnabled(!model.saving());binding.p09Target.setEnabled(!model.saving());binding.p09Input.setEnabled(!model.saving());binding.p09Search.setEnabled(!model.saving()&&!model.search().getValue().busy());
        binding.p092Locate.setEnabled(!model.saving());binding.p092UseLocation.setEnabled(!model.saving());
        buttonStates();
        if(overlay!=null)overlay.bind(value.draft(),value.plan());
        invalidateOptionsMenu();
        var labels=new ArrayList<String>(List.of(getString(R.string.p09_start),getString(R.string.p09_end),getString(R.string.p09_via)));var values=new ArrayList<Integer>(List.of(0,1,2));
        for(int i=0;i<value.draft().vias().size();i++){labels.add(getString(R.string.p09_replace_via,i+1));values.add(3+i);}
        if(model.target()>=100&&model.target()-100<=value.draft().vias().size()){labels.add(getString(R.string.p09_insert_via,model.target()-99));values.add(model.target());}
        if(!values.equals(targetValues)){
            bindingTarget=true;targetValues=List.copyOf(values);var adapter=new ArrayAdapter<>(this,R.layout.p091_spinner_item,labels);adapter.setDropDownViewResource(R.layout.p091_spinner_item);binding.p09Target.setAdapter(adapter);binding.p09Target.setSelection(Math.max(0,targetValues.indexOf(model.target())));bindingTarget=false;
        }else{int selected=values.indexOf(model.target());if(selected>=0&&binding.p09Target.getSelectedItemPosition()!=selected)binding.p09Target.setSelection(selected);}
    }
    private void buttonStates(){for(var button:List.of(binding.p09Calculate,binding.p09Cancel,binding.p09Save,binding.p09Manage,binding.p09Search,binding.p09Segments))button.setAlpha(button.isEnabled()?1f:.45f);}
    private void select(Geo point,int target,String name){
        if(model.saving())return;
        var draft=model.state().getValue().draft();var stop=new PlannerDraft.Stop(point,name);
        try{
            if(target==0){model.target(1);model.update(draft.replace(0,stop));}
            else if(target==1)model.update(draft.replace(-1,stop));
            else if(target==2)model.update(draft.insert(draft.vias().size(),stop));
            else if(target>=100){model.target(2);model.update(draft.insert(Math.min(target-100,draft.vias().size()),stop));}
            else model.update(draft.replace(target-2,stop));
            render(model.state().getValue());
        }catch(IllegalArgumentException|IndexOutOfBoundsException invalid){message(getString(R.string.p09_stop_limit));}
    }
    private void context(Geo point){if(model.saving())return;new AlertDialog.Builder(this).setTitle(String.format(Locale.ROOT,"%.6f, %.6f",point.latitude(),point.longitude())).setItems(new String[]{getString(R.string.p09_start),getString(R.string.p09_end),getString(R.string.p09_via),getString(R.string.p09_replace)},(d,index)->{if(index<3)select(point,index,"");else replaceSelected(point);}).show();}
    private void replaceSelected(Geo point){
        var draft=model.state().getValue().draft();int target=model.target();
        boolean existing=target==0&&draft.start()!=null||target==1&&draft.end()!=null||target>=3&&target<3+draft.vias().size();
        if(!existing){message(getString(R.string.p09_choose_existing));return;}select(point,target,"");
    }
    private void showStops(){
        var draft=model.state().getValue().draft();var rows=new ArrayList<String>();rows.add("S · "+(draft.start()==null?getString(R.string.p09_select_start):draft.start().label()));
        for(int i=0;i<draft.vias().size();i++)rows.add("W"+(i+1)+" · "+draft.vias().get(i).label());rows.add("E · "+(draft.end()==null?getString(R.string.p09_select_end):draft.end().label()));
        new AlertDialog.Builder(this).setTitle(getString(R.string.p09_route_order,draft.vias().size())).setItems(rows.toArray(new String[0]),(d,index)->{
            if(index==0){model.target(0);render(model.state().getValue());return;}if(index==rows.size()-1){model.target(1);render(model.state().getValue());return;}editVia(index-1);
        }).setPositiveButton(R.string.p09_add_on_map,(d,w)->{model.target(2);render(model.state().getValue());}).setNegativeButton(android.R.string.cancel,null).show();
    }
    private void editVia(int index){
        var draft=model.state().getValue().draft();if(index>=draft.vias().size())return;
        var labels=new ArrayList<String>();var actions=new ArrayList<Runnable>();
        labels.add(getString(R.string.p09_replace_on_map));actions.add(()->{model.target(index+3);render(model.state().getValue());});
        labels.add(getString(R.string.p09_insert_before));actions.add(()->{model.target(100+index);render(model.state().getValue());});
        if(index>0){labels.add(getString(R.string.p09_move_up));actions.add(()->{model.target(2);model.update(draft.move(index,index-1));});}
        if(index<draft.vias().size()-1){labels.add(getString(R.string.p09_move_down));actions.add(()->{model.target(2);model.update(draft.move(index,index+1));});}
        labels.add(getString(R.string.p09_delete_via));actions.add(()->new AlertDialog.Builder(this).setTitle(R.string.p09_delete_via).setMessage(getString(R.string.p09_delete_confirm,index+1)).setNegativeButton(android.R.string.cancel,null).setPositiveButton(R.string.p09_delete_via,(d,w)->{model.target(2);model.update(draft.remove(index));}).show());
        new AlertDialog.Builder(this).setTitle(getString(R.string.p09_via_title,index+1)).setItems(labels.toArray(new String[0]),(d,w)->actions.get(w).run()).show();
    }
    private void search(){
        String text=binding.p09Input.getText().toString().strip();if(text.isEmpty()){binding.p09Input.setError(getString(R.string.p09_enter_place));return;}
        getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(binding.p09Input.getWindowToken(),0);binding.p09Input.clearFocus();
        var coordinate=PlannerDraft.coordinates(text);if(coordinate!=null){select(coordinate.point(),model.target(),"");if(map.mapView()!=null){map.mapView().setCenter(new LatLong(coordinate.point().latitude(),coordinate.point().longitude()));map.mapView().setZoomLevel((byte)16);}return;}
        if(text.contains(",")&&coordinateLike(text)){binding.p09Input.setError(getString(R.string.p09_bad_coordinate));return;}
        if(map.mapView()==null){message(getString(R.string.p09_error_no_map));return;}if(model.wholeMapSearch())model.searchAll(text);else model.search(text,map.mapView().getBoundingBox());
    }
    private void showSearch(PlannerViewModel.Search result){
        if(searchDialog!=null&&(result.busy()||result.places().isEmpty())){searchDialog.dismiss();searchDialog=null;}
        binding.p09Search.setEnabled(!model.saving()&&!result.busy());binding.p09Cancel.setEnabled(!model.saving()&&(result.busy()||model.location().getValue().busy()||model.state().getValue().busy()));buttonStates();if(result.busy()){binding.p09Status.setText(result.status());return;}if(result.status().isEmpty())return;
        if(result.places().isEmpty()){binding.p09Status.setText(result.status());return;}
        if(searchDialog!=null)searchDialog.dismiss();searchDialog=new AlertDialog.Builder(this).setTitle(result.status()).setItems(result.places().stream().map(p->p.name()+" · "+new PlannerDraft.Stop(p.position(),"").coordinates()).toArray(String[]::new),(d,index)->{var p=result.places().get(index);model.clearSearch();select(p.position(),model.target(),p.name());if(map.mapView()!=null){map.mapView().setCenter(new LatLong(p.position().latitude(),p.position().longitude()));map.mapView().setZoomLevel((byte)16);}}).setNegativeButton(android.R.string.cancel,(d,w)->model.clearSearch()).create();searchDialog.setOnCancelListener(d->model.clearSearch());searchDialog.show();
    }
    private boolean coordinateLike(String text){try{for(String part:text.split(",",-1))Double.parseDouble(part.strip());return true;}catch(NumberFormatException name){return false;}}
    private void save(){
        var input=new EditText(this);input.setId(R.id.p09_name_input);input.setSingleLine(true);input.setHint(R.string.p09_route_name);input.setText(R.string.p09_default_name);input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(256)});
        var dialog=new AlertDialog.Builder(this).setTitle(R.string.p09_save).setView(input).setNegativeButton(android.R.string.cancel,null).setPositiveButton(R.string.p09_save,null).create();dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{String name=input.getText().toString().strip();if(name.isEmpty()){input.setError(getString(R.string.p09_name_required));return;}model.save(name);dialog.dismiss();}));dialog.show();
    }
    private void segments(){
        var state=model.state().getValue();if(state.plan()==null)return;var text=new StringBuilder(getString(R.string.p09_geometry_hint)+"\n");int i=0;
        for(var leg:state.plan().legs())text.append("\n"+getString(R.string.p09_leg_distance,++i,leg.meters()));i=0;
        for(var snap:state.plan().snaps())text.append("\n"+getString(R.string.p09_snap_distance,++i,snap.meters()));message(text.toString());
    }
    private void message(String text){var view=new TextView(this);view.setText(text);view.setTextIsSelectable(true);view.setPadding(24,16,24,16);var scroll=new ScrollView(this);scroll.addView(view);new AlertDialog.Builder(this).setView(scroll).setPositiveButton(android.R.string.ok,null).show();}
    public void fit(){model.mapMoved(true);if(map.mapView()==null)return;var state=model.state().getValue();var stops=state.draft().ordered();if(stops.isEmpty())return;var geometry=state.plan()==null?stops.stream().map(PlannerDraft.Stop::point).toList():state.plan().geometry();var points=geometry.stream().map(p->new de.dennisguse.opentracks.p0.app.RouteGeometry.Point(p.latitude(),p.longitude(),false)).toList();int tileSize=map.mapView().getModel().displayModel.getTileSize(),bottomInset=Math.min(Math.round(48*getResources().getDisplayMetrics().density),map.getHeight()/4);var fit=MapViewport.fit(points,Math.max(97,map.getWidth()),Math.max(97,map.getHeight()-bottomInset),tileSize);long mapSize=org.mapsforge.core.util.MercatorProjection.getMapSize(fit.zoom(),tileSize);double centerY=org.mapsforge.core.util.MercatorProjection.latitudeToPixelY(fit.latitude(),mapSize)+bottomInset/2d;double latitude=org.mapsforge.core.util.MercatorProjection.pixelYToLatitude(Math.max(1,Math.min(mapSize-1,centerY)),mapSize);map.mapView().setCenter(new LatLong(latitude,fit.longitude()));map.mapView().setZoomLevel(fit.zoom());}
    @Override public boolean onCreateOptionsMenu(Menu menu){menu.add(0,1,0,R.string.p09_fit);menu.add(0,2,1,R.string.p09_library);menu.add(0,3,2,R.string.p09_search_area).setCheckable(true).setChecked(!model.wholeMapSearch());menu.add(0,4,3,R.string.p09_open_saved);menu.add(0,5,4,R.string.p09_maps);menu.add(0,6,5,R.string.p092_settings);menu.add(0,8,7,R.string.p092_import_topology);menu.add(0,9,8,R.string.p092_nearby);
        if(de.dennisguse.opentracks.BuildConfig.ROUTING_LAB)menu.add(0,7,6,"Offline Routing Lab");return true;}
    @Override public boolean onPrepareOptionsMenu(Menu menu){menu.findItem(4).setVisible(model.state().getValue().saved()!=null);return super.onPrepareOptionsMenu(menu);}
    @Override public boolean onOptionsItemSelected(MenuItem item){if(item.getItemId()==9){var groups=model.snapCandidates();if(groups.isEmpty()||groups.get(0).isEmpty()){message(getString(R.string.p092_no_candidates));return true;}var candidates=groups.get(0);new AlertDialog.Builder(this).setTitle(R.string.p092_nearby).setItems(candidates.stream().map(c->getString(R.string.p092_candidate,c.meters())).toArray(String[]::new),(d,index)->select(candidates.get(index).road(),0,getString(R.string.p092_road_start))).setNegativeButton(android.R.string.cancel,null).show();return true;}if(item.getItemId()==8){importTopology.launch(new String[]{"application/octet-stream","application/x-sqlite3","application/vnd.sqlite3","*/*"});return true;}if(item.getItemId()==6){startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));return true;}if(item.getItemId()==7&&de.dennisguse.opentracks.BuildConfig.ROUTING_LAB){try{startActivity(new Intent().setClassName(this,"de.dennisguse.opentracks.p0.routes.planner.RoutingLabActivity"));}catch(android.content.ActivityNotFoundException missing){message("Routing Lab unavailable");}return true;}if(item.getItemId()==1){model.mapMoved(true);fit();return true;}if(item.getItemId()==2){if(getIntent().getBooleanExtra("p09.fromLibrary",false))finish();else startActivity(RouteLibraryActivity.intent(this));return true;}if(item.getItemId()==3){item.setChecked(!item.isChecked());model.wholeMapSearch(!item.isChecked());return true;}if(item.getItemId()==5){startActivity(new Intent(this,P06MapActivity.class));return true;}if(item.getItemId()==4){var id=model.state().getValue().saved();if(id!=null)startActivity(RouteDetailActivity.intent(this,id));return true;}return super.onOptionsItemSelected(item);}
    @Override protected void onSaveInstanceState(Bundle out){if(map.mapView()!=null){var v=map.mapView().getModel().mapViewPosition;out.putBoolean("p092.pendingStart",pendingLocationStart);out.putDouble("p09.lat",v.getCenter().latitude);out.putDouble("p09.lon",v.getCenter().longitude);out.putByte("p09.zoom",v.getZoomLevel());}super.onSaveInstanceState(out);}
    @Override protected void onDestroy(){closed=true;main.removeCallbacks(locationExpiry);loader.shutdownNow();if(searchDialog!=null)searchDialog.dismiss();map.clear();super.onDestroy();}
    public OfflineMapView offlineMap(){return map;}
}
