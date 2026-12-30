package de.firetvstick2k2.rockyspeedbrowser;

import java.net.URI;
import java.util.Locale;

/** Present a short tab caption without changing the saved title or navigation address. */
final class TabCaption {
    private static final int MAX_CODE_POINTS=40;
    private TabCaption(){}
    static String shortName(String title,String url){
        String name=title==null?"":title.replaceAll("[\\p{Cntrl}\\s]+"," ").trim();
        URI uri=BrowserPolicy.webUri(url);
        String host=uri==null?"":uri.getHost();
        String lower=name.toLowerCase(Locale.ROOT),hostLower=host.toLowerCase(Locale.ROOT);
        if(name.isEmpty()||name.equals(url)||lower.startsWith("http://")||lower.startsWith("https://")
            ||(!hostLower.isEmpty()&&(lower.startsWith(hostLower+"/")||lower.startsWith(hostLower+"?")||lower.startsWith(hostLower+"#")))){
            name=hostLower.startsWith("www.")?host.substring(4):host;
        }
        // Shorten a branded generic page caption, e.g. "ChatGPT: Chat, Work, Create".
        String brand=hostLower.startsWith("www.")?hostLower.substring(4):hostLower;
        int dot=brand.indexOf('.');if(dot>0)brand=brand.substring(0,dot);
        int colon=name.indexOf(": ");
        if(colon>0&&name.substring(0,colon).equalsIgnoreCase(brand))name=name.substring(0,colon);
        if(name.isEmpty())return "Neuer Tab";
        if(name.codePointCount(0,name.length())>MAX_CODE_POINTS)
            name=name.substring(0,name.offsetByCodePoints(0,MAX_CODE_POINTS-1)).trim()+"…";
        return name;
    }
}
