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
        final String url,title,folder;
        Entry(String u,String t){this(u,t,"");}
        Entry(String u,String t,String f){url=u;title=t==null?"":t.substring(0,Math.min(t.length(),160));folder=BookmarkFolders.validPath(f)?f:"";}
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
                if(BrowserPolicy.webUri(u)!=null)result.add(new Entry(u,o.optString("title",""),bookmarks?o.optString("folder",""):""));
            }
        }catch(Exception ignored){}
        return result;
    }
    private void write(boolean bookmarks,List<Entry> items){
        JSONArray a=new JSONArray();
        for(Entry item:items){
            if(a.length()>=(bookmarks?128:200))break;
            try{a.put(new JSONObject().put("url",item.url).put("title",item.title).put("folder",item.folder));}catch(Exception ignored){}
        }
        prefs.edit().putString(bookmarks?"bookmarks":"history",a.toString()).apply();
    }
    boolean isBookmarked(String url){for(Entry e:read(true))if(e.url.equals(url))return true;return false;}
    boolean toggleBookmark(String url,String title){
        if(BrowserPolicy.webUri(url)==null)return false;
        List<Entry> items=read(true);
        boolean removed=items.removeIf(e->e.url.equals(url));
        if(!removed){if(items.size()>=128)return false;items.add(0,new Entry(url,title));}write(true,items);return !removed;
    }
    void history(String url,String title){
        if(!privacy.recordHistory()||BrowserPolicy.webUri(url)==null)return;
        List<Entry> items=read(false);items.removeIf(e->e.url.equals(url));items.add(0,new Entry(url,title));write(false,items);
    }
    void removeBookmark(String url){List<Entry> items=read(true);items.removeIf(e->e.url.equals(url));write(true,items);}
    List<String> folders(){
        List<String> result=new ArrayList<>();
        try{JSONArray a=new JSONArray(prefs.getString("bookmark-folders","[]"));
            for(int i=0;i<Math.min(64,a.length());i++){String v=a.optString(i,"");if(!v.isEmpty()&&BookmarkFolders.validPath(v)&&!result.contains(v))result.add(v);}
        }catch(Exception ignored){}
        for(Entry entry:read(true))if(!entry.folder.isEmpty()&&!result.contains(entry.folder))result.add(entry.folder);
        return result;
    }
    boolean addFolder(String parent,String name){
        String path=BookmarkFolders.join(parent,name);List<String> folders=folders();
        if(path==null||folders.contains(path)||folders.size()>=64)return false;
        folders.add(path);prefs.edit().putString("bookmark-folders",new JSONArray(folders).toString()).apply();return true;
    }
    boolean deleteEmptyFolder(String path){
        List<String> folders=folders();if(path.isEmpty()||!folders.contains(path))return false;
        for(String f:folders)if(f.startsWith(path+"/"))return false;
        for(Entry e:read(true))if(e.folder.equals(path)||e.folder.startsWith(path+"/"))return false;
        folders.remove(path);prefs.edit().putString("bookmark-folders",new JSONArray(folders).toString()).apply();return true;
    }
    boolean moveBookmark(String url,String folder){
        if(!folder.isEmpty()&&!folders().contains(folder))return false;
        List<Entry> items=read(true);for(int i=0;i<items.size();i++){Entry e=items.get(i);if(e.url.equals(url)){items.set(i,new Entry(e.url,e.title,folder));write(true,items);return true;}}
        return false;
    }
    List<Entry> imported(){
        List<Entry> result=new ArrayList<>();
        try{String raw=prefs.getString("chrome-import","[]");if(raw.length()>2_000_000)return result;
            JSONArray a=new JSONArray(raw);for(int i=0;i<Math.min(BookmarkFolders.MAX_IMPORT,a.length());i++){
                JSONObject o=a.optJSONObject(i);if(o==null)continue;String u=o.optString("url","");
                if(BrowserPolicy.webUri(u)!=null)result.add(new Entry(u,o.optString("title",""),o.optString("folder","")));
            }
        }catch(Exception ignored){}
        return result;
    }
    boolean replaceImported(List<BookmarkFolders.Link> links){
        if(links.isEmpty()||links.size()>BookmarkFolders.MAX_IMPORT)return false;
        try{JSONArray a=new JSONArray();for(BookmarkFolders.Link l:links)a.put(new JSONObject().put("url",l.url).put("title",l.title).put("folder",l.folder));
            String raw=a.toString();if(raw.length()>2_000_000)return false;
            prefs.edit().putString("chrome-import",raw).apply();return true;
        }catch(Exception e){return false;}
    }
    List<Entry> suggestHistory(String input){
        if(!privacy.recordHistory()||AddressSuggestions.query(input).isEmpty())return new ArrayList<>();
        return AddressSuggestions.find(input,read(false));
    }
    void clearHistory(){prefs.edit().remove("history").apply();}
}
