package de.firetvstick2k2.rockyspeedbrowser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Bounded URL/title/order and explicit desktop preference only, never WebView state, cookies, POST data or security exceptions. */
final class BrowserSession {
    static final class Page {
        final String url, title;
        final boolean desktop;
        Page(String url, String title) {this(url,title,false);}
        Page(String url, String title, boolean desktop) {
            this.desktop=desktop;
            this.url=BrowserPolicy.webUri(url)==null?"":url;
            this.title=this.url.isEmpty()?"Neuer Tab":boundedTitle(title);
        }
        private static String boundedTitle(String title) {
            if(title==null||title.isEmpty())return "Tab";
            int end=Math.min(title.length(),160);
            if(end>0&&Character.isHighSurrogate(title.charAt(end-1)))end--;
            return title.substring(0,end);
        }
        @Override public boolean equals(Object other) {
            if(!(other instanceof Page))return false;
            Page p=(Page)other;return url.equals(p.url)&&title.equals(p.title)&&desktop==p.desktop;
        }
        @Override public int hashCode(){return Objects.hash(url,title,desktop);}
    }
    final List<Page> pages;
    final int selected;
    BrowserSession(List<Page> input,int selected) {
        List<Page> safe=new ArrayList<>();
        if(input!=null)for(Page p:input){
            if(safe.size()>=BrowserPolicy.MAX_TABS)break;
            safe.add(p==null?new Page("",""):p);
        }
        pages=Collections.unmodifiableList(safe);
        this.selected=safe.isEmpty()?-1:Math.max(0,Math.min(selected,safe.size()-1));
    }
    static String homeInput(String text){
        if(text==null)return null;String value=text.trim();
        if(BrowserPolicy.webUri(value)!=null)return value;
        if(value.isEmpty()||value.contains("://")||value.startsWith("//"))return null;
        String candidate="https://"+value;
        return BrowserPolicy.webUri(candidate)==null?null:candidate;
    }
    @Override public boolean equals(Object other) {
        if(!(other instanceof BrowserSession))return false;
        BrowserSession s=(BrowserSession)other;return selected==s.selected&&pages.equals(s.pages);
    }
    @Override public int hashCode(){return Objects.hash(pages,selected);}
}
