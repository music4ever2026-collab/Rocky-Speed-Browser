package de.firetvstick2k2.rockyspeedbrowser;

import org.junit.Test;
import static org.junit.Assert.*;

public class WebLinkFallbackTest {
    @Test public void chromeStyleFallbackIsOpenedAsWebOnly() {
        assertEquals("https://www.hbomax.com/", WebLinkFallback.httpsAlternative(
            "intent://app/#Intent;scheme=hbo;package=com.example.app;S.browser_fallback_url=https%3A%2F%2Fwww.hbomax.com%2F;end"));
    }
    @Test public void embeddedHttpsWithoutFallback() {
        assertEquals("https://example.org/a?x=1", WebLinkFallback.httpsAlternative(
            "intent://example.org/a?x=1#Intent;scheme=https;package=com.android.chrome;end"));
    }
    @Test public void fallbackWinsAndIsDecodedOnlyOnce() {
        assertEquals("https://example.org/q?a=x+y&b=%26", WebLinkFallback.httpsAlternative(
            "intent://other.example/#Intent;scheme=https;S.browser_fallback_url=https%3A%2F%2Fexample.org%2Fq%3Fa%3Dx+y%26b%3D%2526;end"));
    }
    @Test public void rejectsUnsafeFallbackEvenWithHttpsScheme() {
        for (String bad : new String[]{"http%3A%2F%2Fexample.org","javascript%3Aalert%281%29","file%3A%2F%2F%2Fetc%2Fpasswd",
                "content%3A%2F%2Fa","https%3A%2F%2Fuser%40example.org","https%3A%2F%2Fexample.org%3A0",
                "https%3A%2F%2Fexample.org%0A","https%3A%2F%2Fexample.org%5C%40evil.org","%ZZ",""}) {
            assertNull(bad, WebLinkFallback.httpsAlternative(
                "intent://example.org/#Intent;scheme=https;S.browser_fallback_url="+bad+";end"));
        }
    }
    @Test public void rejectsUnrecognizedProtocolsAndMissingHttps() {
        for (String bad : new String[]{null,"https://example.org","googlechrome://navigate?url=https://example.org",
                "intent://example.org/#Intent;scheme=http;end","intent://example.org/#Intent;scheme=custom;end",
                "intent://example.org/#Intent;package=com.example;end","intent://example.org/#Intent;scheme=https",
                "intent://example.org/#Intent;scheme=https;scheme=http;end"}) {
            assertNull(bad,WebLinkFallback.httpsAlternative(bad));
        }
    }
    @Test public void rejectsDuplicateFallbackAndAmbiguousAuthority() {
        assertNull(WebLinkFallback.httpsAlternative("intent://x/#Intent;S.browser_fallback_url=https%3A%2F%2Fa.org;S.browser_fallback_url=https%3A%2F%2Fb.org;end"));
        assertNull(WebLinkFallback.httpsAlternative("intent://user@example.org/#Intent;scheme=https;end"));
        assertNull(WebLinkFallback.httpsAlternative("intent://evil.org\\@example.org/#Intent;scheme=https;end"));
        assertNull(WebLinkFallback.httpsAlternative("intent://example.org/"+"x".repeat(9000)+"#Intent;scheme=https;end"));
    }
}
