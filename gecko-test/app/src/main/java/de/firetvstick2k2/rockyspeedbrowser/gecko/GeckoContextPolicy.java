package de.firetvstick2k2.rockyspeedbrowser.gecko;

/** Native context menu presents only validated HTTPS targets, never executes link text. */
final class GeckoContextPolicy {
    private GeckoContextPolicy(){}
    static String openable(String raw){
        return NavigationPolicy.https(raw)!=null&&!raw.codePoints().anyMatch(c->Character.isISOControl(c)||Character.getType(c)==Character.FORMAT)?raw:null;
    }
    static boolean sourceAllowed(String page,String confirmedOrigin,String base,boolean secure){
        String origin=NavigationPolicy.origin(page);
        return secure&&!origin.isEmpty()&&origin.equals(confirmedOrigin)&&origin.equals(NavigationPolicy.origin(base));
    }
    static String copyable(String raw,boolean privateMode){
        return privateMode||openable(raw)==null?null:GeckoListPolicy.bookmarkUri(raw);
    }
    static String image(String src,boolean imageElement){
        return imageElement?openable(src):null;
    }
}
