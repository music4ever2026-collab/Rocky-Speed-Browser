package de.firetvstick2k2.rockyspeedbrowser.gecko;

/** Explicitly configured normal start page. No searching, sensitive or insecure URLs. */
final class GeckoHomePolicy {
    private GeckoHomePolicy(){}
    static String parse(String raw){
        if(raw==null||raw.trim().isEmpty()||GeckoTabState.BLANK.equals(raw))return GeckoTabState.BLANK;
        String t=raw.trim();
        if(t.length()>2048)return null;
        if(!t.regionMatches(true,0,"https://",0,8)){
            if(t.contains(":" )||!t.contains(".")||t.contains(" "))return null;
            t="https://"+t;
        }
        String safe=GeckoTabState.safeUri(t);
        return GeckoTabState.BLANK.equals(safe)?null:safe;
    }
    static String forTab(String configured,boolean privateMode){
        if(privateMode)return GeckoTabState.BLANK;
        String safe=parse(configured);return safe==null?GeckoTabState.BLANK:safe;
    }
}
