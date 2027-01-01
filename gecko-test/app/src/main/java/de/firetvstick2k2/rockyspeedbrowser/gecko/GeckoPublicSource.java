package de.firetvstick2k2.rockyspeedbrowser.gecko;

import java.io.*;
import java.net.URI;
import java.nio.charset.*;
import java.util.Locale;
import java.util.function.BooleanSupplier;

/** One explicitly requested, anonymous public HTML response. No DOM, script, or saved data. */
final class GeckoPublicSource {
    static final int LIMIT=256*1024,PAGE=12000;
    private GeckoPublicSource(){}
    static boolean target(String raw){
        if(!GeckoTabState.safeUri(raw).equals(raw)||GeckoTabState.BLANK.equals(raw))return false;
        URI uri=NavigationPolicy.https(raw);
        if(uri==null||uri.getPort()!=-1&&uri.getPort()!=443)return false;
        String host=uri.getHost().toLowerCase(Locale.ROOT);
        // No IP literals, local names or private-network-specific suffixes.
        if(!host.matches("[a-z0-9.-]+\\.[a-z]{2,63}")||host.endsWith(".local")||host.endsWith(".internal")
            ||host.endsWith(".localhost")||host.endsWith(".lan")||host.endsWith(".home")||host.endsWith(".onion"))return false;
        return true;
    }
    static boolean html(String type){
        String m=type==null?"":type.split(";",2)[0].trim().toLowerCase(Locale.ROOT);
        return "text/html".equals(m)||"application/xhtml+xml".equals(m);
    }
    static boolean accepts(String requested,String actual,boolean tls,int code,boolean redirected,String type){
        return target(requested)&&requested.equals(actual)&&tls&&code==200&&!redirected&&html(type);
    }
    static final class Result {
        final String text;final boolean truncated;
        Result(String text,boolean truncated){this.text=text;this.truncated=truncated;}
    }
    static Result read(InputStream input,String contentType,BooleanSupplier cancelled)throws IOException{
        if(!html(contentType)||input==null)throw new IOException("Not HTML");
        long deadline=System.nanoTime()+15_000_000_000L;
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] buffer=new byte[4096];
        while(out.size()<=LIMIT){
            if(cancelled.getAsBoolean()||Thread.currentThread().isInterrupted()||System.nanoTime()>deadline)
                throw new InterruptedIOException("Cancelled or timed out");
            int count=input.read(buffer,0,Math.min(buffer.length,LIMIT+1-out.size()));
            if(count<0)break;
            if(count==0)throw new IOException("No progress");
            out.write(buffer,0,count);
        }
        if(cancelled.getAsBoolean())throw new InterruptedIOException("Cancelled");
        byte[] bytes=out.toByteArray();
        Charset charset=StandardCharsets.UTF_8;
        for(String part:contentType.split(";")){
            String p=part.trim();
            if(p.toLowerCase(Locale.ROOT).startsWith("charset=")){
                try{charset=Charset.forName(p.substring(8).replace("\"","").trim());}catch(IllegalArgumentException ignored){}
            }
        }
        if(bytes.length==0)throw new IOException("Empty HTML");
        return new Result(new String(bytes,0,Math.min(bytes.length,LIMIT),charset),bytes.length>LIMIT);
    }
    static int find(String text,String query,int start){
        if(query==null||query.isEmpty()||query.length()>128)return -1;
        for(int i=Math.max(0,start);i<=text.length()-query.length();i++)
            if(text.regionMatches(true,i,query,0,query.length()))return i;
        return -1;
    }
}
