package de.firetvstick2k2.rockyspeedbrowser.gecko;

import java.net.URLEncoder;
import java.io.UnsupportedEncodingException;

/** Only explicit user-submitted searches to fixed HTTPS providers. No suggestions, storage or prefetch. */
enum SearchEngine {
    GOOGLE("Google","https://www.google.com/search?q="),
    BING("Bing","https://www.bing.com/search?q="),
    DUCKDUCKGO("DuckDuckGo","https://duckduckgo.com/?q=");
    final String label,prefix;
    SearchEngine(String label,String prefix){this.label=label;this.prefix=prefix;}
    static SearchEngine fromId(String id){
        if(id!=null)for(SearchEngine engine:values())if(engine.name().equals(id))return engine;
        return GOOGLE;
    }
    String searchUri(String text){
        if(text==null||text.length()>4096||text.chars().anyMatch(c->c<32||c==127))return null;
        String query=text.trim();
        if(query.isEmpty())return null;
        try{
            String uri=prefix+URLEncoder.encode(query,"UTF-8");
            return NavigationPolicy.allowed(uri)?uri:null;
        }catch(UnsupportedEncodingException impossible){return null;}
    }
}
