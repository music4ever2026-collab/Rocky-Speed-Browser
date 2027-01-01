package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import static org.junit.Assert.*;

public class NavigationPolicyTest {
    @Test public void externalHttpsKeepsWholeUrl(){
        String uri="https://github.com/owner/repo?x=a%2Fb&y=c#readme";
        assertEquals(uri,NavigationPolicy.externalLink("android.intent.action.VIEW",uri));
        assertEquals("https://example.org:8443/path",NavigationPolicy.externalLink("android.intent.action.VIEW","https://example.org:8443/path"));
    }
    @Test public void externalHttpUpgradesOnlyWithoutExplicitPort(){
        assertEquals("https://example.org/a?x=1#b",NavigationPolicy.externalLink("android.intent.action.VIEW","http://example.org/a?x=1#b"));
        assertNull(NavigationPolicy.externalLink("android.intent.action.VIEW","http://example.org:8080/a"));
    }
    @Test public void externalRejectsWrongActionAndUnsafeUri(){
        String action="android.intent.action.VIEW";
        assertNull(NavigationPolicy.externalLink("android.intent.action.SEND","https://example.org"));
        assertNull(NavigationPolicy.externalLink(null,"https://example.org"));
        assertNull(NavigationPolicy.externalLink(action,null));
        for(String uri:new String[]{"about:blank","about:license","javascript:alert(1)","intent://host","content://a","file:///tmp/x","example.org","https://a@b.example/x","http://a@b.example/x","https://example.org:65536","https://example.org/ bad","http://example.org\\@evil.example"})
            assertNull(uri,NavigationPolicy.externalLink(action,uri));
    }
    @Test public void acceptsOrdinaryDomains(){ assertEquals("https://en.uptodown.com",NavigationPolicy.typed("en.uptodown.com")); }
    @Test public void keepsRealOauthNavigationUnmodified(){ String u="https://accounts.google.com/o/oauth2/v2/auth?redirect_uri=https%3A%2F%2Fexample.org%2Fcallback&state=opaque";assertEquals(u,NavigationPolicy.typed(u)); }
    @Test public void noHttpDowngrade(){ assertNull(NavigationPolicy.typed("http://accounts.google.com"));assertFalse(NavigationPolicy.allowed("http://example.org")); }
    @Test public void noExternals(){ for(String u:new String[]{"intent://host","file:///data/local/tmp/x","javascript:alert(1)","content://a","data:text/html,x","about:config"})assertFalse(NavigationPolicy.allowed(u)); }
    @Test public void noUserInfo(){ assertFalse(NavigationPolicy.allowed("https://accounts.google.com@evil.example/")); }
    @Test public void noInvalidPortOrEscapes(){ assertFalse(NavigationPolicy.allowed("https://example.org:65536"));assertFalse(NavigationPolicy.allowed("https://example.org\\@evil.example"));assertFalse(NavigationPolicy.allowed("https://example.org\n/")); }
    @Test public void originOmitsSecretsAndPath(){ assertEquals("https://example.org:8443",NavigationPolicy.origin("https://EXAMPLE.org:8443/callback?code=secret#token")); }
    @Test public void explicitLocalPages(){ assertTrue(NavigationPolicy.allowed("about:blank"));assertTrue(NavigationPolicy.allowed("about:license"));assertTrue(NavigationPolicy.allowed("about:buildconfig"));assertFalse(NavigationPolicy.allowed("about:debugging")); }
    @Test public void visibleAddressHidesPrivateParametersAndPaths(){assertEquals("https://passwords.google.com",NavigationPolicy.visibleAddress("https://passwords.google.com/password/example?token=placeholder"));assertEquals("",NavigationPolicy.visibleAddress("about:blank"));assertEquals("about:license",NavigationPolicy.visibleAddress("about:license"));assertEquals("",NavigationPolicy.visibleAddress("http://example.org"));}
    @Test public void addressBarSupportsOrdinarySearch(){
        assertEquals("https://www.google.com/search?q=Rocky+Gecko",NavigationPolicy.addressInput("Rocky Gecko",SearchEngine.GOOGLE));
        assertEquals("https://duckduckgo.com/?q=Rocky",NavigationPolicy.addressInput("Rocky",SearchEngine.DUCKDUCKGO));
    }
    @Test public void addressBarPreservesExplicitHttpsAndBareHosts(){
        String uri="https://accounts.google.com/o/oauth2/v2/auth?state=placeholder";
        assertEquals(uri,NavigationPolicy.addressInput(uri,SearchEngine.BING));
        assertEquals("https://github.com/owner/repo",NavigationPolicy.addressInput("github.com/owner/repo",SearchEngine.GOOGLE));
        assertEquals("https://192.168.4.1",NavigationPolicy.addressInput("192.168.4.1",SearchEngine.GOOGLE));
    }
    @Test public void addressBarNeverSearchesUnsupportedOrMalformedUrls(){
        for(String u:new String[]{"http://example.org:8080","https://bad domain","file:///tmp/x","intent://x","https://a@b.example/","www.bad domain","/private/path","bad@account","site?token=placeholder"})
            assertNull(NavigationPolicy.addressInput(u,SearchEngine.GOOGLE));
    }
    @Test public void addressBarRejectsEmptyAndControlInput(){
        assertNull(NavigationPolicy.addressInput("  ",SearchEngine.GOOGLE));
        assertNull(NavigationPolicy.addressInput("abc\nxyz",SearchEngine.GOOGLE));
    }
    @Test public void oldHttpLinksHaveAnExactHttpsAlternativeOnly(){
        assertEquals("https://example.org/doc.pdf?x=a%2Fb#p",NavigationPolicy.httpsAlternative("http://example.org/doc.pdf?x=a%2Fb#p"));
        assertEquals("https://example.org/",NavigationPolicy.addressInput("http://example.org/",SearchEngine.GOOGLE));
        assertFalse(NavigationPolicy.allowed("http://example.org/doc.pdf"));
        assertNull(NavigationPolicy.httpsAlternative("https://example.org/redirect?q=http%3A%2F%2Fother.example"));
    }
    @Test public void noPortCredentialsMalformedOrUnsafeSchemes(){
        for(String u:new String[]{"http://example.org:80/a","http://example.org:/a","http://example.org:443/a","http://user@example.org","http://example.org/a b","http://example.org\\\\@evil.example","https://example.org","intent://example.org","http:///path","javascript:alert(1)"})
            assertNull(u,NavigationPolicy.httpsAlternative(u));
    }
    @Test public void httpsOfferRequiresActualVisibleOwnerAndGestureOrRedirect(){
        String target="https://example.org/file";
        assertTrue(NavigationPolicy.canOfferHttps(target,null,true,true,false));
        assertFalse(NavigationPolicy.canOfferHttps(target,null,false,true,false));
        assertFalse(NavigationPolicy.canOfferHttps(target,null,true,false,false));
        assertFalse(NavigationPolicy.canOfferHttps(target,null,true,true,true));
        assertFalse(NavigationPolicy.canOfferHttps("http://example.org/file",null,true,true,false));
    }
    @Test public void alreadyAttemptedAlternativeCannotLoop(){
        String target="https://example.org/file";
        assertFalse(NavigationPolicy.canOfferHttps(target,target,true,true,false));
        assertTrue(NavigationPolicy.canOfferHttps(target,"https://other.example/",true,true,false));
    }
}
