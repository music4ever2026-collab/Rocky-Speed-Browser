package de.firetvstick2k2.rockyspeedbrowser.gecko;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.junit.Test;
import static org.junit.Assert.*;
public class GeckoPublicSourceTest {
    @Test public void restrictsTarget(){
        assertTrue(GeckoPublicSource.target("https://example.org/docs/index.html"));
        for(String bad:new String[]{"http://example.org/","https://example.org/login","https://example.org/?token=x","https://example.org/#x","https://127.0.0.1/","https://host.local/","https://example.org:8443/","https://user@example.org/","about:blank",null})
            assertFalse(bad,GeckoPublicSource.target(bad));
    }
    @Test public void requiresExactPublicHtmlResponse(){
        String u="https://example.org/";
        assertTrue(GeckoPublicSource.accepts(u,u,true,200,false,"text/html; charset=UTF-8"));
        assertTrue(GeckoPublicSource.accepts(u,u,true,200,false,"application/xhtml+xml"));
        assertFalse(GeckoPublicSource.accepts(u,u,false,200,false,"text/html"));
        assertFalse(GeckoPublicSource.accepts(u,u,true,302,true,"text/html"));
        assertFalse(GeckoPublicSource.accepts(u,u,true,200,false,"video/mp4"));
        assertFalse(GeckoPublicSource.accepts(u,u+"other",true,200,false,"text/html"));
        assertFalse(GeckoPublicSource.accepts(u,u,true,403,false,"text/html"));
    }
    @Test public void preservesInertTextAndSearch()throws Exception{
        String raw="<script>ignored()</script> Grüne Blume";
        GeckoPublicSource.Result r=GeckoPublicSource.read(new ByteArrayInputStream(raw.getBytes(StandardCharsets.UTF_8)),"text/html; charset=UTF-8",()->false);
        assertEquals(raw,r.text);assertFalse(r.truncated);
        assertEquals(raw.indexOf("Blume"),GeckoPublicSource.find(r.text,"BLUME",0));
        assertEquals(-1,GeckoPublicSource.find(r.text,"BLUME",raw.length()));
    }
    @Test public void boundsReadAndDistinguishesExactLimit()throws Exception{
        assertTrue(GeckoPublicSource.read(new ByteArrayInputStream(new byte[GeckoPublicSource.LIMIT+20]),"text/html",()->false).truncated);
        assertFalse(GeckoPublicSource.read(new ByteArrayInputStream(new byte[GeckoPublicSource.LIMIT]),"text/html",()->false).truncated);
    }
    @Test public void rejectsCancelledAndNonHtml()throws Exception{
        try{GeckoPublicSource.read(new ByteArrayInputStream(new byte[]{1}),"text/html",()->true);fail();}catch(InterruptedIOException expected){}
        try{GeckoPublicSource.read(new ByteArrayInputStream(new byte[]{1}),"image/jpeg",()->false);fail();}catch(IOException expected){}
    }
    @Test public void exportsPreviouslyDecodedResultAsPlainUtf8()throws Exception{
        GeckoPublicSource.Result r=new GeckoPublicSource.Result("<html>Grüße</html>",false);
        byte[] data=GeckoPublicSource.exportBytes(r);
        assertEquals("Rocky-Quelltext.txt",GeckoPublicSource.exportName(r));
        ByteArrayOutputStream out=new ByteArrayOutputStream();GeckoPublicSource.writeExport(out,data,()->false);
        assertEquals(r.text,new String(out.toByteArray(),StandardCharsets.UTF_8));
    }
    @Test public void truncatedNameAndExportBound(){
        assertEquals("Rocky-Quelltext-Auszug.txt",GeckoPublicSource.exportName(new GeckoPublicSource.Result("text",true)));
        try{GeckoPublicSource.exportBytes(new GeckoPublicSource.Result(new String(new char[GeckoPublicSource.LIMIT+1]),true));fail();}
        catch(IllegalArgumentException expected){}
    }
    @Test public void cancellationDoesNotStartWrite()throws Exception{
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try{GeckoPublicSource.writeExport(out,new byte[]{1,2,3},()->true);fail();}
        catch(InterruptedIOException expected){}
        assertEquals(0,out.size());
    }
}
