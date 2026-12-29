package de.firetvstick2k2.rockyspeedbrowser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import static org.junit.Assert.*;

public class SourceFetcherTest {
    // Android Gradle's unit-test compiler exposes Android's Java API surface,
    // not the desktop-only jdk.httpserver module. Exercise the exact same
    // real loopback GETs using only portable java.net / java.io primitives.
    private interface Handler {
        void request(String path, OutputStream out) throws IOException;
    }
    private static final class Fixture implements AutoCloseable {
        private final ServerSocket listener;
        private final Thread worker;
        private final AtomicReference<Throwable> failure=new AtomicReference<>();

        Fixture(Handler handler) throws IOException {
            listener=new ServerSocket();
            listener.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"),0));
            worker=new Thread(()->{
                try {
                    while(!listener.isClosed()){
                        Socket accepted;
                        try{accepted=listener.accept();}
                        catch(IOException e){if(listener.isClosed())break;throw e;}
                        try(Socket socket=accepted){
                            socket.setSoTimeout(3000);
                            BufferedReader in=new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.US_ASCII));
                            String request=in.readLine();
                            assertNotNull(request);
                            String[] parts=request.split(" ",3);
                            assertEquals(3,parts.length);
                            assertEquals("GET",parts[0]);
                            boolean terminated=false;
                            for(int i=0;i<100;i++){
                                String line=in.readLine();
                                assertNotNull(line);
                                if(line.isEmpty()){terminated=true;break;}
                                String lower=line.toLowerCase(Locale.ROOT);
                                assertFalse("Fixture received a Cookie header",lower.startsWith("cookie:"));
                                assertFalse("Fixture received an Authorization header",lower.startsWith("authorization:"));
                            }
                            assertTrue("Incomplete HTTP headers",terminated);
                            handler.request(parts[1],socket.getOutputStream());
                        }
                    }
                } catch(Throwable e){
                    failure.compareAndSet(null,e);
                }
            },"source-test-loopback");
            worker.setDaemon(true);
            worker.start();
        }

        String url(String path){return "http://127.0.0.1:"+listener.getLocalPort()+path;}

        @Override public void close() throws IOException {
            listener.close();
            try{worker.join(4000);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException("Fixture retirement interrupted",e);}
            assertFalse("Loopback fixture did not retire",worker.isAlive());
            Throwable cause=failure.get();
            if(cause!=null)throw new AssertionError("Loopback fixture failed",cause);
        }
    }

    private static void respond(OutputStream out,int status,String mime,String extra,byte[] body) throws IOException {
        String reason=status==200?"OK":status==302?"Found":"Not Found";
        String headers="HTTP/1.1 "+status+" "+reason+"\r\nContent-Type: "+mime+
                "\r\nContent-Length: "+body.length+"\r\nConnection: close\r\n"+extra+"\r\n";
        out.write(headers.getBytes(StandardCharsets.US_ASCII));
        out.write(body);
        out.flush();
    }

    @Test public void rawHtmlAndEncoding() throws Exception {
        try(Fixture server=new Fixture((path,out)->{
            assertEquals("/source",path);
            respond(out,200,"text/html; charset=UTF-8","","<p>Grüße</p>".getBytes(StandardCharsets.UTF_8));
        })){
            SourceFetcher.Result r=SourceFetcher.fetch(server.url("/source"));
            assertEquals("<p>Grüße</p>",r.text);
            assertFalse(r.truncated);
        }
    }

    @Test public void noRedirectAndNoMediaBody() throws Exception {
        AtomicInteger reached=new AtomicInteger();
        try(Fixture server=new Fixture((path,out)->{
            switch(path){
                case "/redirect":respond(out,302,"text/plain","Location: /target\r\n",new byte[0]);break;
                case "/target":reached.incrementAndGet();respond(out,200,"text/plain","","target".getBytes(StandardCharsets.UTF_8));break;
                case "/video":respond(out,200,"video/mp4","",new byte[]{1,2,3,4});break;
                default:throw new AssertionError("Unexpected path "+path);
            }
        })){
            assertTrue(SourceFetcher.fetch(server.url("/redirect")).detail.contains("302"));
            assertEquals(0,reached.get());
            assertEquals("Kein Text-/HTML-Inhalt.",SourceFetcher.fetch(server.url("/video")).text);
        }
    }

    @Test public void boundedResponse() throws Exception {
        byte[] body=new byte[BrowserPolicy.MAX_SOURCE_BYTES+8192];
        Arrays.fill(body,(byte)'x');
        try(Fixture server=new Fixture((path,out)->{
            assertEquals("/",path);
            // The production reader is intentionally allowed to disconnect
            // before the oversized response has been sent completely.
            try{respond(out,200,"text/plain; charset=UTF-8","",body);}
            catch(IOException expectedEarlyClose){/* bounded client closed */}
        })){
            SourceFetcher.Result r=SourceFetcher.fetch(server.url("/"));
            assertTrue(r.truncated);
            assertEquals(BrowserPolicy.MAX_SOURCE_BYTES,r.text.length());
        }
    }
}
