package de.firetvstick2k2.rockyspeedbrowser.gecko;

/** UI-only rules for local page find and explicit Android share. No JavaScript or network. */
final class PageToolsPolicy {
    private PageToolsPolicy(){}
    static String findQuery(String raw){
        if(raw==null||raw.length()>256||raw.codePoints().anyMatch(c->Character.isISOControl(c)||Character.getType(c)==Character.FORMAT))return null;
        String t=raw.trim();return t.isEmpty()?null:t;
    }
    static String findLabel(boolean found,int current,int total){
        if(!found)return "0 Treffer";
        if(current>0&&total>=current)return current+" / "+total;
        return current>0?"Treffer "+current:"Treffer";
    }
    static String shareable(String raw,boolean verified){return verified?GeckoListPolicy.bookmarkUri(raw):null;}
}
