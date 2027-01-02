package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import static org.junit.Assert.*;

public class GeckoDownloadPolicyTest {
    @Test public void acceptsOnlyCompleteVerifiedHttps(){assertTrue(GeckoDownloadPolicy.accepts("https://example.org/a.apk",true,200));assertFalse(GeckoDownloadPolicy.accepts("https://example.org/a.apk",false,200));assertFalse(GeckoDownloadPolicy.accepts("http://example.org/a.apk",true,200));assertFalse(GeckoDownloadPolicy.accepts("https://example.org/a.apk",true,206));}
    @Test public void filenameFromDisposition(){assertEquals("Rocky-Gecko.apk",GeckoDownloadPolicy.fileName("https://example.org/random","attachment; filename=\"Rocky-Gecko.apk\"","application/octet-stream"));}
    @Test public void utf8AndLiteralPlus(){assertEquals("Grüße+1.zip",GeckoDownloadPolicy.fileName("https://example.org/random","attachment; filename*=UTF-8''Gr%C3%BC%C3%9Fe+1.zip","application/zip"));}
    @Test public void headerTraversalNotTrusted(){assertEquals("safe.apk",GeckoDownloadPolicy.fileName("https://example.org/safe.apk?token=placeholder","attachment; filename=\"../../bad.apk\"","application/octet-stream"));assertNull(GeckoDownloadPolicy.safeName(".."));assertNull(GeckoDownloadPolicy.safeName("a\\b.apk"));assertNull(GeckoDownloadPolicy.safeName("a\nb.apk"));}
    @Test public void namesUseExpectedExtension(){assertEquals("Download.apk",GeckoDownloadPolicy.fileName("https://example.org/",null,"application/vnd.android.package-archive"));assertEquals("download.zip",GeckoDownloadPolicy.fileName("https://example.org/download",null,"application/zip"));}
    @Test public void caseInsensitiveLengthAndEncoding(){Map<String,String> h=new HashMap<>();h.put("content-length","1234");assertEquals(1234,GeckoDownloadPolicy.contentLength(h));h.put("Content-Encoding","gzip");assertEquals(-1,GeckoDownloadPolicy.contentLength(h));assertEquals(-1,GeckoDownloadPolicy.contentLength(Collections.emptyMap()));}
    @Test public void noTruncatedOrOversizeSuccess(){assertTrue(GeckoDownloadPolicy.complete(1024,1024));assertFalse(GeckoDownloadPolicy.complete(10,1024));assertTrue(GeckoDownloadPolicy.complete(1024,-1));assertFalse(GeckoDownloadPolicy.complete(GeckoDownloadPolicy.HARD_LIMIT+1,-1));}
    @Test public void apkOpenUsesExplicitPackageType(){
        assertTrue(GeckoDownloadPolicy.isApk("Rocky.APK","application/octet-stream"));
        assertTrue(GeckoDownloadPolicy.isApk("app.bin","application/vnd.android.package-archive; x=y"));
        assertFalse(GeckoDownloadPolicy.isApk("image.png","image/png"));
        assertFalse(GeckoDownloadPolicy.isApk("notes.apk.txt","text/plain"));
        assertFalse(GeckoDownloadPolicy.isApk(null,null));
    }
    @Test public void onlyOwnedPublishedNonemptyCompleteApk(){
        assertTrue(GeckoDownloadPolicy.apkReady(2000,2000,false,true));
        assertFalse(GeckoDownloadPolicy.apkReady(0,0,false,true));
        assertFalse(GeckoDownloadPolicy.apkReady(1000,2000,false,true));
        assertFalse(GeckoDownloadPolicy.apkReady(2000,2000,true,true));
        assertFalse(GeckoDownloadPolicy.apkReady(2000,2000,false,false));
        assertFalse(GeckoDownloadPolicy.apkReady(GeckoDownloadPolicy.HARD_LIMIT+1,GeckoDownloadPolicy.HARD_LIMIT+1,false,true));
    }
    @Test public void safeMimeAndProgress(){assertEquals("application/vnd.android.package-archive",GeckoDownloadPolicy.mime("application/octet-stream","Rocky.apk"));assertEquals("application/octet-stream",GeckoDownloadPolicy.mime("bad type","file.bin"));assertTrue(GeckoDownloadPolicy.progress(50,100).startsWith("50 %"));assertTrue(GeckoDownloadPolicy.progress(50,-1).contains("unbekannt"));}
    @Test public void onlyTerminalCleanedEntriesCanBeRemoved(){
        assertTrue(GeckoDownloadPolicy.removable("COMPLETE",false));
        assertTrue(GeckoDownloadPolicy.removable("FAILED",false));
        assertTrue(GeckoDownloadPolicy.removable("CANCELLED",false));
        assertFalse(GeckoDownloadPolicy.removable("FAILED",true));
        assertFalse(GeckoDownloadPolicy.removable("COMPLETE",true));
        assertFalse(GeckoDownloadPolicy.removable("RUNNING",false));
        assertFalse(GeckoDownloadPolicy.removable("SAVING",false));
        assertFalse(GeckoDownloadPolicy.removable(null,false));
    }
    @Test public void geckoTimeoutIsRecognizedWithoutLeakingMessages(){
        String phase="Netzwerk unterbrochen";
        assertEquals("Zeitüberschreitung oder Unterbrechung",GeckoDownloadPolicy.failureReason(new java.io.IOException("Timed out"),phase));
        assertEquals("Zeitüberschreitung oder Unterbrechung",GeckoDownloadPolicy.failureReason(new java.io.InterruptedIOException(),phase));
        assertEquals(phase,GeckoDownloadPolicy.failureReason(new java.io.IOException("https://example.org/private?token=hidden"),phase));
    }

}
