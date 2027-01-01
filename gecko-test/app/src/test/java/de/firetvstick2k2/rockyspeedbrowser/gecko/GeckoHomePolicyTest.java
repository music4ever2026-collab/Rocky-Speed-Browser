package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import static org.junit.Assert.*;

public class GeckoHomePolicyTest {
    @Test public void normalHomepageCanBeHostOrExplicitHttps(){
        assertEquals("https://example.org",GeckoHomePolicy.parse("example.org"));
        assertEquals("https://example.org/weather",GeckoHomePolicy.parse("https://example.org/weather"));
        assertEquals("about:blank",GeckoHomePolicy.parse(""));
    }
    @Test public void rejectsUnsafeSensitiveAndSearch(){
        for(String s:new String[]{"http://example.org","https://example.org/login","https://example.org/?token=a","https://example.org/#fragment","about:license","javascript:alert(1)","search words","https://user:pw@example.org"})assertNull(s,GeckoHomePolicy.parse(s));
    }
    @Test public void privateAndInvalidStoredAlwaysLocal(){
        assertEquals("about:blank",GeckoHomePolicy.forTab("https://example.org",true));
        assertEquals("about:blank",GeckoHomePolicy.forTab("http://example.org",false));
        assertEquals("https://example.org",GeckoHomePolicy.forTab("https://example.org",false));
    }
}
