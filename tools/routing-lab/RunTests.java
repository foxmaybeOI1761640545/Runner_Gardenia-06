import org.junit.runner.*;
import org.junit.runner.notification.*;
import java.nio.file.*;
import java.util.*;
public final class RunTests {
 public static void main(String[] args)throws Exception{
  var out=Path.of(args[0]);Files.createDirectories(out);int failures=0;
  for(int i=1;i<args.length;i++){
   var cases=new ArrayList<String>();var core=new JUnitCore();
   core.addListener(new RunListener(){long start;String failure;public void testStarted(Description d){start=System.nanoTime();failure=null;}public void testFailure(Failure f){failure=f.getTrace();}public void testFinished(Description d){cases.add("<testcase classname=\""+d.getClassName()+"\" name=\""+d.getMethodName()+"\" time=\""+(System.nanoTime()-start)/1e9+"\">"+(failure==null?"":"<failure>"+esc(failure)+"</failure>")+"</testcase>");}public void testIgnored(Description d){cases.add("<testcase classname=\""+d.getClassName()+"\" name=\""+d.getMethodName()+"\"><skipped/></testcase>");}});
   Result result=core.run(Class.forName(args[i]));failures+=result.getFailureCount();String xml="<testsuite name=\""+args[i]+"\" tests=\""+(result.getRunCount()+result.getIgnoreCount())+"\" failures=\""+result.getFailureCount()+"\" errors=\"0\" skipped=\""+result.getIgnoreCount()+"\">"+String.join("",cases)+"</testsuite>";Files.writeString(out.resolve("TEST-"+args[i]+".xml"),xml);System.out.println(args[i]+": executed="+result.getRunCount()+" failures="+result.getFailureCount()+" skipped="+result.getIgnoreCount());for(var f:result.getFailures())System.out.println(f.getTrace());
  }if(failures!=0)System.exit(1);
 }
 static String esc(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");}
}
