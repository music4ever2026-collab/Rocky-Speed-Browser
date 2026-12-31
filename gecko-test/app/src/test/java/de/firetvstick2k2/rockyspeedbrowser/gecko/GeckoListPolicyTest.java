package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.Assert.*;

public class GeckoListPolicyTest {
    @Test public void explicitBookmarkPreservesPublicPath(){assertEquals("https://github.com/user/repo",GeckoListPolicy.bookmarkUri("https://github.com/user/repo"));}
    @Test public void noBookmarksForQueryFragmentOrNonHttps(){for(String s:new String[]{"https://example.org/a?code=x","https://example.org/a#token","http://example.org","https://user@example.org"})assertNull(GeckoListPolicy.bookmarkUri(s));}
    @Test public void noSensitiveOriginsOrPaths(){for(String s:new String[]{"https://passwords.google.com/","https://accounts.google.com/","https://example.org/oauth2/callback","https://example.org/reset-password","https://example.org/%6cogin","https://sso.example.org"})assertNull(GeckoListPolicy.bookmarkUri(s));}
    @Test public void historyOnlyOrigin(){assertEquals("https://github.com",GeckoListPolicy.historyOrigin("https://github.com/user/repo"));assertNull(GeckoListPolicy.historyOrigin("https://passwords.google.com/password/example"));}
    @Test public void namesAndHierarchy(){assertEquals("Funk/Empfang",GeckoListPolicy.join("Funk"," Empfang "));assertEquals("Funk",GeckoListPolicy.parent("Funk/Empfang"));assertEquals("Empfang",GeckoListPolicy.leaf("Funk/Empfang"));assertFalse(GeckoListPolicy.validFolder("Funk//Empfang"));}
    @Test public void folderBoundsAndBadNames(){for(String s:new String[]{"","..",".","a/b","a\\b","a\n","a"+(char)0+"b"})assertNull(GeckoListPolicy.folderName(s));assertNull(GeckoListPolicy.join("a/b/c/d/e/f/g/h","i"));}
    @Test public void onlyDirectChildren(){assertEquals(Arrays.asList("Funk/A","Funk/B"),GeckoListPolicy.children("Funk",Arrays.asList("Funk","Funk/B","Funk/A","Funk/A/Kind","Andere")));}
    @Test public void suggestionsPrefixFirst(){assertEquals(Arrays.asList("https://github.com","https://gitlab.com","https://mygit.example"),GeckoListPolicy.suggestions("git",Arrays.asList("https://mygit.example","https://github.com","https://gitlab.com","https://accounts.google.com")));}
    @Test public void noSuggestionsForPrivatePaths(){assertEquals(Collections.emptyList(),GeckoListPolicy.suggestions("https://github.com/path",Arrays.asList("https://github.com")));assertEquals(Collections.emptyList(),GeckoListPolicy.suggestions("github.com?code=x",Arrays.asList("https://github.com")));}
    @Test public void limitAndTitleFallback(){List<String> origins=new java.util.ArrayList<>();for(int i=0;i<20;i++)origins.add("https://git"+i+".example");assertEquals(6,GeckoListPolicy.suggestions("git",origins).size());assertEquals("github.com",GeckoListPolicy.title("https://github.com/repo","https://github.com/repo"));}
}
