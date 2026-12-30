package de.firetvstick2k2.rockyspeedbrowser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class AddressSuggestionsTest {
    private static BrowserStore.Entry e(String u,String t){return new BrowserStore.Entry(u,t);}
    @Test public void domainPrefixRanksAheadOfTitleAndSubstring(){
        BrowserStore.Entry title=e("https://example.org/","Git tutorial"),
            substring=e("https://example.net/git","Example"),
            recent=e("https://github.com/new","New"), older=e("https://www.github.com/old","Old");
        assertEquals(Arrays.asList(recent,older,title,substring),AddressSuggestions.find("GIT",Arrays.asList(title,substring,recent,older)));
    }
    @Test public void narrowsWithEveryLetterAndAcceptsFullPrefix(){
        BrowserStore.Entry a=e("https://github.com/project","One"),b=e("https://gitea.com/team","Two"),c=e("https://google.com/","Three");
        List<BrowserStore.Entry> h=Arrays.asList(a,b,c);
        assertEquals(3,AddressSuggestions.find("g",h).size());
        assertEquals(2,AddressSuggestions.find("gi",h).size());
        assertEquals(Arrays.asList(a),AddressSuggestions.find("gith",h));
        assertEquals(Arrays.asList(a),AddressSuggestions.find("https://github.com/pr",h));
    }
    @Test public void emptyOrInvalidQueryHasNoResults(){
        List<BrowserStore.Entry> h=Arrays.asList(e("https://github.com/","GitHub"));
        assertTrue(AddressSuggestions.find("",h).isEmpty());
        assertTrue(AddressSuggestions.find("  ",h).isEmpty());
        assertTrue(AddressSuggestions.find("git\n",h).isEmpty());
        assertTrue(AddressSuggestions.find("not-present",h).isEmpty());
    }
    @Test public void boundsResultsAndRemovesExactDuplicates(){
        List<BrowserStore.Entry> h=new ArrayList<>();
        BrowserStore.Entry first=e("https://github.com/0","First");h.add(first);h.add(first);
        for(int i=1;i<20;i++)h.add(e("https://github.com/"+i,"Repo "+i));
        List<BrowserStore.Entry> hits=AddressSuggestions.find("git",h);
        assertEquals(6,hits.size());assertSame(first,hits.get(0));
        assertEquals("https://github.com/5",hits.get(5).url);
    }
    @Test public void invalidSchemesUserinfoAndNonMatchesAreExcluded(){
        List<BrowserStore.Entry> h=Arrays.asList(e("javascript:alert(1)","Git"),e("https://user@github.com","Git"),e("https://example.org/?q=github","Other"));
        assertTrue(AddressSuggestions.find("git",h).isEmpty());
    }
    @Test public void selectedEntryRetainsExactUrlAndDisplayOmitsQueryFragment(){
        String url="https://github.com/u/repo?secret=abc#token";
        BrowserStore.Entry a=e(url,url);
        assertSame(a,AddressSuggestions.find("git",Arrays.asList(a)).get(0));
        assertEquals(url,AddressSuggestions.find("git",Arrays.asList(a)).get(0).url);
        assertEquals("github.com/u/repo …",AddressSuggestions.visibleAddress(url));
        assertEquals("github.com/u/repo …",AddressSuggestions.caption(a));
    }
    @Test public void typedPathOrTitleCanFindExistingAddresses(){
        BrowserStore.Entry a=e("https://example.org/files/rocky","Rocky Browser");
        assertEquals(Arrays.asList(a),AddressSuggestions.find("rocky",Arrays.asList(a)));
        assertEquals(Arrays.asList(a),AddressSuggestions.find("example.org/files",Arrays.asList(a)));
    }
}
