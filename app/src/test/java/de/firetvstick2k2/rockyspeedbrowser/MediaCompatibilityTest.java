package de.firetvstick2k2.rockyspeedbrowser;

import org.junit.Test;
import static org.junit.Assert.*;

public class MediaCompatibilityTest {
    @Test public void defaultsOffForEveryTabAndDoesNotShareApproval() {
        MediaCompatibility a=new MediaCompatibility(), b=new MediaCompatibility();
        assertFalse(a.isEnabled());assertFalse(b.isEnabled());
        assertTrue(a.enable("https://media.example.org/stream"));
        assertTrue(a.allows("https://media.example.org/video"));assertFalse(b.isEnabled());
        assertFalse(b.allows("https://media.example.org/stream"));
    }
    @Test public void sameHttpsOriginIncludesDefaultPortAndPaths() {
        MediaCompatibility m=new MediaCompatibility();
        assertTrue(m.enable("HTTPS://MEDIA.Example.ORG:443/player?a=1"));
        for(String url:new String[]{"https://media.example.org","https://media.example.org:443/a#b","https://MEDIA.EXAMPLE.ORG/z"}) {
            assertTrue(url,m.allows(url));assertFalse(m.revokeIfOriginChanged(url));
        }
    }
    @Test public void differentSchemeHostOrPortRevokesWithoutReenabling() {
        for(String url:new String[]{"http://media.example.org","https://media.example.org:444/a","https://sub.media.example.org","https://media.example.org.evil.test","https://other.example.org","about:blank",null}) {
            MediaCompatibility m=new MediaCompatibility();
            m.enable("https://media.example.org");
            assertTrue(m.revokeIfOriginChanged(url));assertFalse(m.isEnabled());
            assertFalse(m.revokeIfOriginChanged("https://media.example.org"));
            assertFalse(m.allows("https://media.example.org"));
        }
    }
    @Test public void refusesInvalidOrNonHttpsApproval() {
        for(String url:new String[]{null,"","http://example.org","https://user:pass@example.org","https://example.org:0","https://example.org:99999","data:text/plain,x","https://example.org\\@evil.test","javascript:alert(1)"}) {
            MediaCompatibility m=new MediaCompatibility();m.enable("https://example.org");
            assertFalse(m.enable(url));assertFalse(m.isEnabled());
        }
    }
    @Test public void explicitDisableClearsApprovalAndStaysOff() {
        MediaCompatibility m=new MediaCompatibility();m.enable("https://example.org:9443/test");
        assertTrue(m.allows("https://example.org:9443/other"));
        assertTrue(m.disable());assertFalse(m.disable());assertFalse(m.allows("https://example.org:9443/other"));
    }
}
