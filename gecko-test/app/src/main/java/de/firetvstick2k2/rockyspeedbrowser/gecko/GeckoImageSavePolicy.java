package de.firetvstick2k2.rockyspeedbrowser.gecko;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.net.URI;
import java.util.HashSet;
import java.util.Set;
import java.io.*;

/** Explicit raster-image saves only; never reinterpret an arbitrary response as media. */
final class GeckoImageSavePolicy {
    static final long LIMIT=32L*1024*1024;
    private static final int PREFIX=64;
    private GeckoImageSavePolicy(){}
    static String target(String raw,boolean privateMode){
        if(privateMode||GeckoContextPolicy.openable(raw)==null||raw.length()>2048)return null;
        URI uri=NavigationPolicy.https(raw);
        if(uri==null||uri.getRawFragment()!=null)return null;
        String query=uri.getRawQuery();
        if(query==null)return GeckoContextPolicy.copyable(raw,false);
        // Ordinary public CDN image variants: keep the exact displayed URL, but
        // never replay opaque parameters, signatures, auth tokens or arbitrary values.
        if(!rasterPath(uri)||GeckoContextPolicy.copyable(raw.substring(0,raw.indexOf('?')),false)==null
            ||query.length()>256||query.isEmpty())return null;
        Set<String> seen=new HashSet<>();
        for(String pair:query.split("&",-1)){
            String[] parts=pair.split("=",-1);
            if(parts.length!=2||!seen.add(parts[0])||!variant(parts[0],parts[1]))return null;
        }
        return raw;
    }
    private static boolean rasterPath(URI uri){
        String path=uri.getPath();
        return path!=null&&path.toLowerCase(Locale.ROOT).matches(".*\\.(?:jpe?g|png|gif|webp|avif|bmp|tiff?|ico)");
    }
    static boolean directImage(String raw,boolean privateMode){
        return target(raw,privateMode)!=null&&rasterPath(NavigationPolicy.https(raw));
    }
    static boolean pageReady(boolean loading,String error){
        // Gecko may complete an image document with a generic partial-load result.
        // Its confirmed TLS origin and exact active page are still required by the caller.
        return !loading&&("".equals(error)||"Seite nicht vollständig geladen".equals(error));
    }
    private static boolean variant(String key,String value){
        switch(key){
            case "v":return value.matches("[0-9]{1,14}");
            case "width":case "height":case "w":case "h":
                return value.matches("[0-9]{1,5}");
            case "quality":case "q":return value.matches("[0-9]{1,3}");
            case "dpr":return value.matches("[0-9](?:\\.[0-9]{1,2})?");
            case "crop":return value.matches("center|left|right|top|bottom");
            case "format":return value.matches("jpg|jpeg|png|webp|avif|gif|auto");
            default:return false;
        }
    }
    static String mime(String type){
        String m=type==null?"":type.split(";",2)[0].trim().toLowerCase(Locale.ROOT);
        switch(m){
            case "image/jpg":case "image/jpeg":return "image/jpeg";
            case "image/png":case "image/gif":case "image/webp":case "image/avif":case "image/bmp":case "image/tiff":return m;
            case "image/x-icon":case "image/vnd.microsoft.icon":return "image/x-icon";
            default:return null;
        }
    }
    static boolean accepts(String target,String actual,boolean tls,int status,boolean redirected,long length,String mime){
        return target(target,false)!=null&&target.equals(actual)&&!redirected
            &&GeckoDownloadPolicy.accepts(actual,tls,status)&&mime(mime)!=null
            &&length>=-1&&length<=LIMIT&&length!=0;
    }
    private static String ext(String mime){
        switch(mime){
            case "image/jpeg":return ".jpg";case "image/png":return ".png";case "image/gif":return ".gif";
            case "image/webp":return ".webp";case "image/avif":return ".avif";case "image/bmp":return ".bmp";
            case "image/tiff":return ".tiff";case "image/x-icon":return ".ico";default:throw new IllegalArgumentException();
        }
    }
    static String name(String uri,String disposition,String mime){
        String file=GeckoDownloadPolicy.fileName(uri,disposition,mime),ext=ext(mime);
        int dot=file.lastIndexOf('.');
        String stem=dot>0?file.substring(0,dot):file;
        if(stem.equals("Download")||stem.trim().isEmpty())stem="Bild";
        stem=GeckoDownloadPolicy.safeName(stem);
        if(stem==null)stem="Bild";
        if(stem.length()>120-ext.length())stem=stem.substring(0,120-ext.length());
        return stem+ext;
    }
    private static boolean bytes(byte[] b,int at,int... values){
        if(b==null||at<0||b.length-at<values.length)return false;
        for(int i=0;i<values.length;i++)if((b[at+i]&255)!=values[i])return false;
        return true;
    }
    private static boolean ascii(byte[] b,int at,String s){
        byte[] expected=s.getBytes(StandardCharsets.US_ASCII);
        if(b==null||at<0||b.length-at<expected.length)return false;
        for(int i=0;i<expected.length;i++)if(b[at+i]!=expected[i])return false;
        return true;
    }
    static boolean matches(String mime,byte[] b){
        if(mime==null)return false;
        switch(mime){
            case "image/jpeg":return bytes(b,0,255,216,255);
            case "image/png":return bytes(b,0,137,80,78,71,13,10,26,10);
            case "image/gif":return ascii(b,0,"GIF87a")||ascii(b,0,"GIF89a");
            case "image/webp":return ascii(b,0,"RIFF")&&ascii(b,8,"WEBP");
            case "image/bmp":return ascii(b,0,"BM");
            case "image/tiff":return bytes(b,0,73,73,42,0)||bytes(b,0,77,77,0,42);
            case "image/x-icon":return bytes(b,0,0,0,1,0);
            case "image/avif":
                if(!ascii(b,4,"ftyp"))return false;
                for(int at=8;at+4<=b.length;at+=4){
                    if(at==12)continue; // minor version, not a compatible brand
                    if(ascii(b,at,"avif")||ascii(b,at,"avis"))return true;
                }
                return false;
            default:return false;
        }
    }
    /** Peek no more than 64 bytes on a worker; return all bytes, including the prefix. */
    static InputStream probe(InputStream input,String mime) throws IOException {
        byte[] prefix=new byte[PREFIX];int n=0;
        while(n<prefix.length){
            int count=input.read(prefix,n,prefix.length-n);
            if(count<0)break;
            if(count==0){int one=input.read();if(one<0)break;prefix[n++]=(byte)one;}else n+=count;
        }
        byte[] read=java.util.Arrays.copyOf(prefix,n);
        if(!matches(mime,read))throw new IOException("Not a recognized image");
        return new SequenceInputStream(new ByteArrayInputStream(read),input);
    }
}
