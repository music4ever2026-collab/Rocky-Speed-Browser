package de.firetvstick2k2.rockyspeedbrowser;

import java.net.URI;
import java.net.URLEncoder;
import java.util.Locale;
import java.util.regex.Pattern;

/** Only explicit HTTP(S) browsing. No JavaScript, file, content or intent URL dispatch. */
final class BrowserPolicy {
    static final int MAX_TABS = 100;
    static final int MAX_URL = 8192;
    static final int MAX_SOURCE_BYTES = 512 * 1024;
    static final int PAGE_CHARS = 24 * 1024;
    static final int MAX_CONSOLE = 100;
    private static final Pattern SCHEME = Pattern.compile("^[a-zA-Z][a-zA-Z0-9+.-]*:.*", Pattern.DOTALL);
    private static final Pattern HOST = Pattern.compile("^(?:localhost|(?:[A-Za-z0-9-]+\\.)+[A-Za-z0-9-]+|\\[[0-9a-fA-F:]+\\])(?::[0-9]{1,5})?(?:[/?#].*)?$");

    private BrowserPolicy() {}

    static URI webUri(String value) {
        if (value == null || value.length() > MAX_URL || value.chars().anyMatch(c -> c < 33 || c == 127 || c == '\\')) return null;
        try {
            URI u = new URI(value);
            String scheme = u.getScheme();
            if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) return null;
            if (u.getHost() == null || u.getRawUserInfo() != null || u.getPort() > 65535 || u.getPort() == 0) return null;
            return u;
        } catch (Exception e) { return null; }
    }

    // Only for links already offered by the WebView navigation callback, not raw GETs,
    // address input, downloads, autofill, saved history or external app dispatch.
    // Chromium owns parsing/canonicalization of the path, query and fragment. Java URI's
    // narrower grammar and 8 KiB persistence limit must not reject a real browser link.
    static final int MAX_ENGINE_URL = 128 * 1024;
    static URI engineNavigationOrigin(String value) {
        if (value == null || value.length() > MAX_ENGINE_URL
                || value.chars().anyMatch(ch -> ch < 32 || ch == 127 || ch == '\\')) return null;
        final int start;
        if (value.regionMatches(true,0,"https://",0,8)) start=8;
        else if (value.regionMatches(true,0,"http://",0,7)) start=7;
        else return null;
        int end=start;
        while(end<value.length() && value.charAt(end)!='/' && value.charAt(end)!='?' && value.charAt(end)!='#') end++;
        if(end==start || end-start>1024) return null;
        // Only a strictly parsed HTTP(S) authority (host, valid port, no credentials).
        // Never reconstruct or forward the link; WebView continues the original request.
        return webUri(value.substring(0,end));
    }
    static boolean engineNavigationIsHttp(String value) {
        URI origin=engineNavigationOrigin(value);
        return origin!=null && "http".equalsIgnoreCase(origin.getScheme());
    }

    /** User-entered text only. Search is explicit on pressing Go, not on every keystroke. */
    static String address(String text) {return address(text,SearchEngine.GOOGLE);}
    static String address(String text,SearchEngine engine) {
        return address(text,engine,true);
    }
    /** Local HTTP is an address-bar convenience, never a TLS fallback.
     * Private browsing explicitly retains HTTPS-only resolution. */
    static String address(String text,SearchEngine engine,boolean allowLocalHttp) {
        if (text == null) return null;
        String t = text.trim();
        if (t.isEmpty() || t.length() > MAX_URL || t.chars().anyMatch(c -> c < 32 || c == 127 || c == '\\')) return null;
        if (webUri(t) != null) return t;
        if (HOST.matcher(t).matches()) {
            String url = "https://" + t;
            URI candidate = webUri(url);
            if (candidate == null) return null;
            // Literal canonical RFC1918 IPv4 only: no DNS lookups, no probe,
            // no automatic downgrade of an explicitly entered HTTPS URL.
            if (allowLocalHttp && privateIpv4(candidate.getHost())) return "http://" + t;
            return url;
        }
        if (SCHEME.matcher(t).matches() || t.startsWith("//")) return null;
        try {
            String url = (engine==null?SearchEngine.GOOGLE:engine).prefix + URLEncoder.encode(t, "UTF-8");
            return webUri(url) == null ? null : url;
        } catch (java.io.UnsupportedEncodingException impossible) { return null; }
    }

    private static boolean privateIpv4(String host) {
        if (host == null) return false;
        String[] parts = host.split("\\.", -1);
        if (parts.length != 4) return false;
        int[] octets = new int[4];
        for (int i=0;i<4;i++) {
            String p=parts[i];
            if (p.isEmpty() || p.length()>3 || (p.length()>1 && p.charAt(0)=='0')) return false;
            int value=0;
            for (int j=0;j<p.length();j++) {
                char c=p.charAt(j);
                if(c<'0'||c>'9') return false;
                value=value*10+c-'0';
            }
            if(value>255) return false;
            octets[i]=value;
        }
        return octets[0]==10 || (octets[0]==172 && octets[1]>=16 && octets[1]<=31)
            || (octets[0]==192 && octets[1]==168);
    }

    static boolean isHttp(String value) {
        URI u = webUri(value);
        return u != null && "http".equalsIgnoreCase(u.getScheme());
    }

    static boolean isTextContent(String type) {
        if (type == null) return false;
        String mime = type.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
        return mime.startsWith("text/") || mime.equals("application/xhtml+xml") ||
            mime.equals("application/xml") || mime.equals("application/json") ||
            mime.equals("application/javascript") || mime.equals("application/ld+json");
    }

    static int pageCount(String text) {
        if (text == null || text.isEmpty()) return 1;
        int n=text.length();
        boolean splitLast=n>1 && n%PAGE_CHARS==1 && Character.isLowSurrogate(text.charAt(n-1)) && Character.isHighSurrogate(text.charAt(n-2));
        return Math.max(1,(n+PAGE_CHARS-1)/PAGE_CHARS-(splitLast?1:0));
    }
    static String page(String text,int index) {
        if (text == null || text.isEmpty()) return "";
        int p = Math.max(0, Math.min(index,pageCount(text)-1));
        int start=p*PAGE_CHARS,end=Math.min(text.length(), start+PAGE_CHARS);
        if(start>0 && start<text.length() && Character.isLowSurrogate(text.charAt(start)) && Character.isHighSurrogate(text.charAt(start-1))) start++;
        if(end<text.length() && Character.isLowSurrogate(text.charAt(end)) && Character.isHighSurrogate(text.charAt(end-1))) end++;
        return text.substring(Math.min(start,end),end);
    }

    static String safeFilename(String suggested) {
        String name = suggested == null ? "" : suggested.replaceAll("[^\\p{L}\\p{N}._ -]", "_").trim();
        if (name.length() > 100) name = name.substring(0,100);
        if (!name.isEmpty() && Character.isHighSurrogate(name.charAt(name.length()-1))) name=name.substring(0,name.length()-1);
        while (name.startsWith(".")) name=name.substring(1);
        return name.trim().isEmpty() ? "download" : name;
    }
}
