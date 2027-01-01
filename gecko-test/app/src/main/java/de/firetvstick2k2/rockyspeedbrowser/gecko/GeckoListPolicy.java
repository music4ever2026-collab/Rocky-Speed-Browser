package de.firetvstick2k2.rockyspeedbrowser.gecko;

import java.net.URI;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Local-only metadata: deliberately fail closed for sensitive URLs. History stores origins only. */
final class GeckoListPolicy {
    static final int MAX_BOOKMARKS=512,MAX_FOLDERS=256,MAX_HISTORY=200,MAX_SUGGESTIONS=6,MAX_DEPTH=8;
    private static final Pattern SENSITIVE=Pattern.compile("(^|[/._-])(login|logon|sign-in|signin|signout|logout|auth|oauth|oauth2|sso|idp|identity|account|accounts|password|passwords|passwd|passkey|passkeys|credential|credentials|reset|recovery|callback|token|session|consent|authorize|authorization|verify|verification|2fa|mfa|secure|checkout|payment|payments)([/._-]|$)",Pattern.CASE_INSENSITIVE);
    private GeckoListPolicy(){}
    static String bookmarkUri(String raw){
        URI u=NavigationPolicy.https(raw);
        if(u==null||raw.length()>2048||u.getRawQuery()!=null||u.getRawFragment()!=null)return null;
        String host=u.getHost(),path=u.getPath()==null?"":u.getPath();
        if(SENSITIVE.matcher(host).find()||SENSITIVE.matcher(path).find()||path.contains("%")||badText(path))return null;
        return raw;
    }
    static String historyOrigin(String raw){return bookmarkUri(raw)==null?null:NavigationPolicy.origin(raw);}
    static String hostLabel(String address){
        URI u=NavigationPolicy.https(address);if(u==null)return "Webseite";
        return u.getHost()+(u.getPort()!=-1&&u.getPort()!=443?":"+u.getPort():"");
    }
    private static boolean badText(String s){return s.codePoints().anyMatch(c->Character.isISOControl(c)||Character.getType(c)==Character.FORMAT);}
    static String title(String raw,String url){
        String t=raw==null?"":raw.trim();
        if(t.isEmpty()||t.length()>120||badText(t)||NavigationPolicy.https(t)!=null)return hostLabel(url);
        return t;
    }
    static String folderName(String raw){
        if(raw==null||badText(raw))return null;String t=raw.trim();
        return t.isEmpty()||t.length()>64||t.contains("/")||t.contains("\\")||t.equals(".")||t.equals("..")||badText(t)?null:t;
    }
    static boolean validFolder(String raw){
        if(raw==null)return false;if(raw.isEmpty())return true;String[] parts=raw.split("/",-1);
        if(parts.length>MAX_DEPTH)return false;
        for(String p:parts)if(!p.equals(folderName(p)))return false;
        return true;
    }
    static String parent(String path){int slash=path.lastIndexOf('/');return slash<0?"":path.substring(0,slash);}
    static String leaf(String path){int slash=path.lastIndexOf('/');return slash<0?path:path.substring(slash+1);}
    static String join(String parent,String name){
        String n=folderName(name);if(n==null||!validFolder(parent))return null;
        String p=parent.isEmpty()?n:parent+"/"+n;return validFolder(p)?p:null;
    }
    static List<String> children(String folder,Collection<String> paths){
        List<String> out=new ArrayList<>();
        for(String p:paths)if(validFolder(p)&&!p.isEmpty()&&parent(p).equals(folder)&&!out.contains(p))out.add(p);
        out.sort(String.CASE_INSENSITIVE_ORDER.thenComparing(java.util.Comparator.naturalOrder()));return out;
    }
    static List<String> suggestions(String typed,List<String> history){
        List<String> out=new ArrayList<>(),later=new ArrayList<>();
        if(typed==null||typed.length()>128)return out;
        String q=typed.trim().toLowerCase(Locale.ROOT);
        if(q.startsWith("https://"))q=q.substring(8);
        if(q.isEmpty()||!q.matches("[a-z0-9.\\-]+"))return out;
        for(int i=0;i<Math.min(history.size(),MAX_HISTORY);i++){
            String url=history.get(i);if(url==null||!url.equals(historyOrigin(url)))continue;
            String h=hostLabel(url).toLowerCase(Locale.ROOT),shortHost=h.startsWith("www.")?h.substring(4):h;
            if(h.startsWith(q)||shortHost.startsWith(q)){if(!out.contains(url))out.add(url);}
            else if(h.contains(q)&&!later.contains(url))later.add(url);
        }
        out.addAll(later);return new ArrayList<>(out.subList(0,Math.min(MAX_SUGGESTIONS,out.size())));
    }
}
