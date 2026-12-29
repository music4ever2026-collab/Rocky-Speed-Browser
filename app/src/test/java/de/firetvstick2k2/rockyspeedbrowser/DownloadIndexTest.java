package de.firetvstick2k2.rockyspeedbrowser;
import org.junit.Test;
import static org.junit.Assert.*;
public class DownloadIndexTest {
 @Test public void idsAreBoundedPositiveUnique(){assertEquals(java.util.Arrays.asList(2L,3L),DownloadIndex.read("2,0,-1,bad,2,3"));}
 @Test public void newestFirstAndRemoval(){assertEquals("3,2,1",DownloadIndex.add("2,3,1",3));assertEquals("2,1",DownloadIndex.remove("3,2,1",3));}
 @Test public void bounded(){String s="";for(int i=1;i<=220;i++)s=DownloadIndex.add(s,i);assertEquals(200,DownloadIndex.read(s).size());assertEquals(Long.valueOf(220),DownloadIndex.read(s).get(0));}
 @Test public void categories(){assertEquals(1,DownloadIndex.category("video/mp4","thing"));assertEquals(2,DownloadIndex.category(null,"clip.WAV"));assertEquals(3,DownloadIndex.category("image/png","thing"));assertEquals(4,DownloadIndex.category(null,"update.apk"));}
 @Test public void filters(){assertTrue(DownloadIndex.matches("Galaxy.BIN",null,4,"galaxy"));assertFalse(DownloadIndex.matches("Galaxy.BIN",null,2,"galaxy"));assertTrue(DownloadIndex.matches("Clip.MP4",null,0,"clip"));}
 @Test public void progressClampedAndUnknown(){assertEquals(-1,DownloadIndex.percent(1,0));assertEquals(-1,DownloadIndex.percent(-1,10));assertEquals(50,DownloadIndex.percent(5,10));assertEquals(100,DownloadIndex.percent(20,10));}
}
