package de.firetvstick2k2.rockyspeedbrowser;

/** Fixed HTTPS search providers, never retain or prefetch typed queries. */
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
}
