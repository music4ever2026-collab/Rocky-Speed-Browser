package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import static org.junit.Assert.*;

public class PageToolsPolicyTest {
    @Test public void searchTermIsLocalText(){assertEquals("Grüße aus Münster",PageToolsPolicy.findQuery(" Grüße aus Münster "));}
    @Test public void rejectEmptyAndControlFind(){for(String s:new String[]{null,"","  ","abc\nxyz","abc"+(char)0+"xyz","x".repeat(257)})assertNull(PageToolsPolicy.findQuery(s));}
    @Test public void formatOnlyRealFinderCounts(){assertEquals("0 Treffer",PageToolsPolicy.findLabel(false,0,0));assertEquals("2 / 4",PageToolsPolicy.findLabel(true,2,4));assertEquals("Treffer 2",PageToolsPolicy.findLabel(true,2,-1));assertEquals("Treffer",PageToolsPolicy.findLabel(true,0,-1));}
    @Test public void shareRequiresVerifiedPublicAddress(){assertEquals("https://example.org/article",PageToolsPolicy.shareable("https://example.org/article",true));assertNull(PageToolsPolicy.shareable("https://example.org/article",false));}
    @Test public void noSharingSensitiveSessionLinks(){for(String s:new String[]{"https://accounts.google.com/","https://passwords.google.com/password/example","https://example.org/a?token=placeholder","https://example.org/a#session","http://example.org"})assertNull(PageToolsPolicy.shareable(s,true));}
}
