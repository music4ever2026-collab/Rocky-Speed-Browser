package de.firetvstick2k2.rockyspeedbrowser;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** Local, bounded lists. Explicit bookmark operations; no cloud sync, no cookies exported. */
final class BrowserStore {
    static final class Entry {
        final String url,title;
        Entry(String u,String t){url=u;title=t==null?"":t.substring(0,Math.min(t.length(),160));}
        String label(){return (title.isEmpty()?url:title)+"\n"+url;}
    }
    private final SharedPreferences prefs;
    private final BrowserPrivacySettings privacy;
    BrowserStore(Context c,BrowserPrivacySettings settings){this(c.getSharedPreferences("rocky-browser-lists",Context.MODE_PRIVATE),settings);}
    BrowserStore(SharedPreferences preferences,BrowserPrivacySettings settings){prefs=preferences;privacy=settings;}
    List<Entry> read(boolean bookmarks){
        List<Entry> result=new ArrayList<>();
        String raw=prefs.getString(bookmarks?"bookmarks":"history","[]");
        if(raw==null||raw.length()>2_000_000)return result;
        try{
            JSONArray json=new JSONArray(raw);
            for(int i=0;i<Math.min(bookmarks?128:200,json.length());i++){
                JSONObject o=json.optJSONObject(i);
                if(o==null)continue;String u=o.optString("url","");
                if(BrowserPolicy.webUri(u)!=null)result.add(new Entry(u,o.optString("title","")));
            }
        }catch(Exception ignored){}
        return result;
    }
    private void write(boolean bookmarks,List<Entry> items){
        JSONArray a=new JSONArray();
        for(Entry item:items){
            if(a.length()>=(bookmarks?128:200))break;
            try{a.put(new JSONObject().put("url",item.url).put("title",item.title));}catch(Exception ignored){}
        }
        prefs.edit().putString(bookmarks?"bookmarks":"history",a.toString()).apply();
    }
    boolean isBookmarked(String url){for(Entry e:read(true))if(e.url.equals(url))return true;return false;}
    boolean toggleBookmark(String url,String title){
        if(BrowserPolicy.webUri(url)==null)return false;
        List<Entry> items=read(true);
        boolean removed=items.removeIf(e->e.url.equals(url));
        if(!removed)items.add(0,new Entry(url,title));write(true,items);return !removed;
    }
    void history(String url,String title){
        if(!privacy.recordHistory()||BrowserPolicy.webUri(url)==null)return;
        List<Entry> items=read(false);items.removeIf(e->e.url.equals(url));items.add(0,new Entry(url,title));write(false,items);
    }
    void removeBookmark(String url){List<Entry> items=read(true);items.removeIf(e->e.url.equals(url));write(true,items);}
    void clearHistory(){prefs.edit().remove("history").apply();}
}
