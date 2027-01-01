package de.firetvstick2k2.rockyspeedbrowser.gecko;

import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Only small, filtered normal-tab metadata; never serialize Gecko session state. */
final class GeckoTabState {
    static final int MAX_TABS=32,MAX_RESIDENT=8;
    static final String BLANK="about:blank";
    private static final int MAX_SNAPSHOT=MAX_TABS*2052+64;
    private GeckoTabState(){}

    static String safeUri(String raw){
        if(BLANK.equals(raw))return BLANK;
        String checked=GeckoListPolicy.bookmarkUri(raw);
        if(checked==null)return BLANK;
        URI uri=NavigationPolicy.https(checked);
        // Reject encoded, unusual or parameter-like paths as well as query/fragment
        // and known sensitive hosts/paths. This is intentionally more conservative
        // than ordinary in-memory browsing, not a guarantee against opaque path data.
        String path=uri.getRawPath();
        return path!=null&&path.matches("[A-Za-z0-9._~/-]{0,1800}")?checked:BLANK;
    }

    static boolean canCreate(int tabs,int residents){
        return tabs>=0&&tabs<MAX_TABS&&residents>=0&&residents<=tabs&&residents<MAX_RESIDENT;
    }
    static boolean canActivate(int residents,boolean parked){
        return residents>=0&&residents<=MAX_RESIDENT&&(!parked||residents<MAX_RESIDENT);
    }
    static boolean canPark(String page,boolean inactiveIndependent,boolean opened,boolean trusted,boolean busy){
        return inactiveIndependent&&opened&&trusted&&!busy&&page!=null&&page.equals(safeUri(page));
    }

    static final class Page {
        final String uri;
        final boolean desktop;
        Page(String uri,boolean desktop){this.uri=safeUri(uri);this.desktop=desktop;}
    }
    static final class Snapshot {
        final List<Page> pages;
        final int selected;
        Snapshot(List<Page> pages,int selected){
            this.pages=Collections.unmodifiableList(new ArrayList<>(pages));
            this.selected=selected>=0&&selected<pages.size()?selected:0;
        }
    }

    /** Live metadata is filtered before it reaches the persisted codec. */
    static final class LivePage {
        final String uri;
        final boolean desktop,privateMode,popup;
        LivePage(String uri,boolean desktop,boolean privateMode,boolean popup){
            this.uri=uri;this.desktop=desktop;this.privateMode=privateMode;this.popup=popup;
        }
    }
    static Snapshot capture(List<LivePage> live,int selected){
        List<Page> pages=new ArrayList<>();int index=0;
        for(int i=0;i<live.size()&&pages.size()<MAX_TABS;i++){
            LivePage p=live.get(i);
            if(p==null||p.privateMode||p.popup)continue;
            if(i==selected)index=pages.size();
            pages.add(new Page(p.uri,p.desktop));
        }
        return new Snapshot(pages,index);
    }

    static String encode(List<Page> pages,int selected){
        int n=Math.min(MAX_TABS,pages.size());
        StringBuilder text=new StringBuilder("v1\n").append(selected>=0&&selected<n?selected:0);
        for(int i=0;i<n;i++){
            Page page=pages.get(i);
            text.append('\n').append(page!=null&&page.desktop?'D':'M').append('\t')
                    .append(page==null?BLANK:safeUri(page.uri));
        }
        return text.toString();
    }

    static Snapshot decode(String raw){
        List<Page> pages=new ArrayList<>();
        if(raw==null||raw.length()>MAX_SNAPSHOT)return new Snapshot(pages,0);
        String[] rows=raw.split("\n",-1);
        if(rows.length<2||!"v1".equals(rows[0]))return new Snapshot(pages,0);
        int selected=0;
        try{selected=Integer.parseInt(rows[1]);}catch(NumberFormatException ignored){}
        for(int i=2;i<Math.min(rows.length,MAX_TABS+2);i++){
            String row=rows[i];
            if(row.length()<2||row.charAt(1)!='\t'||(row.charAt(0)!='D'&&row.charAt(0)!='M')){
                pages.add(new Page(BLANK,false));continue;
            }
            pages.add(new Page(row.substring(2),row.charAt(0)=='D'));
        }
        return new Snapshot(pages,selected);
    }
}
