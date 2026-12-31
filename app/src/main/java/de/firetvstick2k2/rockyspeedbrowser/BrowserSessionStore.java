package de.firetvstick2k2.rockyspeedbrowser;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;

/** App-private preference data; all values are revalidated when read. */
final class BrowserSessionStore {
    private final SharedPreferences prefs;
    private BrowserSession last;
    BrowserSessionStore(Context c) {
        this(c.getSharedPreferences("rocky-browser-session",Context.MODE_PRIVATE));
    }
    BrowserSessionStore(SharedPreferences preferences){prefs=preferences;}
    SearchEngine searchEngine(){try{return SearchEngine.fromId(prefs.getString("search_engine","GOOGLE"));}catch(ClassCastException e){return SearchEngine.GOOGLE;}}
    void setSearchEngine(SearchEngine engine){prefs.edit().putString("search_engine",(engine==null?SearchEngine.GOOGLE:engine).name()).apply();}
    boolean pullRefreshEnabled(){try{return prefs.getBoolean("pull_refresh",true);}catch(ClassCastException e){return false;}}
    void setPullRefreshEnabled(boolean enabled){prefs.edit().putBoolean("pull_refresh",enabled).apply();}
    boolean desktopDefault(){try{return prefs.getBoolean("desktop_default",false);}catch(ClassCastException e){return false;}}
    void setDesktopDefault(boolean enabled){prefs.edit().putBoolean("desktop_default",enabled).apply();}
    private boolean desktopPage(int i){try{return prefs.getBoolean("desktop"+i,false);}catch(ClassCastException e){return false;}}
    boolean restoreEnabled(){
        try{return prefs.getBoolean("restore",true);}catch(ClassCastException e){return false;}
    }
    String homeUrl(){
        try{String u=prefs.getString("home","");return BrowserPolicy.webUri(u)!=null?u:"";}
        catch(ClassCastException e){return "";}
    }
    void setHomeUrl(String url){
        prefs.edit().putString("home",BrowserPolicy.webUri(url)!=null?url:"").apply();
    }
    void setRestoreEnabled(boolean enabled){
        SharedPreferences.Editor e=prefs.edit().putBoolean("restore",enabled);
        if(!enabled){removeSession(e);last=null;}e.apply();
    }
    private void removeSession(SharedPreferences.Editor editor){
        editor.remove("count").remove("selected");
        for(int i=0;i<BrowserPolicy.MAX_TABS;i++)editor.remove("url"+i).remove("title"+i).remove("desktop"+i);
    }
    BrowserSession read(){
        List<BrowserSession.Page> pages=new ArrayList<>();
        if(!restoreEnabled())return new BrowserSession(pages,-1);
        try{
            int count=prefs.getInt("count",0);
            if(count<1||count>BrowserPolicy.MAX_TABS)return new BrowserSession(pages,-1);
            for(int i=0;i<count;i++)pages.add(new BrowserSession.Page(prefs.getString("url"+i,""),prefs.getString("title"+i,""),desktopPage(i)));
            BrowserSession s=new BrowserSession(pages,prefs.getInt("selected",0));last=s;return s;
        }catch(ClassCastException e){return new BrowserSession(new ArrayList<>(),-1);}
    }
    void save(BrowserSession snapshot){
        if(!restoreEnabled()||snapshot.equals(last))return;
        SharedPreferences.Editor e=prefs.edit();removeSession(e);
        e.putInt("count",snapshot.pages.size()).putInt("selected",snapshot.selected);
        for(int i=0;i<snapshot.pages.size();i++){
            BrowserSession.Page p=snapshot.pages.get(i);
            e.putString("url"+i,p.url).putString("title"+i,p.title).putBoolean("desktop"+i,p.desktop);
        }
        e.apply();last=snapshot;
    }
}
