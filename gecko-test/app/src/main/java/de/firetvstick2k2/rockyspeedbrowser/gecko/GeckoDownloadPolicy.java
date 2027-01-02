package de.firetvstick2k2.rockyspeedbrowser.gecko;

import java.net.URI;
import java.net.URLDecoder;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Only verified HTTPS response streams, no refetch, no cookie/header persistence. */
final class GeckoDownloadPolicy {
    static final long HARD_LIMIT=4L*1024*1024*1024;
    static final String APK_MIME="application/vnd.android.package-archive";
    private static final Pattern NAME_STAR=Pattern.compile("(?i)(?:^|;)\\s*filename\\*\\s*=\\s*UTF-8''([^;]+)");
    private static final Pattern NAME=Pattern.compile("(?i)(?:^|;)\\s*filename\\s*=\\s*(?:\"([^\"]*)\"|([^;]+))");
    private GeckoDownloadPolicy(){}
    static boolean accepts(String uri,boolean secure,int status){return secure&&status==200&&NavigationPolicy.https(uri)!=null;}
    static String header(Map<String,String> headers,String key){
        if(headers==null)return "";for(Map.Entry<String,String> e:headers.entrySet())if(e.getKey()!=null&&e.getKey().equalsIgnoreCase(key))return e.getValue()==null?"":e.getValue();
        return "";
    }
    static long contentLength(Map<String,String> headers){
        String encoding=header(headers,"Content-Encoding").trim();
        if(!encoding.isEmpty()&&!encoding.equalsIgnoreCase("identity"))return -1;
        String raw=header(headers,"Content-Length").trim();if(!raw.matches("[0-9]{1,19}"))return -1;
        try{return Long.parseLong(raw);}catch(NumberFormatException e){return -1;}
    }
    static String safeName(String input){
        if(input==null||input.length()>1024)return null;
        String n=input.trim();
        // Reject path components rather than letting an untrusted header select a destination.
        if(n.isEmpty()||n.contains("/")||n.contains("\\")||n.equals(".")||n.equals("..")||n.codePoints().anyMatch(c->Character.isISOControl(c)||Character.getType(c)==Character.FORMAT))return null;
        n=n.replaceAll("[<>:\"|?*]","_").replaceAll("^[. ]+|[. ]+$","");
        if(n.isEmpty())return null;
        if(n.length()>120){int dot=n.lastIndexOf('.');String ext=dot>0&&n.length()-dot<=15?n.substring(dot):"";n=n.substring(0,120-ext.length())+ext;}
        return n;
    }
    static String fileName(String uri,String disposition,String mime){
        String n=null;
        if(disposition!=null&&disposition.length()<4096){
            Matcher star=NAME_STAR.matcher(disposition);
            if(star.find())try{n=safeName(URLDecoder.decode(star.group(1).trim().replace("+","%2B"),"UTF-8"));}catch(Exception ignored){}
            if(n==null){Matcher m=NAME.matcher(disposition);if(m.find())n=safeName(m.group(1)!=null?m.group(1):m.group(2));}
        }
        if(n==null){URI u=NavigationPolicy.https(uri);if(u!=null){String path=u.getPath();if(path!=null&&!path.isEmpty())n=safeName(path.substring(path.lastIndexOf('/')+1));}}
        if(n==null)n="Download";
        if(!n.contains(".")){
            String m=mime==null?"":mime.toLowerCase(Locale.ROOT);
            if(m.startsWith("application/vnd.android.package-archive"))n+=".apk";
            else if(m.startsWith("application/zip"))n+=".zip";
            else if(m.startsWith("application/pdf"))n+=".pdf";
            else n+=".bin";
        }
        return n;
    }
    static boolean isApk(String name,String mime){
        return name!=null&&name.toLowerCase(Locale.ROOT).endsWith(".apk")
            ||mime!=null&&APK_MIME.equalsIgnoreCase(mime.split(";",2)[0].trim());
    }
    static boolean apkReady(long fileBytes,long recordedBytes,boolean pending,boolean owner){
        return owner&&!pending&&fileBytes>0&&fileBytes==recordedBytes&&complete(fileBytes,-1);
    }
    static String mime(String type,String name){
        String m=type==null?"":type.split(";",2)[0].trim().toLowerCase(Locale.ROOT);
        String n=name.toLowerCase(Locale.ROOT);
        if(n.endsWith(".apk"))return APK_MIME;
        if(n.endsWith(".zip"))return "application/zip";
        if(!m.matches("[a-z0-9!#$&^_.+-]{1,64}/[a-z0-9!#$&^_.+-]{1,96}"))return "application/octet-stream";
        return m;
    }
    static boolean complete(long actual,long expected){return actual>=0&&actual<=HARD_LIMIT&&(expected<0||actual==expected);}
    static boolean removable(String state,boolean outstanding){return !outstanding&&("COMPLETE".equals(state)||"FAILED".equals(state)||"CANCELLED".equals(state));}
    // Only classify known Gecko/Java errors; never display exception messages, URLs or server headers.
    static String failureReason(Exception error,String phase){
        if(error instanceof java.io.InterruptedIOException||error instanceof java.io.IOException&&"Timed out".equals(error.getMessage()))return "Zeitüberschreitung oder Unterbrechung";
        return phase;
    }
    static String bytes(long value){
        if(value<0)return "Größe unbekannt";
        return String.format(Locale.GERMANY,"%.1f MB",value/1_000_000.0);
    }
    static String progress(long bytes,long total){
        if(total>0)return Math.min(100,(int)(100.0*bytes/total))+" % · "+bytes(bytes)+" / "+bytes(total);
        return bytes(bytes)+" · Gesamtgröße unbekannt";
    }
}
