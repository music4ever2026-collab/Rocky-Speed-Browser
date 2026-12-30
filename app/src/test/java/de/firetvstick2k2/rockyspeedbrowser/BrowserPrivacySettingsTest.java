package de.firetvstick2k2.rockyspeedbrowser;

import android.content.SharedPreferences;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

public class BrowserPrivacySettingsTest {
    private static final class Preferences {
        final Map<String,Object> data=new HashMap<>();
        int writes,reads;
        SharedPreferences prefs=(SharedPreferences)Proxy.newProxyInstance(
            SharedPreferences.class.getClassLoader(),new Class<?>[]{SharedPreferences.class},(p,m,a)->{
                switch(m.getName()){
                    case "getString":return cast(a,String.class);
                    case "getBoolean":return cast(a,Boolean.class);
                    case "edit":return editor();
                    default:throw new AssertionError(m.getName());
                }
            });
        Object cast(Object[] a,Class<?> type){
            reads++;return data.containsKey(a[0])?type.cast(data.get(a[0])):a[1];
        }
        SharedPreferences.Editor editor(){
            final Map<String,Object> pending=new HashMap<>();
            return (SharedPreferences.Editor)Proxy.newProxyInstance(
                SharedPreferences.Editor.class.getClassLoader(),new Class<?>[]{SharedPreferences.Editor.class},(p,m,a)->{
                    switch(m.getName()){
                        case "putString":case "putBoolean":pending.put((String)a[0],a[1]);return p;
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
    @Test public void initialDefaultsAndIndependentPersistentChoices(){
        Preferences p=new Preferences();BrowserPrivacySettings settings=new BrowserPrivacySettings(p.prefs);
        assertTrue(settings.recordHistory());assertTrue(settings.acceptCookies());
        settings.setRecordHistory(false);
        BrowserPrivacySettings reopened=new BrowserPrivacySettings(p.prefs);
        assertFalse(reopened.recordHistory());assertTrue(reopened.acceptCookies());
        reopened.setAcceptCookies(false);
        assertFalse(settings.recordHistory());assertFalse(settings.acceptCookies());
        settings.setRecordHistory(true);assertTrue(reopened.recordHistory());assertFalse(reopened.acceptCookies());
    }
    @Test public void invalidPreferenceTypeFailsClosedIndependently(){
        Preferences p=new Preferences();BrowserPrivacySettings settings=new BrowserPrivacySettings(p.prefs);
        p.data.put("accept_cookies","bad");assertFalse(settings.acceptCookies());assertTrue(settings.recordHistory());
        p.data.put("record_history",42);assertFalse(settings.recordHistory());
    }
    @Test public void actualBrowserStoreDoesNotReadOrWriteHistoryWhileDisabled(){
        Preferences settingsPrefs=new Preferences(), lists=new Preferences();
        lists.data.put("history","old history");lists.data.put("bookmarks","old bookmarks");
        BrowserPrivacySettings settings=new BrowserPrivacySettings(settingsPrefs.prefs);settings.setRecordHistory(false);
        BrowserStore store=new BrowserStore(lists.prefs,settings);
        store.history("https://example.org/visited","Visited");
        assertEquals(0,lists.reads);assertEquals(0,lists.writes);
        assertEquals("old history",lists.data.get("history"));assertEquals("old bookmarks",lists.data.get("bookmarks"));
    }
    @Test public void historySuggestionsDoNotReadListsWhenHistoryDisabledOrInputEmpty(){
        Preferences settingsPrefs=new Preferences(), lists=new Preferences();
        lists.data.put("history","old history");
        BrowserPrivacySettings settings=new BrowserPrivacySettings(settingsPrefs.prefs);
        BrowserStore store=new BrowserStore(lists.prefs,settings);
        settings.setRecordHistory(false);
        assertTrue(store.suggestHistory("git").isEmpty());assertEquals(0,lists.reads);
        settings.setRecordHistory(true);
        assertTrue(store.suggestHistory(" ").isEmpty());assertEquals(0,lists.reads);
        assertEquals(0,lists.writes);
    }
    @Test public void explicitHistoryClearDoesNotEraseBookmarksOrPrivacyChoices(){
        Preferences settingsPrefs=new Preferences(),lists=new Preferences();
        lists.data.put("history","old history");lists.data.put("bookmarks","old bookmarks");
        BrowserPrivacySettings settings=new BrowserPrivacySettings(settingsPrefs.prefs);settings.setAcceptCookies(false);
        BrowserStore store=new BrowserStore(lists.prefs,settings);store.clearHistory();
        assertFalse(lists.data.containsKey("history"));assertEquals("old bookmarks",lists.data.get("bookmarks"));
        assertTrue(settings.recordHistory());assertFalse(settings.acceptCookies());
    }
    @Test public void systemAutofillPreferencePersistsIndependentlyAndFailsClosed(){
        Preferences p=new Preferences();BrowserPrivacySettings settings=new BrowserPrivacySettings(p.prefs);
        assertTrue(settings.systemAutofill());
        settings.setSystemAutofill(false);
        BrowserPrivacySettings reopened=new BrowserPrivacySettings(p.prefs);
        assertFalse(reopened.systemAutofill());assertTrue(reopened.acceptCookies());assertTrue(reopened.recordHistory());
        p.data.put("system_autofill","invalid");assertFalse(reopened.systemAutofill());
        reopened.setSystemAutofill(true);assertTrue(settings.systemAutofill());
    }
}
