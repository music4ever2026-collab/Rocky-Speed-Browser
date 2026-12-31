package de.firetvstick2k2.rockyspeedbrowser;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class WebContextActionsTest {
    private static final String LINK="https://example.org/download.zip";
    private static final String IMG="https://images.example.org/photo.jpg?size=large";
    private static List<WebContextActions.Action> actions(WebContextActions.Targets t){return t.actions();}
    @Test public void plainLinkRetainsOpenCopyAndAddsDownload(){
        List<WebContextActions.Action> a=actions(WebContextActions.link(LINK));
        assertEquals(3,a.size());
        assertEquals(WebContextActions.Kind.OPEN,a.get(0).kind);
        assertEquals(WebContextActions.Kind.COPY,a.get(1).kind);
        assertEquals(WebContextActions.Kind.DOWNLOAD,a.get(2).kind);
        for(WebContextActions.Action item:a)assertEquals(LINK,item.url);
    }
    @Test public void imageHasImageActionsOnly(){
        WebContextActions.Targets t=WebContextActions.image(IMG);
        assertEquals("Bild",t.title());
        List<WebContextActions.Action> a=actions(t);assertEquals(3,a.size());
        assertEquals("Bild herunterladen",a.get(2).label);assertEquals(WebContextActions.Kind.DOWNLOAD,a.get(2).kind);
        for(WebContextActions.Action item:a)assertEquals(IMG,item.url);
    }
    @Test public void linkedImageNeverDownloadsTheWrongTarget(){
        WebContextActions.Targets t=WebContextActions.linked(LINK,IMG);
        assertEquals("Bild und Link",t.title());
        List<WebContextActions.Action> a=actions(t);assertEquals(6,a.size());
        for(int i=0;i<3;i++)assertEquals(LINK,a.get(i).url);
        for(int i=3;i<6;i++)assertEquals(IMG,a.get(i).url);
        assertEquals("Link herunterladen",a.get(2).label);
        assertEquals("Bild herunterladen",a.get(5).label);
    }
    @Test public void unsafeLinkDoesNotPoisonValidImage(){
        List<WebContextActions.Action> a=actions(WebContextActions.linked("javascript:alert(1)",IMG));
        assertEquals(3,a.size());assertEquals(IMG,a.get(2).url);
    }
    @Test public void unsupportedImageDoesNotGetReplacedByLink(){
        List<WebContextActions.Action> a=actions(WebContextActions.linked(LINK,"data:image/png;base64,AAAA"));
        assertEquals(3,a.size());assertEquals("Link herunterladen",a.get(2).label);assertEquals(LINK,a.get(2).url);
    }
    @Test public void unsupportedSchemesCredentialsAndMalformedTargetsRejected(){
        String[] blocked={null,"","file:///sdcard/example.jpg","content://secret/1","blob:https://example.org/1","intent://test","data:image/png;base64,AAAA","javascript:alert(1)","https://user:pass@example.org/a","https://example.org/a b","/relative.png","https://example.org/a\\b"};
        for(String url:blocked){
            assertTrue(actions(WebContextActions.link(url)).isEmpty());
            assertTrue(actions(WebContextActions.image(url)).isEmpty());
        }
    }
    @Test public void httpLocalAndExplicitHttpsArePreservedWithoutRewrite(){
        String local="http://192.168.4.1/file.bin";
        assertEquals(local,actions(WebContextActions.link(local)).get(2).url);
        String secure="https://192.168.4.1/image.jpg";
        assertEquals(secure,actions(WebContextActions.image(secure)).get(2).url);
    }
    @Test public void boundedUrlsAndMissingHrefOrSrc(){
        String oversized="https://example.org/"+ "a".repeat(BrowserPolicy.MAX_URL);
        assertTrue(actions(WebContextActions.image(oversized)).isEmpty());
        assertTrue(actions(WebContextActions.linked(null,null)).isEmpty());
        assertEquals(IMG,actions(WebContextActions.linked(null,IMG)).get(2).url);
        assertEquals(LINK,actions(WebContextActions.linked(LINK,null)).get(2).url);
    }
}
