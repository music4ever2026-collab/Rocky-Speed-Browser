package de.firetvstick2k2.rockyspeedbrowser;
import org.junit.Test;
import static org.junit.Assert.*;
public class PrivateSessionStateTest {
 @Test public void requiresInitialCleanup(){PrivateSessionState s=new PrivateSessionState();assertFalse(s.canBrowse());assertTrue(s.beforeDone());assertTrue(s.canBrowse());}
 @Test public void closeDuringPreparationNeverOpens(){PrivateSessionState s=new PrivateSessionState();assertFalse(s.requestClose());assertFalse(s.beforeDone());assertFalse(s.canBrowse());assertTrue(s.closed());}
 @Test public void openCloseClearsExactlyOnce(){PrivateSessionState s=new PrivateSessionState();s.beforeDone();assertTrue(s.requestClose());assertFalse(s.canBrowse());assertFalse(s.requestClose());assertFalse(s.beforeDone());s.afterDone();assertTrue(s.closed());assertFalse(s.requestClose());}
 @Test public void failedInitializationStaysClosed(){PrivateSessionState s=new PrivateSessionState();s.fail();assertTrue(s.closed());assertFalse(s.beforeDone());assertFalse(s.canBrowse());}
}
