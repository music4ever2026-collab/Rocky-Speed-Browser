package de.firetvstick2k2.rockyspeedbrowser.gecko;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** Separate local Gecko metadata, no cookie access and no WebView-data import. UI-thread owned. */
final class GeckoLists {
    static final class Entry {
        final String url,title,folder;
        Entry(String u,String t,String f){url=u;title=t;folder=f;}
    }
    private final SharedPreferences prefs;
    private final List<Entry> bookmarks=new ArrayList<>();
    private final List<String> history=new ArrayList<>(),folders=new ArrayList<>();
    private boolean historyEnabled;
    GeckoLists(Context c){
        prefs=c.getSharedPreferences("gecko-local-lists-v1",Context.MODE_PRIVATE);
        try{historyEnabled=prefs.getBoolean("history-on",false);}catch(ClassCastException ignored){}
        try{
            JSONArray a=array("folders");
            for(int i=0;i<Math.min(a.length(),GeckoListPolicy.MAX_FOLDERS);i++){
                String path=a.optString(i,"");
                if(!path.isEmpty()&&GeckoListPolicy.validFolder(path)&&!folders.contains(path)&&folderExists(GeckoListPolicy.parent(path)))folders.add(path);
            }
            a=array("bookmarks");
            for(int i=0;i<Math.min(a.length(),GeckoListPolicy.MAX_BOOKMARKS);i++){
                JSONObject v=a.optJSONObject(i);if(v==null)continue;String u=GeckoListPolicy.bookmarkUri(v.optString("url",""));
                String folder=v.optString("folder","");
                if(u!=null&&find(u)==null&&folderExists(folder))bookmarks.add(new Entry(u,GeckoListPolicy.title(v.optString("title",""),u),folder));
            }
            a=array("history");
            for(int i=0;i<Math.min(a.length(),GeckoListPolicy.MAX_HISTORY);i++){
                String u=a.optString(i,"");if(u.equals(GeckoListPolicy.historyOrigin(u))&&!history.contains(u))history.add(u);
            }
        }catch(Exception ignored){}
    }
    private JSONArray array(String key){
        try{String raw=prefs.getString(key,"[]");if(raw!=null&&raw.length()<=4_000_000)return new JSONArray(raw);}catch(Exception ignored){}
        return new JSONArray();
    }
    boolean historyEnabled(){return historyEnabled;}
    void setHistoryEnabled(boolean value){historyEnabled=value;prefs.edit().putBoolean("history-on",value).apply();}
    List<String> history(){return new ArrayList<>(history);}
    List<String> suggest(String input){return historyEnabled?GeckoListPolicy.suggestions(input,history):new ArrayList<>();}
    void record(String raw){
        if(!historyEnabled)return;String origin=GeckoListPolicy.historyOrigin(raw);if(origin==null)return;
        if(!history.isEmpty()&&history.get(0).equals(origin))return;
        history.remove(origin);history.add(0,origin);while(history.size()>GeckoListPolicy.MAX_HISTORY)history.remove(history.size()-1);
        prefs.edit().putString("history",new JSONArray(history).toString()).apply();
    }
    void clearHistory(){history.clear();prefs.edit().remove("history").apply();}
    List<String> folders(){return new ArrayList<>(folders);}
    List<Entry> allBookmarks(){return new ArrayList<>(bookmarks);}
    byte[] exportBookmarks(){
        List<GeckoBookmarkImport.Link> links=new ArrayList<>();
        for(Entry e:bookmarks)links.add(new GeckoBookmarkImport.Link(e.url,e.title,e.folder));
        return GeckoBookmarkExport.encode(folders(),links);
    }
    boolean folderExists(String folder){return folder!=null&&(folder.isEmpty()||folders.contains(folder));}
    List<Entry> at(String folder){
        List<Entry> out=new ArrayList<>();for(Entry e:bookmarks)if(e.folder.equals(folder))out.add(e);return out;
    }
    Entry find(String url){if(url!=null)for(Entry e:bookmarks)if(e.url.equals(url))return e;return null;}
    boolean addFolder(String parent,String raw){
        String path=GeckoListPolicy.join(parent,raw);
        if(path==null||!folderExists(parent)||folderExists(path)||folders.size()>=GeckoListPolicy.MAX_FOLDERS)return false;
        folders.add(path);saveFolders();return true;
    }
    boolean canDeleteFolder(String path){
        if(path==null||path.isEmpty()||!folders.contains(path))return false;
        for(String f:folders)if(f.startsWith(path+"/"))return false;
        for(Entry e:bookmarks)if(e.folder.equals(path)||e.folder.startsWith(path+"/"))return false;
        return true;
    }
    boolean deleteFolder(String path){
        if(!canDeleteFolder(path))return false;folders.remove(path);saveFolders();return true;
    }
    boolean save(String url,String rawTitle,String folder){
        String u=GeckoListPolicy.bookmarkUri(url);
        if(u==null||!folderExists(folder))return false;
        Entry prior=find(u);if(prior==null&&bookmarks.size()>=GeckoListPolicy.MAX_BOOKMARKS)return false;
        Entry next=new Entry(u,GeckoListPolicy.title(rawTitle,u),folder);
        if(prior==null)bookmarks.add(0,next);else bookmarks.set(bookmarks.indexOf(prior),next);
        saveBookmarks();return true;
    }
    GeckoBookmarkImport.Merge previewImport(GeckoBookmarkImport.Parsed source){
        List<String> urls=new ArrayList<>();for(Entry e:bookmarks)urls.add(e.url);
        return GeckoBookmarkImport.merge(source,folders,urls);
    }
    boolean applyImport(GeckoBookmarkImport.Parsed source,GeckoBookmarkImport.Merge reviewed){
        // Re-evaluate the exact reviewed plan against current UI-thread state.
        GeckoBookmarkImport.Merge next;
        try{next=previewImport(source);}catch(IllegalArgumentException ex){return false;}
        if(!next.folders.equals(reviewed.folders)||next.links.size()!=reviewed.links.size()
                ||next.duplicates!=reviewed.duplicates||next.excluded!=reviewed.excluded)return false;
        for(int i=0;i<next.links.size();i++){
            GeckoBookmarkImport.Link a=next.links.get(i),b=reviewed.links.get(i);
            if(!a.url.equals(b.url)||!a.title.equals(b.title)||!a.folder.equals(b.folder))return false;
        }
        List<String> nextFolders=new ArrayList<>(folders);nextFolders.addAll(next.folders);
        List<Entry> nextBookmarks=new ArrayList<>(bookmarks);
        for(GeckoBookmarkImport.Link link:next.links)nextBookmarks.add(new Entry(link.url,link.title,link.folder));
        try{
            JSONArray folderJson=new JSONArray(nextFolders),bookmarkJson=new JSONArray();
            for(Entry e:nextBookmarks)bookmarkJson.put(new JSONObject().put("url",e.url).put("title",e.title).put("folder",e.folder));
            String f=folderJson.toString(),b=bookmarkJson.toString();
            if(f.length()>4_000_000||b.length()>4_000_000)return false;
            // Publish folders and bookmarks together; never replace the existing list with the file.
            prefs.edit().putString("folders",f).putString("bookmarks",b).apply();
            folders.clear();folders.addAll(nextFolders);bookmarks.clear();bookmarks.addAll(nextBookmarks);
            return true;
        }catch(Exception e){return false;}
    }
    void remove(String url){Entry e=find(url);if(e!=null){bookmarks.remove(e);saveBookmarks();}}
    private void saveFolders(){prefs.edit().putString("folders",new JSONArray(folders).toString()).apply();}
    private void saveBookmarks(){
        try{
            JSONArray a=new JSONArray();for(Entry e:bookmarks)a.put(new JSONObject().put("url",e.url).put("title",e.title).put("folder",e.folder));
            prefs.edit().putString("bookmarks",a.toString()).apply();
        }catch(Exception ignored){}
    }
}
