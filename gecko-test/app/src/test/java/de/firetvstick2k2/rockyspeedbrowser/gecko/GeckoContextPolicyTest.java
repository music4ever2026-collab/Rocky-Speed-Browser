package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import static org.junit.Assert.*;

public class GeckoContextPolicyTest {
    @Test public void actualLinkPreservedIncludingQuery(){
        String uri="https://example.org/a?x=1#test";
        assertEquals(uri,GeckoContextPolicy.openable(uri));
        assertNull(GeckoContextPolicy.copyable(uri,false));
    }
    @Test public void refusedSchemesAndCredentials(){
        for(String s:new String[]{null,"javascript:alert(1)","data:image/png;base64,abc","blob:https://example.org/x","file:///data","http://example.org","https://user@example.org","https://example.org/a\u202e"})assertNull(GeckoContextPolicy.openable(s));
    }
    @Test public void onlyCurrentConfirmedSameOriginDocument(){
        assertTrue(GeckoContextPolicy.sourceAllowed("https://example.org/page","https://example.org","https://example.org/base",true));
        assertFalse(GeckoContextPolicy.sourceAllowed("https://example.org/page","https://example.org","https://foreign.org",true));
        assertFalse(GeckoContextPolicy.sourceAllowed("https://example.org/page","https://example.org","https://example.org",false));
        assertFalse(GeckoContextPolicy.sourceAllowed("https://example.org/page","https://foreign.org","https://example.org",true));
    }
    @Test public void copyAndBookmarksNeverPrivateOrSensitive(){
        assertEquals("https://example.org/file",GeckoContextPolicy.copyable("https://example.org/file",false));
        assertNull(GeckoContextPolicy.copyable("https://example.org/file",true));
        assertNull(GeckoContextPolicy.copyable("https://accounts.google.com/",false));
    }
    @Test public void imageTypeOnly(){
        assertEquals("https://example.org/photo.png",GeckoContextPolicy.image("https://example.org/photo.png",true));
        assertNull(GeckoContextPolicy.image("https://example.org/clip.mp4",false));
        assertNull(GeckoContextPolicy.image("data:image/png;base64,abc",true));
    }
}
