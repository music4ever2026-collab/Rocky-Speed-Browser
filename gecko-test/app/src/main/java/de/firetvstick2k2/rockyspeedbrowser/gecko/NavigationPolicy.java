package de.firetvstick2k2.rockyspeedbrowser.gecko;

import java.net.URI;
import java.util.Locale;

/** Test browser: explicit HTTPS, plus the engine's blank/license/build pages. No intent dispatch. */
final class NavigationPolicy {
    private NavigationPolicy() {}
    static URI https(String raw) {
        if (raw == null || raw.isEmpty() || raw.length() > 32768
                || raw.chars().anyMatch(c -> c < 33 || c == 127 || c == '\\')) return null;
        try {
            URI uri = new URI(raw);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                    || uri.getRawUserInfo() != null || uri.getPort() == 0 || uri.getPort() > 65535) return null;
            return uri;
        } catch (Exception e) { return null; }
    }
    /** Only ACTION_VIEW data from Android. No search fallback, local pages or external dispatch.
     * Preserve the original HTTPS URL byte-for-byte; HTTP is attempted only as HTTPS. */
    static String externalLink(String action,String raw) {
        if(!"android.intent.action.VIEW".equals(action)||raw==null)return null;
        if(https(raw)!=null)return raw;
        return httpsAlternative(raw);
    }
    /** Exact scheme substitution only. Never return an HTTP URL, infer a port,
     * unwrap a redirect parameter, reconstruct a POST or accept credentials. */
    static String httpsAlternative(String raw){
        if(raw==null||!raw.regionMatches(true,0,"http://",0,7))return null;
        String upgraded="https://"+raw.substring(7);
        URI uri=https(upgraded);
        return uri!=null&&uri.getPort()==-1&&uri.getRawAuthority().equalsIgnoreCase(uri.getHost())?upgraded:null;
    }
    static boolean canOfferHttps(String proposed,String attempted,boolean foregroundOwner,
                                 boolean userGestureOrRedirect,boolean dialogBusy){
        return https(proposed)!=null&&foregroundOwner&&userGestureOrRedirect&&!dialogBusy
            &&!proposed.equals(attempted);
    }
    static boolean allowed(String raw) {
        return https(raw) != null || "about:blank".equals(raw) || "about:license".equals(raw)
                || "about:buildconfig".equals(raw);
    }
    static String typed(String raw) {
        if (raw == null) return null;
        String t = raw.trim();
        if (allowed(t)) return t;
        if (t.isEmpty() || t.contains(":") || t.startsWith("/") || t.contains(" ")) return null;
        String u = "https://" + t;
        return https(u) == null ? null : u;
    }
    /** Address bar: explicit URLs are never turned into search queries on validation failure. */
    static String addressInput(String raw,SearchEngine engine) {
        if(raw==null||raw.length()>32768||raw.chars().anyMatch(c->c<32||c==127))return null;
        String t=raw.trim();if(t.isEmpty())return null;
        if(allowed(t))return t;
        String alternative=httpsAlternative(t);if(alternative!=null)return alternative;
        // An explicitly typed scheme, path, userinfo, or malformed URL is not sent to search.
        if(t.contains(":")||t.startsWith("/")||t.contains("\\")||t.contains("@"))return null;
        if(!t.contains(" ")&&(t.contains(".")||"localhost".equalsIgnoreCase(t)))return typed(t);
        if(t.startsWith("www.")||t.contains("/")||t.contains("?")||t.contains("#"))return null;
        return (engine==null?SearchEngine.GOOGLE:engine).searchUri(t);
    }
    static String origin(String raw) {
        URI u = https(raw);
        if (u == null) return "";
        String host = u.getHost().toLowerCase(Locale.ROOT);
        return "https://" + host + (u.getPort() != -1 && u.getPort() != 443 ? ":" + u.getPort() : "");
    }
    /** On an unfocused address bar, never expose query, fragment or private path. */
    static String visibleAddress(String raw) {
        if ("about:blank".equals(raw)) return "";
        if ("about:license".equals(raw)||"about:buildconfig".equals(raw)) return raw;
        return origin(raw);
    }
    static String displayHost(String raw) {
        String origin = origin(raw);
        return origin.isEmpty() ? (allowed(raw) ? "Lokale Browserseite" : "Unbekannte Herkunft") : origin;
    }
}
