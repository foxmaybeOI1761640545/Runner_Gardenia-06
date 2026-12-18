package de.dennisguse.opentracks.p0.export;

import android.util.Xml;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import java.io.*;
import java.util.List;
import java.util.zip.*;

/** Verify the staged bytes before publishing a FileProvider URI or opening a SAF sink. */
final class ExportChecks {
    private ExportChecks() {}
    private static void checkCancelled() throws InterruptedIOException {
        if(Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
    }
    static void gpx(File file, P0GpxExporter.Counts expected) throws IOException {
        int points=0, segments=0, samples=0, times=0;
        String activity=null;
        try (var in=new BufferedInputStream(new FileInputStream(file))) {
            var xml=Xml.newPullParser();
            xml.setInput(in,"UTF-8");
            for(int event=xml.next(); event!=XmlPullParser.END_DOCUMENT; event=xml.next()) {
                checkCancelled();
                if(event!=XmlPullParser.START_TAG) continue;
                if (P0GpxExporter.GPX.equals(xml.getNamespace())) {
                    switch(xml.getName()) {
                        case "trkpt" -> points++;
                        case "trkseg" -> segments++;
                        case "type" -> activity=xml.nextText();
                        case "time" -> {
                            if (xml.getDepth()==5) {
                                java.time.Instant.parse(xml.nextText());
                                times++;
                            }
                        }
                    }
                } else if(P0GpxExporter.RAW.equals(xml.getNamespace()) && "sample".equals(xml.getName())) samples++;
            }
        } catch(XmlPullParserException | java.time.DateTimeException failure) {
            throw new IOException("Invalid GPX",failure);
        }
        if (times!=points || !expected.equals(new P0GpxExporter.Counts(points,segments,samples,activity)))
            throw new IOException("GPX integrity check failed");
    }
    static void zip(File folder,String name,List<String> entries) throws IOException {
        try (var zip=new ZipFile(new File(folder,name))) {
            if(zip.size()!=entries.size()) throw new IOException("ZIP count mismatch");
            byte[] buffer=new byte[16384];
            for(String key:entries) {
                var entry=zip.getEntry(key);
                if(entry==null || entry.getSize()!=new File(folder,key).length()) throw new IOException("ZIP entry mismatch");
                var crc=new CRC32();
                try (var input=zip.getInputStream(entry)) {
                    int n;
                    while((n=input.read(buffer))!=-1) { checkCancelled(); crc.update(buffer,0,n); }
                }
                if(crc.getValue()!=entry.getCrc()) throw new IOException("ZIP CRC mismatch");
            }
        }
    }
}
