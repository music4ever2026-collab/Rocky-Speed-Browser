package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import static org.junit.Assert.*;

public class NavigationPolicyTest {
    @Test public void acceptsOrdinaryDomains(){ assertEquals("https://en.uptodown.com",NavigationPolicy.typed("en.uptodown.com")); }
    @Test public void keepsRealOauthNavigationUnmodified(){ String u="https://accounts.google.com/o/oauth2/v2/auth?redirect_uri=https%3A%2F%2Fexample.org%2Fcallback&state=opaque";assertEquals(u,NavigationPolicy.typed(u)); }
    @Test public void noHttpDowngrade(){ assertNull(NavigationPolicy.typed("http://accounts.google.com"));assertFalse(NavigationPolicy.allowed("http://example.org")); }
    @Test public void noExternals(){ for(String u:new String[]{"intent://host","file:///data/local/tmp/x","javascript:alert(1)","content://a","data:text/html,x","about:config"})assertFalse(NavigationPolicy.allowed(u)); }
    @Test public void noUserInfo(){ assertFalse(NavigationPolicy.allowed("https://accounts.google.com@evil.example/")); }
    @Test public void noInvalidPortOrEscapes(){ assertFalse(NavigationPolicy.allowed("https://example.org:65536"));assertFalse(NavigationPolicy.allowed("https://example.org\\@evil.example"));assertFalse(NavigationPolicy.allowed("https://example.org\n/")); }
    @Test public void originOmitsSecretsAndPath(){ assertEquals("https://example.org:8443",NavigationPolicy.origin("https://EXAMPLE.org:8443/callback?code=secret#token")); }
    @Test public void explicitLocalPages(){ assertTrue(NavigationPolicy.allowed("about:blank"));assertTrue(NavigationPolicy.allowed("about:license"));assertTrue(NavigationPolicy.allowed("about:buildconfig"));assertFalse(NavigationPolicy.allowed("about:debugging")); }
    @Test public void visibleAddressHidesPrivateParametersAndPaths(){assertEquals("https://passwords.google.com",NavigationPolicy.visibleAddress("https://passwords.google.com/password/example?token=placeholder"));assertEquals("",NavigationPolicy.visibleAddress("about:blank"));assertEquals("about:license",NavigationPolicy.visibleAddress("about:license"));assertEquals("",NavigationPolicy.visibleAddress("http://example.org"));}
}
