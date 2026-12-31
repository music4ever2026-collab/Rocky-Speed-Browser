package de.firetvstick2k2.rockyspeedbrowser.gecko;

import java.net.URI;
import java.util.Locale;

/** Display-only labels, never change the stored destination or expose a URL as a row title. */
final class GeckoBookmarkLabel {
    private GeckoBookmarkLabel(){}
    static String display(String title,String url){
        URI uri=NavigationPolicy.https(url);
        String host=uri==null?"":uri.getHost();
        String t=title==null?"":title.trim();
        String lower=t.toLowerCase(Locale.ROOT);
        String domain=host.toLowerCase(Locale.ROOT);
        String naked=domain.startsWith("www.")?domain.substring(4):domain;
        boolean addressLike=lower.matches("^[a-z][a-z0-9+.-]*://.*")||lower.startsWith("www.")
                ||lower.equals(domain)||lower.equals(naked)||lower.equals(GeckoListPolicy.hostLabel(url).toLowerCase(Locale.ROOT))
                ||lower.matches("^[a-z0-9-]+(?:\\.[a-z0-9-]+)+(?::[0-9]+)?(?:/.*)?$");
        if(!t.isEmpty()&&t.length()<=120&&!addressLike&&!lower.equals("tab")&&!lower.equals("neuer tab")
                &&!t.codePoints().anyMatch(c->Character.isISOControl(c)||Character.getType(c)==Character.FORMAT))return t;
        if(domain.isEmpty()||domain.contains(":")||domain.matches("[0-9.]+"))return "Webseite";
        if(domain.equals("github.com")||domain.endsWith(".github.com"))return "GitHub";
        if(domain.equals("gmx.de")||domain.endsWith(".gmx.de")||domain.equals("gmx.net")||domain.endsWith(".gmx.net"))return "GMX";
        if(domain.equals("hbomax.com")||domain.endsWith(".hbomax.com"))return "HBO Max";
        if(domain.equals("uptodown.com")||domain.endsWith(".uptodown.com"))return "Uptodown";
        String[] parts=naked.split("\\.");
        int pos=Math.max(0,parts.length-2);
        if(parts.length>2&&(parts[pos].equals("co")||parts[pos].equals("com")||parts[pos].equals("org"))&&parts[pos+1].length()==2)pos--;
        String name=parts[pos].replace('-',' ').trim();
        if(name.isEmpty()||name.startsWith("xn "))return "Webseite";
        return Character.toUpperCase(name.charAt(0))+name.substring(1);
    }
}
