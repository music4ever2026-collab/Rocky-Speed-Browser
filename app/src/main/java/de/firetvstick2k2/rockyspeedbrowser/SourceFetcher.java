package de.firetvstick2k2.rockyspeedbrowser;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Explicit new GET only; does not inject a bridge or copy WebView credentials. */
final class SourceFetcher {
    static final class Result {
        final String text,detail; final boolean truncated;
        Result(String text,String detail,boolean truncated){this.text=text;this.detail=detail;this.truncated=truncated;}
    }
    static Result fetch(String address) throws Exception {
        URI uri=BrowserPolicy.webUri(address);
        if(uri==null) throw new IllegalArgumentException("Nur HTTP(S) wird unterstützt.");
        // Fragments are not sent to servers.
        HttpURLConnection conn=(HttpURLConnection)uri.toURL().openConnection();
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(8000);
        conn.setInstanceFollowRedirects(false);
        conn.setUseCaches(false);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Accept","text/html, application/xhtml+xml, text/plain, application/json, application/xml");
        conn.setRequestProperty("Accept-Encoding","identity");
        try {
            int status=conn.getResponseCode();
            String type=conn.getContentType();
            String detail="HTTP "+status+" · "+(type==null?"Unbekannter Inhaltstyp":type.substring(0,Math.min(type.length(),120)));
            if(status<200||status>=300) return new Result("Antwort nicht erneut verfolgt: "+status, detail,false);
            if(!BrowserPolicy.isTextContent(type)) return new Result("Kein Text-/HTML-Inhalt.",detail,false);
            String encoding=conn.getContentEncoding();
            if(encoding!=null&&!encoding.equalsIgnoreCase("identity"))
                return new Result("Server liefert eine komprimierte Antwort; kein verlässlicher Textauszug.",detail,false);
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            boolean truncated=false;
            long deadline=System.nanoTime()+15_000_000_000L;
            try(InputStream in=conn.getInputStream()){
                byte[] buffer=new byte[8192];
                while(out.size()<BrowserPolicy.MAX_SOURCE_BYTES){
                    if(Thread.currentThread().isInterrupted()||System.nanoTime()>deadline) throw new java.io.InterruptedIOException("Zeitlimit");
                    int read=in.read(buffer,0,Math.min(buffer.length,BrowserPolicy.MAX_SOURCE_BYTES-out.size()));
                    if(read<0)break;
                    if(read>0)out.write(buffer,0,read);
                }
                if(out.size()==BrowserPolicy.MAX_SOURCE_BYTES)truncated=true;
            }
            Charset charset=StandardCharsets.UTF_8;
            for(String part:type.split(";")){
                String p=part.trim();
                if(p.toLowerCase(Locale.ROOT).startsWith("charset=")){
                    try{charset=Charset.forName(p.substring(8).replace("\"","").trim());}catch(Exception ignored){}
                }
            }
            return new Result(new String(out.toByteArray(),charset),detail,truncated);
        } finally {conn.disconnect();}
    }
}
