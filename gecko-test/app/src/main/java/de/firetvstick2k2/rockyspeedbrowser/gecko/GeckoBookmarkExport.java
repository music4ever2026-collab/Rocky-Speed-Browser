package de.firetvstick2k2.rockyspeedbrowser.gecko;

import java.nio.charset.StandardCharsets;
import java.util.*;

/** Inert Netscape bookmark export, bounded for re-import. No scripts, credentials or browse history. */
final class GeckoBookmarkExport {
    private GeckoBookmarkExport(){}
    static byte[] encode(List<String> folders,List<GeckoBookmarkImport.Link> links){
        if(folders.size()>GeckoListPolicy.MAX_FOLDERS||links.size()>GeckoListPolicy.MAX_BOOKMARKS)throw new IllegalArgumentException("limits");
        Set<String> paths=new HashSet<>(folders),urls=new HashSet<>();
        if(paths.size()!=folders.size())throw new IllegalArgumentException("duplicate folders");
        for(String p:folders)if(!GeckoListPolicy.validFolder(p)||p.isEmpty()||!GeckoListPolicy.parent(p).isEmpty()&&!paths.contains(GeckoListPolicy.parent(p)))throw new IllegalArgumentException("folder");
        Map<String,List<GeckoBookmarkImport.Link>> entries=new HashMap<>();
        for(GeckoBookmarkImport.Link e:links){
            if(e==null||GeckoListPolicy.bookmarkUri(e.url)==null||e.folder==null||!e.folder.isEmpty()&&!paths.contains(e.folder)||!urls.add(e.url))throw new IllegalArgumentException("link");
            entries.computeIfAbsent(e.folder,k->new ArrayList<>()).add(e);
        }
        StringBuilder out=new StringBuilder("<!DOCTYPE NETSCAPE-Bookmark-file-1>\n<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">\n<TITLE>Rocky Gecko Lesezeichen</TITLE>\n<H1>Rocky Gecko Lesezeichen</H1>\n<DL><p>\n");
        append(out,"",folders,entries);
        out.append("</DL><p>\n");
        byte[] bytes=out.toString().getBytes(StandardCharsets.UTF_8);
        if(bytes.length>GeckoBookmarkImport.MAX_BYTES)throw new IllegalArgumentException("size");
        return bytes;
    }
    private static void append(StringBuilder out,String folder,List<String> paths,Map<String,List<GeckoBookmarkImport.Link>> entries){
        for(String child:GeckoListPolicy.children(folder,paths)){
            out.append("<DT><H3>").append(escape(GeckoListPolicy.leaf(child))).append("</H3>\n<DL><p>\n");
            append(out,child,paths,entries);out.append("</DL><p>\n");
        }
        for(GeckoBookmarkImport.Link link:entries.getOrDefault(folder,Collections.emptyList())){
            out.append("<DT><A HREF=\"").append(escape(link.url)).append("\">").append(escape(GeckoListPolicy.title(link.title,link.url))).append("</A>\n");
            if(out.length()>GeckoBookmarkImport.MAX_BYTES)throw new IllegalArgumentException("size");
        }
    }
    private static String escape(String text){
        return text.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&#39;");
    }
}
