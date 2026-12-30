package de.firetvstick2k2.rockyspeedbrowser;
import java.util.*;
import java.util.regex.*;

/** Bounded, inert parser for the Netscape bookmark export format. Never evaluates HTML. */
final class BookmarkFolders {
    static final int MAX_BYTES=2_000_000, MAX_IMPORT=512, MAX_DEPTH=8;
    /** Display only the saved name; never use the full URL as a list caption. */
    static String displayTitle(String title,String url){
        String label=title==null?"":title.trim().replaceAll("\\s+"," ");
        String lower=label.toLowerCase(Locale.ROOT);
        if(!label.isEmpty()&&!label.equals(url)&&!lower.startsWith("http://")&&!lower.startsWith("https://"))return label;
        java.net.URI uri=BrowserPolicy.webUri(url);
        return uri==null?"Lesezeichen":uri.getHost();
    }
    static String name(String raw){
        if(raw==null)return null;String s=raw.trim();
        if(s.isEmpty()||s.length()>64||s.contains("/")||s.chars().anyMatch(c->c<32||c==127))return null;
        return s;
    }
    static boolean validPath(String p){
        if(p==null)return false;if(p.isEmpty())return true;String[] parts=p.split("/",-1);
        if(parts.length>MAX_DEPTH)return false;for(String part:parts)if(!part.equals(name(part)))return false;return true;
    }
    static String join(String parent,String raw){
        String n=name(raw);if(n==null||!validPath(parent))return null;
        String p=parent.isEmpty()?n:parent+"/"+n;return validPath(p)?p:null;
    }
    static List<String> children(String parent,Collection<String> paths){
        String prefix=parent.isEmpty()?"":parent+"/";
        // Keep case-distinct folders separate.
        List<String> exact=new ArrayList<>();for(String p:paths)if(validPath(p)&&p.startsWith(prefix)&&p.length()>prefix.length()){
            String t=p.substring(prefix.length());int i=t.indexOf('/');String child=prefix+(i<0?t:t.substring(0,i));if(!exact.contains(child))exact.add(child);
        }
        exact.sort(String.CASE_INSENSITIVE_ORDER.thenComparing(Comparator.naturalOrder()));return exact;
    }
    static final class Link {
        final String url,title,folder;
        Link(String u,String t,String f){url=u;title=t.length()>160?t.substring(0,160):t;folder=f;}
    }
    private static final Pattern TOKENS=Pattern.compile("(?is)<!--.*?-->|<(script|style)\\b[^>]*>.*?</\\1\\s*>|<(H3|A)\\b((?:\"[^\"]*\"|'[^']*'|[^'\">])*+)>(.*?)</\\2\\s*>|<(/?DL)\\b[^>]*>");
    private static final Pattern HREF=Pattern.compile("(?i)(?:^|\\s)href\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))");
    private static final Pattern ENTITY=Pattern.compile("&(#x[0-9a-fA-F]{1,6}|#[0-9]{1,7}|amp|lt|gt|quot|apos|nbsp);");
    static String decode(String s){
        Matcher m=ENTITY.matcher(s);StringBuffer out=new StringBuffer();
        while(m.find()){String e=m.group(1),value;
            switch(e){case "amp":value="&";break;case "lt":value="<";break;case "gt":value=">";break;case "quot":value="\"";break;case "apos":value="'";break;case "nbsp":value=" ";break;default:
                try{int n=e.startsWith("#x")?Integer.parseInt(e.substring(2),16):Integer.parseInt(e.substring(1));value=Character.isValidCodePoint(n)&&!(n>=0xd800&&n<=0xdfff)?new String(Character.toChars(n)):"";}catch(Exception x){value="";}}
            m.appendReplacement(out,Matcher.quoteReplacement(value));
        }m.appendTail(out);return out.toString();
    }
    static List<Link> parse(String html){
        if(html==null||html.length()>MAX_BYTES||!html.substring(0,Math.min(html.length(),512)).toLowerCase(Locale.ROOT).contains("netscape-bookmark-file-1"))throw new IllegalArgumentException("Kein Lesezeichenexport");
        List<Link> links=new ArrayList<>();Deque<String> stack=new ArrayDeque<>();String pending=null;Matcher m=TOKENS.matcher(html);int tokens=0;
        while(m.find()){
            if(++tokens>10000)throw new IllegalArgumentException("Zu viele Elemente");
            String tag=m.group(2),dl=m.group(5);
            if(dl!=null){
                if(dl.equalsIgnoreCase("DL")){
                    if(stack.size()>=MAX_DEPTH+1)throw new IllegalArgumentException("Zu viele Ordnerebenen");
                    String parent=stack.isEmpty()?"":stack.peek();String path=pending==null?parent:join(parent,pending);
                    if(path==null)throw new IllegalArgumentException("Ungültiger Ordner");stack.push(path);pending=null;
                }else{if(stack.isEmpty())throw new IllegalArgumentException("Ungültige Ordnerstruktur");stack.pop();pending=null;}continue;
            }
            if(tag==null)continue;
            String title=decode(m.group(4).replaceAll("(?s)<[^>]{0,512}>","")).trim().replaceAll("[\\p{Cntrl}]"," ");
            if(tag.equalsIgnoreCase("H3")){String cleaned=title.replace('/','∕');pending=cleaned.length()>64?cleaned.substring(0,64):cleaned;if(name(pending)==null)pending="Ordner";continue;}
            if(stack.isEmpty())continue;
            Matcher href=HREF.matcher(m.group(3));if(!href.find())continue;String url=decode(href.group(1)!=null?href.group(1):href.group(2)!=null?href.group(2):href.group(3));
            if(BrowserPolicy.webUri(url)==null)continue;
            if(links.size()>=MAX_IMPORT)throw new IllegalArgumentException("Mehr als 512 Lesezeichen");
            links.add(new Link(url,title,stack.peek()));
        }
        if(!stack.isEmpty()||links.isEmpty())throw new IllegalArgumentException("Keine vollständigen HTTP(S)-Lesezeichen");
        return links;
    }
}
