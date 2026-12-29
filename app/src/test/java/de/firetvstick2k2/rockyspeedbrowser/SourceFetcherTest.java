package de.firetvstick2k2.rockyspeedbrowser;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import static org.junit.Assert.*;

public class SourceFetcherTest {
    private static void respond(com.sun.net.httpserver.HttpExchange e,int status,String mime,byte[] body) throws java.io.IOException {
        e.getResponseHeaders().set("Content-Type",mime);
        e.sendResponseHeaders(status,body.length);
        try(var out=e.getResponseBody()){out.write(body);}
    }
    @Test public void rawHtmlAndEncoding() throws Exception {
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/source",e->{assertEquals("GET",e.getRequestMethod());assertNull(e.getRequestHeaders().getFirst("Cookie"));respond(e,200,"text/html; charset=UTF-8","<p>Grüße</p>".getBytes(StandardCharsets.UTF_8));});
        server.start();try{
            SourceFetcher.Result r=SourceFetcher.fetch("http://127.0.0.1:"+server.getAddress().getPort()+"/source");
            assertEquals("<p>Grüße</p>",r.text);assertFalse(r.truncated);
        }finally{server.stop(0);}
    }
    @Test public void noRedirectAndNoMediaBody() throws Exception {
        AtomicInteger reached=new AtomicInteger();
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/redirect",e->{e.getResponseHeaders().set("Location","/target");respond(e,302,"text/plain",new byte[0]);});
        server.createContext("/target",e->{reached.incrementAndGet();respond(e,200,"text/plain","target".getBytes(StandardCharsets.UTF_8));});
        server.createContext("/video",e->respond(e,200,"video/mp4",new byte[]{1,2,3,4}));
        server.start();try{
            String prefix="http://127.0.0.1:"+server.getAddress().getPort();
            assertTrue(SourceFetcher.fetch(prefix+"/redirect").detail.contains("302"));assertEquals(0,reached.get());
            assertEquals("Kein Text-/HTML-Inhalt.",SourceFetcher.fetch(prefix+"/video").text);
        }finally{server.stop(0);}
    }
    @Test public void boundedResponse() throws Exception {
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        byte[] body=new byte[BrowserPolicy.MAX_SOURCE_BYTES+8192];java.util.Arrays.fill(body,(byte)'x');
        server.createContext("/",e->{try{respond(e,200,"text/plain; charset=UTF-8",body);}catch(java.io.IOException expectedEarlyClose){e.close();}});
        server.start();try{
            SourceFetcher.Result r=SourceFetcher.fetch("http://127.0.0.1:"+server.getAddress().getPort()+"/");
            assertTrue(r.truncated);assertEquals(BrowserPolicy.MAX_SOURCE_BYTES,r.text.length());
        }finally{server.stop(0);}
    }
}
