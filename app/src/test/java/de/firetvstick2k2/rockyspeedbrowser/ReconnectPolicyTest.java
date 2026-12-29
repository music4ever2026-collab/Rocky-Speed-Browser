package de.firetvstick2k2.rockyspeedbrowser;

import org.junit.Test;
import static org.junit.Assert.*;

public class ReconnectPolicyTest {
    private static final String PAGE="https://video.example.org/watch#live";
    @Test public void defaultOffAndTwoBoundedDelays(){
        ReconnectPolicy.State state=new ReconnectPolicy.State();
        assertFalse(state.enabled());assertEquals(-1,state.reserve());
        state.setEnabled(true);
        assertEquals(3000,state.reserve());assertTrue(state.pending());assertEquals(-1,state.reserve());
        assertTrue(state.consume());assertFalse(state.consume());
        assertEquals(10000,state.reserve());assertTrue(state.consume());
        assertEquals(2,state.attempts());assertEquals(-1,state.reserve());
    }
    @Test public void disableAndCancelledTimerCannotFireOrReplenishBudget(){
        ReconnectPolicy.State s=new ReconnectPolicy.State();s.setEnabled(true);s.reserve();
        s.cancel();assertFalse(s.consume());assertEquals(1,s.attempts());
        s.setEnabled(false);assertEquals(-1,s.reserve());s.setEnabled(true);
        assertEquals(10000,s.reserve());s.setEnabled(false);assertFalse(s.consume());
        s.setEnabled(true);assertEquals(-1,s.reserve());
    }
    @Test public void securityBlockCancelsScheduledRetryAndSurvivesToggle(){
        ReconnectPolicy.State s=new ReconnectPolicy.State();s.setEnabled(true);s.reserve();s.block();
        assertTrue(s.blocked());assertFalse(s.pending());assertFalse(s.consume());assertEquals(-1,s.reserve());
        s.setEnabled(false);s.setEnabled(true);assertEquals(-1,s.reserve());
    }
    @Test public void explicitNavigationResetsBudgetButNotOptIn(){
        ReconnectPolicy.State s=new ReconnectPolicy.State();s.setEnabled(true);s.reserve();s.block();
        s.resetForUserNavigation();assertTrue(s.enabled());assertFalse(s.blocked());assertFalse(s.pending());
        assertEquals(0,s.attempts());assertEquals(3000,s.reserve());
        ReconnectPolicy.State another=new ReconnectPolicy.State();assertFalse(another.enabled());assertFalse(another.pending());
    }
    @Test public void matchesOriginalHttpsMainPageWithoutFragment(){
        assertTrue(ReconnectPolicy.eligible(PAGE,"https://VIDEO.example.org:443/watch","GET",true,-6));
        assertTrue(ReconnectPolicy.eligible(PAGE,"https://video.example.org/watch","GET",true,-8));
        for(String url:new String[]{"https://video.example.org/other","http://video.example.org/watch","https://video.example.org:444/watch","https://video.example.org/watch?token=x","https://another.example.org/watch"})assertFalse(url,ReconnectPolicy.eligible(PAGE,url,"GET",true,-8));
    }
    @Test public void ordinaryHttpsMediaRequestsOnly(){
        for(String extension:new String[]{".m3u8",".MPD",".mp4",".webm",".m4s",".m4a",".mp3",".ogg",".aac"}){
            String url="https://cdn.example.org/path/resource"+extension+"?key=sample";
            assertTrue(url,ReconnectPolicy.eligible(PAGE,url,"GET",false,-8));
        }
        for(String url:new String[]{"https://cdn.example.org/code.js","https://cdn.example.org/advert.jpg","https://cdn.example.org/path.ts","https://cdn.example.org/api?name=video.mp4","http://cdn.example.org/video.m3u8","file:///tmp/video.mp4","https://u:p@cdn.example.org/video.mp4"})assertFalse(url,ReconnectPolicy.eligible(PAGE,url,"GET",false,-6));
    }
    @Test public void noRetriesForHttpPostUnknownTlsOrAuthFailures(){
        assertFalse(ReconnectPolicy.eligible("http://example.org/a","http://example.org/a","GET",true,-6));
        for(int error:new int[]{-1,-2,-4,-5,-7,-9,-10,-11,-12,-13,-14,-15,-16,401,403,429})
            assertFalse(ReconnectPolicy.eligible(PAGE,PAGE,"GET",true,error));
        assertFalse(ReconnectPolicy.eligible(PAGE,PAGE,"POST",true,-6));
        assertFalse(ReconnectPolicy.eligible(PAGE,PAGE,null,true,-8));
    }
    @Test public void accessAndPolicyMessagesOnlySuppress(){
        for(int status:new int[]{401,403,407,429,451})assertTrue(ReconnectPolicy.accessError(status));
        assertFalse(ReconnectPolicy.accessError(200));assertFalse(ReconnectPolicy.accessError(503));
        for(String text:new String[]{"Mixed Content: blocked","request blocked by CORS","ERR_CERT_DATE_INVALID","ERR_SSL_PROTOCOL_ERROR","Content Security Policy","403 Forbidden","429 Too Many Requests","ERR_BLOCKED_BY_RESPONSE"})assertTrue(text,ReconnectPolicy.securityConsole(text));
        assertFalse(ReconnectPolicy.securityConsole(null));assertFalse(ReconnectPolicy.securityConsole("CORS applies"));assertFalse(ReconnectPolicy.securityConsole("network timeout"));
    }
}
