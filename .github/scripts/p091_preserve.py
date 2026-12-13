"""Protect the verified P090 product, historic releases, engine and limits byte for byte."""
import json,subprocess
from pathlib import Path
BASE='fb04f33c02095aa0467c5feee5164635f4c14f2e'
def git(*args):return subprocess.check_output(['git',*args],text=True).strip()
NAVIGATION_PATH='src/androidTest/java/de/dennisguse/opentracks/p0/P071NavigationTest.java'
def navigation_waiter_contract(previous,current):
    # Only the two existing bounded predicates may defer while a root recreates.
    # Keep every original test, native click, assertion, timeout and other byte.
    pairs=[('main(()->v.set(((android.widget.ListView)current().findViewById(R.id.p0_history_list)).getAdapter().getCount()==1));', 'main(()->{Activity a=current();if(a instanceof P0HistoryActivity)v.set(((android.widget.ListView)a.findViewById(R.id.p0_history_list)).getAdapter().getCount()==1);});'), ('main(()->v.set(current().findViewById(R.id.p0_workout_pane).isShown()));', 'main(()->{Activity a=current();if(a instanceof P0HistoryActivity)v.set(a.findViewById(R.id.p0_workout_pane).isShown());});')]
    for old,new in pairs:
        if previous.count(old)!=1:raise ValueError('Original navigation predicate missing/changed')
        previous=previous.replace(old,new)
    if current!=previous:raise ValueError('Original navigation assertions/actions changed beyond two nullable-root wait guards')
def check():
    allowed={
      'src/main/java/de/dennisguse/opentracks/p0/routes/ui/RouteLibraryActivity.java',
      'src/main/java/de/dennisguse/opentracks/p0/routes/ui/RouteDetailActivity.java',
      'src/main/java/de/dennisguse/opentracks/p0/routes/planner/RoutePlannerActivity.java',
      'src/main/java/de/dennisguse/opentracks/p0/routes/planner/PlannerViewModel.java',
      'src/main/java/de/dennisguse/opentracks/p0/routes/planner/PlannerMessages.java',
      'src/main/res/layout/p08_route_library.xml','src/main/res/layout-land/p08_route_library.xml','src/main/res/layout-land/p08_route_detail.xml','src/main/res/layout-land/p09_route_planner.xml','src/main/res/layout/p09_route_planner.xml','src/main/res/layout/p091_spinner_item.xml',
      'src/main/res/values/p08_routes.xml','src/main/res/values-zh/p08_routes.xml','src/main/res/values/p09_strings.xml','src/main/res/values-zh/p09_strings.xml','src/main/res/values/p091_ids.xml',
      'src/androidTest/java/de/dennisguse/opentracks/p0/routes/planner/P09PlannerUiTest.java',NAVIGATION_PATH}
    for path in git('diff','--name-only',BASE,'--','src','build.gradle','gradle','gradle.properties','proguard-p0.pro','lint.xml').splitlines():
        if path not in allowed:raise ValueError('Protected P090 source changed: '+path)
    protected=git('diff','--name-only',BASE,'--','.github/p09','.github/workflows/p09-release.yml','.github/workflows/p09-delivery.yml','.github/workflows/p09-route-planner.yml','docs/p0-9','docs/p0-8-1')
    if protected:raise ValueError('Historical evidence/pipeline changed: '+protected)
    # The original assertions stay; only visible resource labels and delete confirmation adapt.
    path='src/androidTest/java/de/dennisguse/opentracks/p0/routes/planner/P09PlannerUiTest.java'
    previous=git('show',BASE+':'+path)+'\n'
    for old,new in [('Choose an existing route point to replace in Stops.','p09_choose_existing'),('Move up','p09_move_up'),('Delete waypoint','p09_delete_via'),('Replace on map / input','p09_replace_on_map')]:previous=previous.replace('withText("'+old+'")','withText(R.string.'+new+')')
    previous=previous.replace('onView(withText(R.string.p09_delete_via)).inRoot(isDialog()).perform(click());assertEquals(19','onView(withText(R.string.p09_delete_via)).inRoot(isDialog()).perform(click());onView(withId(android.R.id.button1)).inRoot(isDialog()).perform(click());assertEquals(19')
    prefix=previous[:previous.rfind('}')]
    if not Path(path).read_text().startswith(prefix):raise ValueError('Original planner assertions changed')
    navigation_waiter_contract(git('show',BASE+':'+NAVIGATION_PATH)+'\n',Path(NAVIGATION_PATH).read_text())
    previous=json.loads(git('show',BASE+':release-ledger.json'));current=json.loads(Path('release-ledger.json').read_text());audit=json.loads(Path('docs/p0-9-1/evidence/version-audit.json').read_text())
    code=audit['candidate'];assert code==audit['maximumObservedCode']+1 and not audit['candidateInUse'] and not audit['tagExists']
    assert current['allocations'][:-1]==previous['allocations'] and current['codeHighWater']==code
    assert current['allocations'][-1]=={'versionName':'v0.1.0-p0.9.1','versionCode':code,'commit':None,'classification':'reserved-p091-test','tag':'test-p0-v0.1.0-p0.9.1','allocationBasisCommit':BASE}
    from release_policy import properties
    assert properties(Path('version.properties').read_text())=={'VERSION_NAME':'v0.1.0-p0.9.1','VERSION_NAME_FULL':'v0.1.0-p0.9.1','VERSION_CODE':str(code)}
    print('P090 engine, resource limits, recording/GPS/BLE/database/map/store/follow, original tests and historic releases protected; P091 version uniquely reserved:',code)
if __name__=='__main__':check()
