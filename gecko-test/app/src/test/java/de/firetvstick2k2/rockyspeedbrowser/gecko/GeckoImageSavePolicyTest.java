package de.firetvstick2k2.rockyspeedbrowser.gecko;
import org.junit.Test;
import java.io.*;
import java.util.Arrays;
import static org.junit.Assert.*;

public class GeckoImageSavePolicyTest {
    private static final String URL="https://example.org/photo";
    @Test public void onlyPublicFilteredHttpsImageTargets(){
        assertEquals(URL,GeckoImageSavePolicy.target(URL,false));
        assertNull(GeckoImageSavePolicy.target(URL,true));
        assertNull(GeckoImageSavePolicy.target("data:image/png;base64,abc",false));
        assertNull(GeckoImageSavePolicy.target(URL+"?token=abc",false));
    }
    @Test public void publicCdnVariantsRetainExactQuery(){
        String jpg=URL+".jpg?v=1763876285&width=900&crop=center";
        assertEquals(jpg,GeckoImageSavePolicy.target(jpg,false));
        assertTrue(GeckoImageSavePolicy.accepts(jpg,jpg,true,200,false,300,"image/jpeg"));
        assertTrue(GeckoImageSavePolicy.directImage(jpg,false));
        assertFalse(GeckoImageSavePolicy.directImage(URL,false));
        assertNull(GeckoImageSavePolicy.target(jpg,true));
    }
    @Test public void imageVariantsRejectOpaqueOrAmbiguousParameters(){
        String jpg=URL+".jpg?";
        for(String q:new String[]{"token=abc","sig=123","v=1&width=100&width=200","width=%31","width=1&","v=1#x","v=1&redirect=2","v=abc","crop=../x","width=1;token=2",""}){
            assertNull(q,GeckoImageSavePolicy.target(jpg+q,false));
        }
        assertNull(GeckoImageSavePolicy.target(URL+"?width=900",false));
        assertNull(GeckoImageSavePolicy.target("https://example.org/account/photo.jpg?width=900",false));
        assertNull(GeckoImageSavePolicy.target("https://user@example.org/photo.jpg?width=900",false));
    }
    @Test public void partialImagePageStillRequiresFinishedRecognizedState(){
        assertTrue(GeckoImageSavePolicy.pageReady(false,""));
        assertTrue(GeckoImageSavePolicy.pageReady(false,"Seite nicht vollständig geladen"));
        assertFalse(GeckoImageSavePolicy.pageReady(true,""));
        assertFalse(GeckoImageSavePolicy.pageReady(false,"Navigation blockiert"));
        assertFalse(GeckoImageSavePolicy.pageReady(false,"TLS-Fehler"));
    }
    @Test public void strictResponseAndSize(){
        assertTrue(GeckoImageSavePolicy.accepts(URL,URL,true,200,false,300,"image/png"));
        assertTrue(GeckoImageSavePolicy.accepts(URL,URL,true,200,false,-1,"image/png"));
        assertFalse(GeckoImageSavePolicy.accepts(URL,URL,true,206,false,300,"image/png"));
        assertFalse(GeckoImageSavePolicy.accepts(URL,"https://other.example/photo",true,200,false,300,"image/png"));
        assertFalse(GeckoImageSavePolicy.accepts(URL,URL,true,200,true,300,"image/png"));
        assertFalse(GeckoImageSavePolicy.accepts(URL,URL,false,200,false,300,"image/png"));
        assertFalse(GeckoImageSavePolicy.accepts(URL,URL,true,200,false,GeckoImageSavePolicy.LIMIT+1,"image/png"));
    }
    @Test public void rasterOnly(){
        assertEquals("image/jpeg",GeckoImageSavePolicy.mime("IMAGE/JPG; test=a"));
        for(String v:new String[]{"image/svg+xml","text/html","audio/mpeg","application/octet-stream","video/mp4"})assertNull(GeckoImageSavePolicy.mime(v));
    }
    @Test public void safeRasterSuffix(){
        assertEquals("photo.jpg",GeckoImageSavePolicy.name(URL,"","image/jpeg"));
        assertEquals("example.png",GeckoImageSavePolicy.name(URL,"attachment; filename=example.apk","image/png"));
        assertTrue(GeckoImageSavePolicy.name(URL,"attachment; filename=../../attack.exe","image/png").endsWith(".png"));
    }
    @Test public void rejectsWrongMagicAndPreservesOriginalBytes() throws Exception{
        byte[] raw=new byte[128];raw[0]=(byte)255;raw[1]=(byte)216;raw[2]=(byte)255;raw[127]=7;
        assertTrue(GeckoImageSavePolicy.matches("image/jpeg",raw));
        assertFalse(GeckoImageSavePolicy.matches("image/png",raw));
        assertFalse(GeckoImageSavePolicy.matches("image/jpeg","<html".getBytes()));
        assertArrayEquals(raw,GeckoImageSavePolicy.probe(new ByteArrayInputStream(raw),"image/jpeg").readAllBytes());
    }
    @Test public void commonSignatures(){
        assertTrue(GeckoImageSavePolicy.matches("image/gif","GIF89a".getBytes()));
        assertTrue(GeckoImageSavePolicy.matches("image/webp","RIFF0000WEBP".getBytes()));
        assertTrue(GeckoImageSavePolicy.matches("image/avif","0000ftypavif0000".getBytes()));
        assertFalse(GeckoImageSavePolicy.matches("image/avif","0000ftypisomavif".getBytes()));
    }
    @Test(expected=IOException.class) public void rejectsNonImageDespiteMime() throws Exception{
        GeckoImageSavePolicy.probe(new ByteArrayInputStream("not image data".getBytes()),"image/jpeg");
    }
}
