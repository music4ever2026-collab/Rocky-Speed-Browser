package de.firetvstick2k2.rockyspeedbrowser;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Bounded, local history-only matching. No network lookup or speculative navigation. */
final class AddressSuggestions {
    static final int MAX_RESULTS=6;
    private AddressSuggestions(){}
    static String query(String input){
        if(input==null)return "";
        if(input.length()>256||input.chars().anyMatch(c->c<32||c==127))return "";
        String value=input.trim();
        return value.toLowerCase(Locale.ROOT);
    }
    static List<BrowserStore.Entry> find(String input,List<BrowserStore.Entry> history){
        String q=query(input);
        List<BrowserStore.Entry> result=new ArrayList<>();
        if(q.isEmpty())return result;
        List<List<BrowserStore.Entry>> ranks=new ArrayList<>();
        for(int i=0;i<5;i++)ranks.add(new ArrayList<>());
        Set<String> seen=new HashSet<>();
        for(int i=0;i<Math.min(200,history.size());i++){
            BrowserStore.Entry e=history.get(i);
            if(e==null||!seen.add(e.url))continue;
            URI uri=BrowserPolicy.webUri(e.url);if(uri==null)continue;
            String host=uri.getRawAuthority().toLowerCase(Locale.ROOT);
            String path=uri.getRawPath()==null?"":uri.getRawPath().toLowerCase(Locale.ROOT);
            String shortHost=host.startsWith("www.")?host.substring(4):host;
            String noQuery=host+path, shortAddress=shortHost+path;
            String scheme=uri.getScheme().toLowerCase(Locale.ROOT)+"://"+noQuery;
            String title=caption(e).toLowerCase(Locale.ROOT);
            int rank=host.startsWith(q)||shortHost.startsWith(q)?0:
                     noQuery.startsWith(q)||shortAddress.startsWith(q)||scheme.startsWith(q)?1:
                     title.startsWith(q)?2:
                     noQuery.contains(q)||shortAddress.contains(q)?3:
                     title.contains(q)?4:-1;
            if(rank>=0)ranks.get(rank).add(e);
        }
        for(List<BrowserStore.Entry> group:ranks)for(BrowserStore.Entry item:group){
            if(result.size()>=MAX_RESULTS)return result;
            result.add(item);
        }
        return result;
    }
    static String visibleAddress(String url){
        URI uri=BrowserPolicy.webUri(url);
        if(uri==null)return "";
        String path=uri.getRawPath()==null?"":uri.getRawPath();
        String address=(BrowserPolicy.isHttp(url)?"http://":"")+uri.getRawAuthority()+path;
        // The exact stored URI is used only on explicit selection; omit potentially sensitive query/fragment from display.
        return address+(uri.getRawQuery()!=null||uri.getRawFragment()!=null?" …":"");
    }
    static String caption(BrowserStore.Entry entry){
        String t=entry.title.replaceAll("[\\p{Cc}\\p{Cf}]", " ").trim();
        if(t.isEmpty()||t.equals(entry.url)||BrowserPolicy.webUri(t)!=null)return visibleAddress(entry.url);
        return t;
    }
}
