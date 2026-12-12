package de.dennisguse.opentracks.p0.map;
import java.io.IOException;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class HistoryMapSelectorTest {
    private static final class Maps implements HistoryMapSelector.Source<String,String>{
        final List<String> opened=new ArrayList<>(),closed=new ArrayList<>();
        public String open(String e)throws IOException{opened.add(e);if(e.equals("corrupt"))throw new IOException();return e;}
        public boolean covers(String h)throws IOException{if(h.equals("read-error"))throw new IOException();return h.startsWith("full");}
        public void close(String h){closed.add(h);}
    }
    @Test public void noInstalledMapsFallsBack(){var m=new Maps();assertNull(HistoryMapSelector.select(List.<String>of(),null,m,()->false));assertTrue(m.opened.isEmpty());}
    @Test public void selectedMapHasPriorityAndOwnershipTransfers(){var m=new Maps();var r=HistoryMapSelector.select(List.of("full-other","full-current"),"full-current",m,()->false);assertEquals("full-current",r.entry());assertTrue(m.closed.isEmpty());assertEquals(List.of("full-current"),m.opened);}
    @Test public void partialMapCannotBeSelected(){var m=new Maps();assertNull(HistoryMapSelector.select(List.of("partial"),"partial",m,()->false));assertEquals(List.of("partial"),m.closed);}
    @Test public void otherInstalledMapCanCoverWholeRoute(){var entries=List.of("full-other","partial");var m=new Maps();assertEquals("full-other",HistoryMapSelector.select(entries,"partial",m,()->false).entry());assertEquals(List.of("partial","full-other"),m.opened);assertEquals(List.of("partial"),m.closed);assertEquals(List.of("full-other","partial"),entries);}
    @Test public void corruptMapFallsBack(){var m=new Maps();assertNull(HistoryMapSelector.select(List.of("corrupt"),"corrupt",m,()->false));}
    @Test public void readExceptionClosesMapAndTriesNext(){var m=new Maps();assertEquals("full-other",HistoryMapSelector.select(List.of("read-error","full-other"),"read-error",m,()->false).entry());assertEquals(List.of("read-error"),m.closed);}
    @Test public void cancellationNeverTransfersHandle(){var m=new Maps();assertNull(HistoryMapSelector.select(List.of("full"),"full",m,()->!m.opened.isEmpty()));assertEquals(List.of("full"),m.closed);}
}
