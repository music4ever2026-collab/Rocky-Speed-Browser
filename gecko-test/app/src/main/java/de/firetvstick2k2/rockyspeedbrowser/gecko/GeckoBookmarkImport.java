package de.firetvstick2k2.rockyspeedbrowser.gecko;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

/** Inert, bounded Netscape-bookmark export reader. No HTML rendering, scripts, or network. */
final class GeckoBookmarkImport {
    static final int MAX_BYTES=2_000_000, MAX_LINKS=512, MAX_ELEMENTS=12000;
    private static final Pattern HEADER=Pattern.compile("(?is)^\\uFEFF?\\s*<!DOCTYPE\\s+NETSCAPE-Bookmark-file-1\\s*>");
    private static final Pattern ENTITY=Pattern.compile("&(#x[0-9a-fA-F]{1,6}|#[0-9]{1,7}|amp|lt|gt|quot|apos|nbsp);");
    static final class Link {
        final String url,title,folder;
        Link(String u,String t,String f){url=u;title=t;folder=f;}
    }
    static final class Parsed {
        final List<String> folders;final List<Link> links;final int excluded;
        Parsed(List<String> f,List<Link> l,int e){
            folders=Collections.unmodifiableList(new ArrayList<>(f));
            links=Collections.unmodifiableList(new ArrayList<>(l));excluded=e;
        }
    }
    static final class Merge {
        final List<String> folders;final List<Link> links;final int duplicates,excluded;
        Merge(List<String> f,List<Link> l,int d,int e){folders=f;links=l;duplicates=d;excluded=e;}
        boolean hasChanges(){return !folders.isEmpty()||!links.isEmpty();}
    }
    static Parsed read(InputStream input) throws IOException {
        if(input==null)throw new IOException("Keine Datei");
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] buffer=new byte[8192];
        for(int n;(n=input.read(buffer))!=-1;){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            if(n==0){int one=input.read();if(one==-1)break;if(out.size()>=MAX_BYTES)throw invalid();out.write(one);continue;}
            if(n>MAX_BYTES-out.size())throw invalid();out.write(buffer,0,n);
        }
        // Reject malformed encoding instead of silently corrupting folder/URL names.
        String html=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(out.toByteArray())).toString();
        return parse(html);
    }
    private static IllegalArgumentException invalid(){return new IllegalArgumentException("Ungültiger oder zu großer Lesezeichenexport");}
    private static String decode(String s){
        Matcher m=ENTITY.matcher(s);StringBuffer out=new StringBuffer();
        while(m.find()){
            String e=m.group(1),value;
            switch(e){
                case "amp":value="&";break;case "lt":value="<";break;case "gt":value=">";break;
                case "quot":value="\"";break;case "apos":value="'";break;case "nbsp":value=" ";break;
                default:
                    int cp=e.startsWith("#x")?Integer.parseInt(e.substring(2),16):Integer.parseInt(e.substring(1));
                    value=Character.isValidCodePoint(cp)&&cp!=0&&(cp<0xd800||cp>0xdfff)?new String(Character.toChars(cp)):"\ufffd";
            }
            m.appendReplacement(out,Matcher.quoteReplacement(value));
        }
        m.appendTail(out);return out.toString();
    }
    private static String label(String s){return decode(s).replaceAll("[\\p{Z}\\s]+"," ").trim();}
    private static int tagEnd(String html,int start){
        char quote=0;
        for(int i=start;i<html.length();i++){
            char c=html.charAt(i);
            if(quote!=0){if(c==quote)quote=0;}
            else if(c=='"'||c=='\'')quote=c;
            else if(c=='>')return i;
            else if(c=='<')throw invalid();
        }
        throw invalid();
    }
    private static boolean nameChar(char c){return Character.isLetterOrDigit(c)||c=='-'||c=='_'||c==':';}
    /** Scan attributes by structure, not by searching inside a quoted ICON value. */
    private static String href(String html,int from,int end){
        String found=null;boolean seen=false;int i=from;
        while(i<end){
            while(i<end&&Character.isWhitespace(html.charAt(i)))i++;
            if(i==end||html.charAt(i)=='/')break;
            int k=i;while(i<end&&nameChar(html.charAt(i)))i++;
            if(k==i){i++;continue;}
            String key=html.substring(k,i);
            while(i<end&&Character.isWhitespace(html.charAt(i)))i++;
            if(i==end||html.charAt(i)!='=')continue;
            i++;while(i<end&&Character.isWhitespace(html.charAt(i)))i++;
            if(i==end)break;
            char q=html.charAt(i);int begin;
            if(q=='"'||q=='\''){begin=++i;while(i<end&&html.charAt(i)!=q)i++;}
            else{begin=i;while(i<end&&!Character.isWhitespace(html.charAt(i)))i++;}
            if(key.equalsIgnoreCase("href")){
                if(seen)return null;seen=true;
                if(i-begin<=4096)found=decode(html.substring(begin,i));
            }
            if((q=='"'||q=='\'')&&i<end)i++;
        }
        return found;
    }
    static Parsed parse(String html){
        if(html==null||html.length()>MAX_BYTES)throw invalid();
        Matcher header=HEADER.matcher(html);if(!header.find())throw invalid();
        List<Link> links=new ArrayList<>();LinkedHashSet<String> folders=new LinkedHashSet<>();
        Deque<String> stack=new ArrayDeque<>();String pending=null,capture=null,url=null;
        StringBuilder title=new StringBuilder();boolean rootSeen=false,rootClosed=false;
        int pos=header.end(),excluded=0,linksSeen=0,elements=0;
        while(pos<html.length()){
            if(Thread.currentThread().isInterrupted())throw invalid();
            int start=html.indexOf('<',pos);
            if(start<0)break;
            if(capture!=null&&title.length()<4096)title.append(html,pos,Math.min(start,pos+4096-title.length()));
            if(html.startsWith("<!--",start)){
                int end=html.indexOf("-->",start+4);if(end<0)throw invalid();pos=end+3;continue;
            }
            int end=tagEnd(html,start+1);pos=end+1;
            if(++elements>MAX_ELEMENTS)throw invalid();
            int k=start+1;boolean close=k<end&&html.charAt(k)=='/';if(close)k++;
            while(k<end&&Character.isWhitespace(html.charAt(k)))k++;
            int n=k;while(k<end&&nameChar(html.charAt(k)))k++;
            if(n==k)continue;
            String tag=html.substring(n,k).toLowerCase(Locale.ROOT);
            if(!close&&Arrays.asList("script","style","iframe","object","template").contains(tag)){
                Pattern terminator=Pattern.compile("(?i)</"+tag+"\\s*>");
                Matcher matcher=terminator.matcher(html);matcher.region(pos,html.length());
                if(!matcher.find())throw invalid();pos=matcher.end();continue;
            }
            if(capture!=null){
                if(close&&tag.equals(capture)){
                    String value=label(title.toString());
                    if(capture.equals("h3")){
                        if(GeckoListPolicy.folderName(value)==null)throw invalid();
                        pending=value;
                    }else{
                        if(++linksSeen>MAX_LINKS)throw invalid();
                        String safe=GeckoListPolicy.bookmarkUri(url);
                        if(safe==null)excluded++;
                        else links.add(new Link(safe,GeckoListPolicy.title(value,safe),stack.peek()));
                    }
                    capture=null;url=null;title.setLength(0);
                }else if(tag.equals("a")||tag.equals("h3")||tag.equals("dl")||tag.equals("dt"))throw invalid();
                continue;
            }
            if(tag.equals("dl")){
                if(close){
                    if(stack.isEmpty()||pending!=null)throw invalid();
                    stack.pop();if(stack.isEmpty())rootClosed=true;
                }else if(stack.isEmpty()){
                    if(rootSeen||pending!=null)throw invalid();
                    rootSeen=true;stack.push("");
                }else{
                    if(rootClosed||pending==null)throw invalid();
                    String path=GeckoListPolicy.join(stack.peek(),pending);
                    if(path==null||stack.size()>GeckoListPolicy.MAX_DEPTH)throw invalid();
                    folders.add(path);if(folders.size()>GeckoListPolicy.MAX_FOLDERS)throw invalid();
                    stack.push(path);pending=null;
                }
            }else if(!close&&(tag.equals("a")||tag.equals("h3"))&&!stack.isEmpty()){
                if(pending!=null)throw invalid();
                capture=tag;title.setLength(0);if(tag.equals("a"))url=href(html,k,end);
            }
        }
        if(!rootSeen||!rootClosed||!stack.isEmpty()||capture!=null||pending!=null)throw invalid();
        return new Parsed(new ArrayList<>(folders),links,excluded);
    }
    /** Preflight entire merge against existing lists. Existing bookmarks are never moved/overwritten. */
    static Merge merge(Parsed source,Collection<String> existingFolders,Collection<String> existingUrls){
        Set<String> allFolders=new HashSet<>(existingFolders),allUrls=new HashSet<>(existingUrls);
        List<String> addedFolders=new ArrayList<>();List<Link> addedLinks=new ArrayList<>();
        int duplicates=0;
        for(String path:source.folders){
            if(!GeckoListPolicy.validFolder(path)||path.isEmpty())throw invalid();
            String parent=GeckoListPolicy.parent(path);if(!parent.isEmpty()&&!allFolders.contains(parent))throw invalid();
            if(allFolders.add(path)){if(allFolders.size()>GeckoListPolicy.MAX_FOLDERS)throw invalid();addedFolders.add(path);}
        }
        for(Link l:source.links){
            if(GeckoListPolicy.bookmarkUri(l.url)==null||(!l.folder.isEmpty()&&!allFolders.contains(l.folder)))throw invalid();
            if(!allUrls.add(l.url)){duplicates++;continue;}
            if(allUrls.size()>GeckoListPolicy.MAX_BOOKMARKS)throw invalid();
            addedLinks.add(new Link(l.url,GeckoListPolicy.title(l.title,l.url),l.folder));
        }
        return new Merge(addedFolders,addedLinks,duplicates,source.excluded);
    }
}
