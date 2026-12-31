package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import static org.junit.Assert.*;

public class SearchEngineTest {
    @Test public void choicesUseOnlyFixedHttpsHosts(){
        assertEquals("https://www.google.com",NavigationPolicy.origin(SearchEngine.GOOGLE.searchUri("Rocky")));
        assertEquals("https://www.bing.com",NavigationPolicy.origin(SearchEngine.BING.searchUri("Rocky")));
        assertEquals("https://duckduckgo.com",NavigationPolicy.origin(SearchEngine.DUCKDUCKGO.searchUri("Rocky")));
    }
    @Test public void queryIsEncodedOnce(){assertEquals("https://www.google.com/search?q=Gr%C3%BC%C3%9Fe+%26+Wald%2B%23",SearchEngine.GOOGLE.searchUri(" Grüße & Wald+# "));}
    @Test public void emptyAndControlCharactersRejected(){for(String q:new String[]{null,"","  ","abc\nxyz","abc"+(char)0+"xyz"})assertNull(SearchEngine.GOOGLE.searchUri(q));}
    @Test public void longQueriesRejected(){assertNull(SearchEngine.GOOGLE.searchUri("x".repeat(4097)));}
    @Test public void invalidPreferenceDefaultsToGoogle(){assertEquals(SearchEngine.GOOGLE,SearchEngine.fromId("https://evil.example/"));assertEquals(SearchEngine.BING,SearchEngine.fromId("BING"));}
}
