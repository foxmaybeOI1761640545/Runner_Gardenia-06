package de.dennisguse.opentracks.p0.routes.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import de.dennisguse.opentracks.AbstractActivity;
import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.databinding.P08RouteDetailBinding;
import de.dennisguse.opentracks.p0.routes.*;
import de.dennisguse.opentracks.p0.routes.planner.PlannerMessages;
import java.util.UUID;

/** Verified planned-route detail; local aliases and deletions only affect the independent route store. */
public final class RouteDetailActivity extends AbstractActivity {
    public static final String ID = "p08.route.id", ACTION = "p08.route.action";
    private P08RouteDetailBinding binding;
    private RouteLibraryViewModel model;
    private UUID id;
    private RouteFollowController follow;
    private final androidx.activity.result.ActivityResultLauncher<String[]> followPermission=registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),result->{if(de.dennisguse.opentracks.util.PermissionRequester.GPS.hasPermission(this))follow.start(id);});
    private int pendingAction, restoredScroll;
    private boolean restorePending,pendingStart;
    public static Intent intent(Context c, UUID id) { return new Intent(c, RouteDetailActivity.class).putExtra(ID, id.toString()).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP); }
    @Override protected View createRootView() { binding = P08RouteDetailBinding.inflate(getLayoutInflater()); return binding.getRoot(); }
    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved); restorePending=saved!=null;if(saved!=null)restoredScroll=saved.getInt("detailScroll");setSupportActionBar(binding.p08DetailToolbar);
        if (getSupportActionBar() != null) { getSupportActionBar().setTitle(R.string.p08_detail_title); getSupportActionBar().setDisplayHomeAsUpEnabled(true); }
        model = new ViewModelProvider(this).get(RouteLibraryViewModel.class);follow=RouteFollowController.get(this);
        try { id = UUID.fromString(getIntent().getStringExtra(ID)); } catch (IllegalArgumentException | NullPointerException invalid) { binding.p08DetailStatus.setText(R.string.p08_route_missing); binding.p08DetailRename.setEnabled(false); binding.p08DetailDelete.setEnabled(false);binding.p08DetailMap.setEnabled(false);binding.p08FollowSelect.setEnabled(false);binding.p08FollowStartPause.setEnabled(false);binding.p08FollowEnd.setEnabled(false); return; }
        pendingAction = saved == null ? getIntent().getIntExtra(ACTION, 0) : 0;
        binding.p08DetailMap.setOnClickListener(v->startActivity(RouteMapActivity.intent(this,id)));
        binding.p08FollowSelect.setOnClickListener(v->follow.select(id));
        binding.p08FollowStartPause.setOnClickListener(v->{
            var current=follow.snapshot();if(id.equals(current.id())&&current.phase()==RouteFollowController.Phase.FOLLOWING){follow.pause();return;}
            if(de.dennisguse.opentracks.util.PermissionRequester.GPS.hasPermission(this))follow.start(id);
            else{pendingStart=true;if(id.equals(current.id())&&current.route()!=null&&!current.loading())completeStart();else follow.select(id);}
        });
        binding.p08FollowEnd.setOnClickListener(v->follow.end());follow.state().observe(this,s->{renderFollow();completeStart();});
        binding.p08DetailRename.setOnClickListener(v -> rename()); binding.p08DetailDelete.setOnClickListener(v -> delete()); model.state().observe(this, this::render);
    }
    @Override protected void onStart() { super.onStart(); if (id != null) model.refresh(id); }
    @Override protected void onSaveInstanceState(Bundle out){out.putInt("detailScroll",binding.p08DetailScroll.getScrollY());super.onSaveInstanceState(out);}
    private void render(RouteLibraryViewModel.State state) {
        if(state.route()!=null&&id!=null)follow.updateAlias(id,state.route().displayName());
        if (state.deleted()) { finish(); return; }
        binding.p08DetailMap.setEnabled(!state.loading()&&state.route()!=null);
        binding.p08DetailProgress.setVisibility(state.loading() ? View.VISIBLE : View.GONE); var entry = state.entry();
        binding.p08DetailRename.setEnabled(!state.loading() && state.route() != null); binding.p08DetailDelete.setEnabled(!state.loading() && entry != null);
        binding.p08DetailStatus.setText(state.loading() ? getString(R.string.p08_library_loading) : state.error() != null ? getString(R.string.p08_detail_error, state.error()) : entry == null ? getString(R.string.p08_route_missing) : getString(R.string.p08_local_route_hint));
        if (entry != null) {
            binding.p08DetailName.setText(entry.displayName());
            String metadata = getString(R.string.p08_detail_summary, RouteUiFormat.distance(this, entry), entry.pointCount(), entry.segmentCount(), RouteUiFormat.date(entry.importedAtMillis()), RouteUiFormat.filename(this, entry.sourceFileName()), entry.sourceType().name());
            if (state.route() != null) {
                Route route = state.route(); metadata += "\n\n" + getString(R.string.p08_original_name, route.originalName().isEmpty() ? getString(R.string.p08_not_provided) : route.originalName());
                String description = PlannerMessages.description(this, route);
                metadata += "\n\n" + getString(R.string.p08_description, description.isEmpty() ? getString(R.string.p08_not_provided) : description);
                if (route.metadata().containsKey("type")) metadata += "\n\n" + getString(R.string.p08_route_type, PlannerMessages.type(this, route));
            }
            binding.p08DetailMetadata.setText(metadata);
            if(restorePending&&!state.loading()){
                restorePending=false;binding.p08DetailScroll.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
                    @Override public boolean onPreDraw(){binding.p08DetailScroll.getViewTreeObserver().removeOnPreDrawListener(this);binding.p08DetailScroll.scrollTo(0,restoredScroll);return true;}
                });
            }
        }
        renderFollow();
        if (!state.loading() && entry != null && pendingAction != 0) { int action = pendingAction; pendingAction = 0; if (action == 1 && state.route() != null) rename(); else if (action == 2) delete(); }
    }
    private void completeStart(){
        if(!pendingStart||id==null)return;var current=follow.snapshot();if(!id.equals(current.id())||current.loading()||current.route()==null)return;pendingStart=false;
        if(current.progress()!=null&&current.progress().status()==de.dennisguse.opentracks.p0.routes.follow.RouteMatcher.Status.UNSUPPORTED_GEOMETRY){follow.start(id);return;}
        if(de.dennisguse.opentracks.util.PermissionRequester.GPS.hasPermission(this))follow.start(id);else followPermission.launch(de.dennisguse.opentracks.p0.app.P0PermissionPolicy.location().toArray(new String[0]));
    }
    private void renderFollow(){
        if(follow==null||id==null)return;var current=follow.snapshot();var data=model.state().getValue();boolean same=id.equals(current.id()),ready=!data.loading()&&data.route()!=null;
        binding.p08FollowSelect.setEnabled(ready&&!current.loading());binding.p08FollowStartPause.setEnabled(ready&&!current.loading()&&!(same&&current.progress()!=null&&current.progress().status()==de.dennisguse.opentracks.p0.routes.follow.RouteMatcher.Status.UNSUPPORTED_GEOMETRY));binding.p08FollowEnd.setEnabled(same&&current.phase()!=RouteFollowController.Phase.ENDED&&!current.loading());
        binding.p08FollowStartPause.setText(same&&current.phase()==RouteFollowController.Phase.FOLLOWING?R.string.p08_pause_following:R.string.p08_start_following);
        binding.p08FollowStatus.setText(same?RouteFollowFormat.status(this,current):getString(R.string.p08_follow_not_selected));
        binding.p08FollowMetrics.setVisibility(same?View.VISIBLE:View.GONE);binding.p08FollowMetrics.setText(same?RouteFollowFormat.metrics(this,current.progress()):"");
    }
    private void rename() {
        var state = model.state().getValue(); if (state.loading() || state.route() == null) return;
        EditText input = new EditText(this); input.setId(R.id.p08_rename_input); input.setSingleLine(true); input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES); input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(Route.MAX_DISPLAY_NAME_CHARS)}); input.setText(state.route().displayName()); input.setSelection(input.length()); input.setHint(R.string.p08_local_name_hint);
        int padding = Math.round(20 * getResources().getDisplayMetrics().density); var holder = new android.widget.FrameLayout(this); holder.setPadding(padding, 0, padding, 0); holder.addView(input);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(R.string.p08_rename_route).setMessage(R.string.p08_rename_explanation).setView(holder).setNegativeButton(android.R.string.cancel, null).setPositiveButton(android.R.string.ok, null).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> { String name = input.getText().toString().strip(); if (name.isEmpty()) { input.setError(getString(R.string.p08_name_required)); return; } model.rename(id, name); dialog.dismiss(); })); dialog.show();
    }
    private void delete() {
        var state = model.state().getValue(); if (state.loading() || state.entry() == null) return;
        String message=getString(R.string.p08_delete_confirm,state.entry().displayName());if(id.equals(follow.snapshot().id()))message+="\n\n"+getString(R.string.p08_delete_selected_follow);
        new AlertDialog.Builder(this).setTitle(R.string.p08_delete_route).setMessage(message).setNegativeButton(android.R.string.cancel,null).setPositiveButton(R.string.p08_delete_route,(d,w)->{follow.endForDeletion(id);model.delete(id);}).show();
    }
}
