package de.firetvstick2k2.rockyspeedbrowser;

import org.junit.Test;
import static org.junit.Assert.*;

public class BrowserPolicyTest {
    @Test public void explicitHttpAndHttps() {
        assertEquals("https://example.org/a?x=1",BrowserPolicy.address("https://example.org/a?x=1"));
        assertEquals("http://example.org:8080/a",BrowserPolicy.address("http://example.org:8080/a"));
        assertTrue(BrowserPolicy.isHttp("HTTP://example.org/a"));
        assertFalse(BrowserPolicy.isHttp("https://example.org"));
    }
    @Test public void defaultsToHttps() {
        assertEquals("https://example.org/a",BrowserPolicy.address("example.org/a"));
        assertEquals("https://localhost:8080",BrowserPolicy.address("localhost:8080"));
        assertEquals("https://127.0.0.1:8080",BrowserPolicy.address("127.0.0.1:8080"));
    }
    @Test public void localDeviceLiteralsUseHttpOnlyWithoutScheme() {
        for (String address : new String[]{"192.168.4.1", "192.168.4.1:8080/a?x=1#b",
                "10.0.0.2", "172.16.0.2", "172.31.255.254", "192.168.255.254"}) {
            assertEquals("http://"+address,BrowserPolicy.address(address));
            assertEquals("https://"+address,BrowserPolicy.address("https://"+address));
            assertEquals("http://"+address,BrowserPolicy.address("http://"+address));
            assertEquals("https://"+address,BrowserPolicy.address(address,SearchEngine.GOOGLE,false));
        }
    }
    @Test public void localHeuristicDoesNotMatchDomainsOrPublicIps() {
        for (String address : new String[]{"172.15.0.1","172.32.0.1","192.169.4.1","8.8.8.8",
                "192.168.4.1.example.org","10.0.0.1.example.org","192.168.example.org",
                "127.0.0.1:8080","localhost:8080","[::1]:8080","example.local"}) {
            assertEquals("https://"+address,BrowserPolicy.address(address));
        }
        for(String bad:new String[]{"192.168.4.1:0","192.168.4.1:65536","192.168.4.256",
                "192.168.004.1","192.168.4.1@evil.example","192.168.4.1\\\\evil.example"}) {
            assertFalse(bad,BrowserPolicy.isHttp(BrowserPolicy.address(bad)));
        }
        assertNull(BrowserPolicy.address("https://user:pass@192.168.4.1"));
    }
    @Test public void searchOnlyOnExplicitSubmit() {
        assertEquals("https://www.google.com/search?q=Rocky+Speed+Browser",BrowserPolicy.address("Rocky Speed Browser"));
        assertTrue(BrowserPolicy.address("Münster Wetter").contains("M%C3%BCnster+Wetter"));
    }
    @Test public void selectedSearchProviderEncodesTerms(){
        assertEquals("https://www.bing.com/search?q=M%C3%BCnster+%26+Funk",BrowserPolicy.address("Münster & Funk",SearchEngine.BING));
        assertEquals("https://duckduckgo.com/?q=Rocky+Speed",BrowserPolicy.address("Rocky Speed",SearchEngine.DUCKDUCKGO));
    }
    @Test public void providerDoesNotChangeNavigationRules(){
        for(SearchEngine engine:SearchEngine.values()){
            assertEquals("https://example.org/a",BrowserPolicy.address("example.org/a",engine));
            assertNull(BrowserPolicy.address("javascript:alert(1)",engine));
            assertNull(BrowserPolicy.address("https://user:pass@example.org",engine));
        }
    }
    @Test public void rejectsForeignSchemesAndUserInfo() {
        for(String bad:new String[]{"javascript:alert(1)","file:///etc/passwd","content://a/b","intent://anything","data:text/html,test","https://user:pass@example.org","https://","https://example.org:99999","https://example.org:0","//example.org"}) {
            assertNull(bad,BrowserPolicy.address(bad));assertNull(bad,BrowserPolicy.webUri(bad));
        }
    }
    @Test public void rejectsAmbiguousAndOversizedInput() {
        assertNull(BrowserPolicy.address("https://example.org\\@another.org"));
        assertNull(BrowserPolicy.address("https://example.org\nfoo"));
        assertNull(BrowserPolicy.address(""));
        assertNull(BrowserPolicy.address("https://example.org/"+"x".repeat(9000)));
    }
    @Test public void sourceContentIsTextOnly() {
        for(String s:new String[]{"text/html; charset=utf-8","application/xhtml+xml","application/json","text/css","application/xml"})assertTrue(s,BrowserPolicy.isTextContent(s));
        for(String s:new String[]{null,"audio/mpeg","video/mp4","application/octet-stream","image/png"})assertFalse(BrowserPolicy.isTextContent(s));
    }
    @Test public void pageBoundaryKeepsUnicode() {
        int n=BrowserPolicy.PAGE_CHARS;
        for(int p:new int[]{n-2,n-1,n,n+1,n*2-1}){
            String sample="a".repeat(p)+"😀"+"尾";
            StringBuilder assembled=new StringBuilder();
            for(int i=0;i<BrowserPolicy.pageCount(sample);i++){
                String part=BrowserPolicy.page(sample,i);
                assertFalse(part.isEmpty());assertFalse(Character.isLowSurrogate(part.charAt(0)));assertFalse(Character.isHighSurrogate(part.charAt(part.length()-1)));assembled.append(part);
            }
            assertEquals(sample,assembled.toString());
        }
    }
    @Test public void lastSurrogatePairDoesNotCreateEmptyPage() {
        String sample="a".repeat(BrowserPolicy.PAGE_CHARS-1)+"😀";
        assertEquals(1,BrowserPolicy.pageCount(sample));assertEquals(sample,BrowserPolicy.page(sample,0));
    }
    @Test public void fileNameIsNotPath() {
        for(String s:new String[]{"../movie.mp4","/tmp/x","\\private\\file.txt","...","x\ny"}) {
            String name=BrowserPolicy.safeFilename(s);assertFalse(name.startsWith("."));assertFalse(name.contains("/"));assertFalse(name.contains("\\"));assertFalse(name.contains("\n"));assertFalse(name.isEmpty());
        }
        assertTrue(BrowserPolicy.safeFilename("x".repeat(120)).length()<=100);
    }
    @Test public void engineAllowsLongAdRedirectWithoutWideningStoredUrls() {
        String link="https://www.googleadservices.com/pagead/aclk?tracking="+"x".repeat(12000);
        assertEquals("www.googleadservices.com",BrowserPolicy.engineNavigationOrigin(link).getHost());
        assertNull(BrowserPolicy.webUri(link));assertNull(BrowserPolicy.address(link));
    }
    @Test public void engineHandlesWebPathAndQueryCharactersThatJavaUriRejects() {
        for(String url:new String[]{"https://example.org/a{b}?x=1|2","https://example.org/a?tracking=%oops",
                "https://example.org/a b","https://example.org/a?x=[a]&b=1"}) {
            assertEquals(url,"example.org",BrowserPolicy.engineNavigationOrigin(url).getHost());
        }
    }
    @Test public void engineRejectsForeignSchemesAndUnsafeAuthority() {
        for(String bad:new String[]{"intent://example.org/#Intent;scheme=https;end","javascript:alert(1)",
                "https://","https:///example.org","https://user@example.org/path","https://example.org%40evil.org/",
                "https://example.org:0","https://example.org:65536","https://example.org\\@evil.org",
                "https://example .org/","https://example.org/a\nnext","file:///test","content://a/b",
                "https://example.org/"+"x".repeat(BrowserPolicy.MAX_ENGINE_URL)}) {
            assertNull(bad.length()>200?"oversized":bad,BrowserPolicy.engineNavigationOrigin(bad));
        }
    }
    @Test public void engineHttpWarningRemainsForLongOrNonstandardPath() {
        assertTrue(BrowserPolicy.engineNavigationIsHttp("http://192.168.4.1/a?x={1}"));
        assertTrue(BrowserPolicy.engineNavigationIsHttp("HTTP://example.org/"+"y".repeat(10000)));
        assertFalse(BrowserPolicy.engineNavigationIsHttp("https://example.org/a?x={1}"));
        assertFalse(BrowserPolicy.engineNavigationIsHttp("http://user@example.org"));
    }
}
