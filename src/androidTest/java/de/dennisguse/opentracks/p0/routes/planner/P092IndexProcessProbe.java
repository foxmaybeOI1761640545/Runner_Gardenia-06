package de.dennisguse.opentracks.p0.routes.planner;
import android.app.Application;
import android.content.Context;
import android.os.SystemClock;
import androidx.lifecycle.*;
import androidx.test.platform.app.InstrumentationRegistry;
import de.dennisguse.opentracks.BuildConfig;
import de.dennisguse.opentracks.p0.map.OfflineMapRepository;
import org.json.JSONObject;
import org.junit.*;
import java.io.*;import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.security.MessageDigest;import java.util.*;import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;
/** Run only under Android Test Orchestrator with clearPackageData=false. Two real process lifetimes. */
@P092ProcessOnly @FixMethodOrder(org.junit.runners.MethodSorters.NAME_ASCENDING)
public class P092IndexProcessProbe {
 private final Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
 private static final String SHA="5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e";
 private File proof(){return new File(app.getFilesDir(),"p092-process-index-proof.json");}
 private void main(Runnable r){InstrumentationRegistry.getInstrumentation().runOnMainSync(r);}
 private void delete(File folder)throws Exception{if(folder.exists())try(var paths=Files.walk(folder.toPath())){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.delete(p);}}
 private PlannerViewModel.Search lookup()throws Exception{
  var store=new ViewModelStore();var model=new AtomicReference<PlannerViewModel>();
  main(()->{var factory=new ViewModelProvider.Factory(){@SuppressWarnings("unchecked") @Override public <T extends ViewModel>T create(Class<T> type){return (T)new PlannerViewModel((Application)app.getApplicationContext(),new SavedStateHandle());}};model.set(new ViewModelProvider(store,factory).get(PlannerViewModel.class));model.get().searchAll("东山县");});
  try{long until=SystemClock.elapsedRealtime()+240000;var result=new AtomicReference<PlannerViewModel.Search>();do{main(()->result.set(model.get().search().getValue()));if(!result.get().busy()){assertFalse(result.get().status(),result.get().places().isEmpty());return result.get();}SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<until);throw new AssertionError("Persistent name index timed out");}finally{main(store::clear);}
 }
 private String fingerprint(PlannerViewModel.Search result)throws Exception{var hash=MessageDigest.getInstance("SHA-256").digest(result.places().toString().getBytes(StandardCharsets.UTF_8));var text=new StringBuilder();for(byte b:hash)text.append(String.format(Locale.ROOT,"%02x",b&255));return text.toString();}
 @Test public void firstProcessBuildsIndex()throws Exception{
  assertEquals("false",InstrumentationRegistry.getArguments().getString("clearPackageData"));
  delete(new File(app.getFilesDir(),"place-index"));delete(new File(app.getFilesDir(),"offline-maps"));proof().delete();
  OfflineMapRepository.Entry entry;try(var in=InstrumentationRegistry.getInstrumentation().getContext().getAssets().open("p061/real.map")){entry=new OfflineMapRepository(app).importMap(in,"P092 actual process-restart map").current();}
  assertEquals(SHA,PersistentPlaceIndex.sha256(new File(app.getFilesDir(),"offline-maps/"+entry.id()+".map")));long started=SystemClock.elapsedRealtime();var result=lookup();assertFalse(result.cached());assertTrue(result.indexedPlaces()>100000);
  var json=new JSONObject().put("firstPid",android.os.Process.myPid()).put("mapSha256",SHA).put("indexVersion",PersistentPlaceIndex.VERSION).put("resultFingerprint",fingerprint(result)).put("resultCount",result.places().size()).put("indexedRows",result.indexedPlaces()).put("coldMillis",SystemClock.elapsedRealtime()-started).put("source",BuildConfig.SOURCE_COMMIT);
  try(var out=new FileOutputStream(proof())){out.write(json.toString().getBytes(StandardCharsets.UTF_8));out.getFD().sync();}
 }
 @Test public void secondProcessReusesIdenticalIndex()throws Exception{
  assertTrue("Orchestrator must retain files and execute first method first",proof().isFile());var previous=new JSONObject(new String(Files.readAllBytes(proof().toPath()),StandardCharsets.UTF_8));assertNotEquals("A real target process restart is required",previous.getInt("firstPid"),android.os.Process.myPid());assertEquals(BuildConfig.SOURCE_COMMIT,previous.getString("source"));long started=SystemClock.elapsedRealtime();var result=lookup();assertTrue(result.cached());assertEquals(previous.getString("resultFingerprint"),fingerprint(result));assertEquals(previous.getInt("indexedRows"),result.indexedPlaces());assertEquals(previous.getInt("resultCount"),result.places().size());
  previous.put("secondPid",android.os.Process.myPid()).put("cachedMillis",SystemClock.elapsedRealtime()-started).put("cachedIndexVerified",true).put("identicalOrderedSearchVerified",true).put("physicalGnss",false);
  String configured=InstrumentationRegistry.getArguments().getString("additionalTestOutputDir");File folder=new File(configured!=null?new File(configured):new File(app.getExternalMediaDirs()[0],"additional_test_output"),"p092-process");assertTrue(folder.isDirectory()||folder.mkdirs());Files.write(new File(folder,"process-restart.json").toPath(),previous.toString(2).getBytes(StandardCharsets.UTF_8));
 }
}
