package de.firetvstick2k2.rockyspeedbrowser;

import org.junit.Test;
import static org.junit.Assert.*;

public class DownloadOpenPolicyTest {
    @Test public void apkMimeRecognized(){assertTrue(DownloadOpenPolicy.isApk("Rocky.apk",DownloadOpenPolicy.APK_MIME));}
    @Test public void genericApkRecognized(){assertTrue(DownloadOpenPolicy.isApk("Rocky.APK","application/octet-stream"));assertTrue(DownloadOpenPolicy.isApk("Rocky.apk",null));}
    @Test public void nonApkUnchanged(){assertFalse(DownloadOpenPolicy.isApk("file.pdf","application/pdf"));assertFalse(DownloadOpenPolicy.isApk("file.apk.zip","application/octet-stream"));}
    @Test public void conflictingKnownMimeNotPromoted(){assertFalse(DownloadOpenPolicy.isApk("file.apk","text/html"));}
    @Test public void normalizedMime(){assertTrue(DownloadOpenPolicy.isApk("file","APPLICATION/VND.ANDROID.PACKAGE-ARCHIVE; charset=utf-8"));}
}
