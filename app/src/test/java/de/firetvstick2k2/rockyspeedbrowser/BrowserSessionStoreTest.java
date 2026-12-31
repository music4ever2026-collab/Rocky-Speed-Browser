package de.firetvstick2k2.rockyspeedbrowser;

import android.content.SharedPreferences;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

/** Exercises actual session-store code with an in-memory implementation of the Android interface. */
public class BrowserSessionStoreTest {
    private static final class Preferences {
        final Map<String,Object> data=new HashMap<>();
        int writes;
        SharedPreferences prefs=(SharedPreferences)Proxy.newProxyInstance(
            SharedPreferences.class.getClassLoader(),new Class<?>[]{SharedPreferences.class},(p,m,a)->{
                switch(m.getName()){
                    case "getString":return cast(a,String.class);
                    case "getBoolean":return cast(a,Boolean.class);
                    case "getInt":return cast(a,Integer.class);
                    case "edit":return editor();
                    default:throw new AssertionError(m.getName());
                }
            });
        Object cast(Object[] a,Class<?> type){
            return data.containsKey(a[0])?type.cast(data.get(a[0])):a[1];
        }
        SharedPreferences.Editor editor(){
            final Map<String,Object> pending=new HashMap<>();
            return (SharedPreferences.Editor)Proxy.newProxyInstance(
                SharedPreferences.Editor.class.getClassLoader(),new Class<?>[]{SharedPreferences.Editor.class},(p,m,a)->{
                    switch(m.getName()){
                        case "putString":case "putBoolean":case "putInt":pending.put((String)a[0],a[1]);return p;
                        case "remove":pending.put((String)a[0],null);return p;
                        case "apply":
                            for(Map.Entry<String,Object> e:pending.entrySet()){
                                if(e.getValue()==null)data.remove(e.getKey());else data.put(e.getKey(),e.getValue());
                            }
                            writes++;return null;
                        default:throw new AssertionError(m.getName());
                    }
                });
        }
    }
    private BrowserSession sample(){
        return new BrowserSession(Arrays.asList(new BrowserSession.Page("https://example.org/a","A"),new BrowserSession.Page("",""),new BrowserSession.Page("http://example.org/b","B")),2);
    }
    @Test public void actualStoreRoundTripsAfterNewInstanceAndSkipsUnchangedWrites(){
        Preferences p=new Preferences();
        BrowserSessionStore store=new BrowserSessionStore(p.prefs);
        assertTrue(store.restoreEnabled());assertTrue(store.read().pages.isEmpty());
        BrowserSession s=sample();store.save(s);assertEquals(1,p.writes);
        store.save(sample());assertEquals(1,p.writes);
        BrowserSessionStore restarted=new BrowserSessionStore(p.prefs);
        assertEquals(s,restarted.read());restarted.save(s);assertEquals(1,p.writes);
    }
    @Test public void disablingClearsOnlySessionAndPreventsFutureWrites(){
        Preferences p=new Preferences();BrowserSessionStore store=new BrowserSessionStore(p.prefs);
        store.setHomeUrl("https://example.org/home");store.save(sample());store.setRestoreEnabled(false);
        assertFalse(store.restoreEnabled());assertTrue(store.read().pages.isEmpty());
        assertFalse(p.data.containsKey("count"));assertFalse(p.data.containsKey("url0"));
        int writes=p.writes;store.save(sample());assertEquals(writes,p.writes);
        BrowserSessionStore restarted=new BrowserSessionStore(p.prefs);
        assertFalse(restarted.restoreEnabled());assertEquals("https://example.org/home",restarted.homeUrl());
        restarted.setRestoreEnabled(true);restarted.save(sample());assertEquals(sample(),new BrowserSessionStore(p.prefs).read());
    }
    @Test public void roundTripsOneHundredTabsAndRemovesStaleAddresses(){
        Preferences p=new Preferences();BrowserSessionStore store=new BrowserSessionStore(p.prefs);
        java.util.List<BrowserSession.Page> pages=new java.util.ArrayList<>();
        for(int i=0;i<100;i++)pages.add(new BrowserSession.Page("https://example.org/"+i,"Tab "+i));
        BrowserSession many=new BrowserSession(pages,99);
        store.save(many);
        assertEquals(100,many.pages.size());assertEquals(99,many.selected);
        assertEquals(many,new BrowserSessionStore(p.prefs).read());
        store.save(sample());assertFalse(p.data.containsKey("url99"));assertFalse(p.data.containsKey("title99"));
        store.save(many);store.setRestoreEnabled(false);
        assertFalse(p.data.containsKey("url99"));assertFalse(p.data.containsKey("title99"));
        assertTrue(new BrowserSessionStore(p.prefs).read().pages.isEmpty());
    }
    @Test public void freshBlankSessionReplacesAllOldAddresses(){
        Preferences p=new Preferences();BrowserSessionStore store=new BrowserSessionStore(p.prefs);
        store.setHomeUrl("https://example.org/home");store.setSearchEngine(SearchEngine.BING);store.save(sample());
        BrowserSession blank=new BrowserSession(Arrays.asList(new BrowserSession.Page("","Neuer Tab")),0);store.save(blank);
        BrowserSessionStore restarted=new BrowserSessionStore(p.prefs);assertEquals(blank,restarted.read());
        assertFalse(p.data.containsKey("url1"));assertFalse(p.data.containsKey("url2"));
        assertEquals("https://example.org/home",restarted.homeUrl());assertEquals(SearchEngine.BING,restarted.searchEngine());
    }
    @Test public void desktopModePersistsPerTabAndAsNewTabDefault(){
        Preferences p=new Preferences();BrowserSessionStore store=new BrowserSessionStore(p.prefs);
        assertFalse(store.desktopDefault());store.setDesktopDefault(true);
        BrowserSession current=new BrowserSession(Arrays.asList(
            new BrowserSession.Page("https://example.org/a","A",true),
            new BrowserSession.Page("","",true),new BrowserSession.Page("https://example.net","B",false)),1);
        store.save(current);
        BrowserSessionStore restarted=new BrowserSessionStore(p.prefs);assertTrue(restarted.desktopDefault());
        assertEquals(current,restarted.read());
        restarted.save(new BrowserSession(Arrays.asList(new BrowserSession.Page("https://example.org/a","A",false)),0));
        assertFalse(new BrowserSessionStore(p.prefs).read().pages.get(0).desktop);
        assertFalse(p.data.containsKey("desktop1"));
        restarted.setRestoreEnabled(false);
        assertFalse(p.data.containsKey("desktop0"));assertTrue(restarted.desktopDefault());
        restarted.setDesktopDefault(false);assertFalse(new BrowserSessionStore(p.prefs).desktopDefault());
    }
    @Test public void desktopModeLegacyAndCorruptPreferenceDefaultToMobile(){
        Preferences p=new Preferences();BrowserSessionStore store=new BrowserSessionStore(p.prefs);
        p.data.put("count",1);p.data.put("url0","https://example.org");
        assertFalse(store.read().pages.get(0).desktop);
        p.data.put("desktop0","bad");p.data.put("desktop_default","bad");
        assertFalse(store.read().pages.get(0).desktop);assertFalse(store.desktopDefault());
    }
    @Test public void searchEngineIsPersistedAndInvalidValueDefaults(){
        Preferences p=new Preferences();BrowserSessionStore store=new BrowserSessionStore(p.prefs);
        assertEquals(SearchEngine.GOOGLE,store.searchEngine());store.setSearchEngine(SearchEngine.DUCKDUCKGO);
        assertEquals(SearchEngine.DUCKDUCKGO,new BrowserSessionStore(p.prefs).searchEngine());store.setRestoreEnabled(false);
        assertEquals(SearchEngine.DUCKDUCKGO,store.searchEngine());p.data.put("search_engine","unknown");
        assertEquals(SearchEngine.GOOGLE,store.searchEngine());p.data.put("search_engine",1);assertEquals(SearchEngine.GOOGLE,store.searchEngine());
    }
    @Test public void pullRefreshPreferencePersistsAndWrongTypeDisables(){
        Preferences p=new Preferences();BrowserSessionStore store=new BrowserSessionStore(p.prefs);assertTrue(store.pullRefreshEnabled());
        store.setPullRefreshEnabled(false);assertFalse(new BrowserSessionStore(p.prefs).pullRefreshEnabled());
        store.setRestoreEnabled(false);assertFalse(store.pullRefreshEnabled());store.setPullRefreshEnabled(true);assertTrue(store.pullRefreshEnabled());
        p.data.put("pull_refresh","wrong");assertFalse(store.pullRefreshEnabled());
    }
    @Test public void corruptPreferencesAreBoundedAndDoNotLaunchInvalidUrls(){
        Preferences p=new Preferences();BrowserSessionStore store=new BrowserSessionStore(p.prefs);
        p.data.put("count",1000);assertTrue(store.read().pages.isEmpty());
        p.data.put("count",2);p.data.put("url0","javascript:alert(1)");p.data.put("url1","https://example.org");p.data.put("selected",5);
        BrowserSession s=store.read();assertEquals(2,s.pages.size());assertEquals("",s.pages.get(0).url);assertEquals(1,s.selected);
        p.data.put("count","wrong type");assertTrue(store.read().pages.isEmpty());
        p.data.put("home","file:///tmp/x");assertEquals("",store.homeUrl());
        p.data.put("restore","wrong type");assertFalse(store.restoreEnabled());
    }
}
