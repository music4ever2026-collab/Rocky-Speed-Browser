package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import static org.junit.Assert.*;

public class GeckoConnectionStatusTest {
    private static final String SITE="https://example.org";
    @Test public void verificationRequiresSameSecureOrigin(){
        assertEquals(GeckoConnectionStatus.VERIFIED,GeckoConnectionStatus.fromReport(SITE,SITE,true,false,false));
        assertEquals(GeckoConnectionStatus.NOT_SECURE,GeckoConnectionStatus.fromReport(SITE,SITE,false,false,false));
    }
    @Test public void viewerOrMissingOriginCannotVerify(){
        assertEquals(GeckoConnectionStatus.ORIGIN_NOT_MATCHED,GeckoConnectionStatus.fromReport(SITE,"",true,false,false));
        assertEquals(GeckoConnectionStatus.ORIGIN_NOT_MATCHED,GeckoConnectionStatus.fromReport(SITE,"resource://pdf.js",true,false,false));
        assertEquals(GeckoConnectionStatus.ORIGIN_NOT_MATCHED,GeckoConnectionStatus.fromReport(SITE,"https://other.example",true,false,false));
        assertEquals(GeckoConnectionStatus.ORIGIN_NOT_MATCHED,GeckoConnectionStatus.fromReport("","",true,false,false));
    }
    @Test public void mixedOrExceptionNeverVerifies(){
        assertEquals(GeckoConnectionStatus.EXCEPTION,GeckoConnectionStatus.fromReport(SITE,SITE,true,true,false));
        assertEquals(GeckoConnectionStatus.MIXED_CONTENT,GeckoConnectionStatus.fromReport(SITE,SITE,true,false,true));
    }
    @Test public void criticalWarningsStayVisible(){
        assertTrue(GeckoConnectionStatus.EXCEPTION.requiresVisibleWarning(""));
        assertTrue(GeckoConnectionStatus.MIXED_CONTENT.requiresVisibleWarning(""));
        assertTrue(GeckoConnectionStatus.NOT_REPORTED.requiresVisibleWarning("Sicherheitsfehler – Seite blockiert"));
        assertTrue(GeckoConnectionStatus.NOT_REPORTED.requiresVisibleWarning("HTTPS nicht verfügbar – HTTP blockiert"));
        assertTrue(GeckoConnectionStatus.NOT_REPORTED.requiresVisibleWarning("Navigation blockiert: nur HTTPS"));
        assertFalse(GeckoConnectionStatus.NOT_REPORTED.requiresVisibleWarning(""));
        assertFalse(GeckoConnectionStatus.ORIGIN_NOT_MATCHED.requiresVisibleWarning("Seite nicht vollständig geladen"));
        assertFalse(GeckoConnectionStatus.NOT_SECURE.requiresVisibleWarning("Unbekannter Ladefehler (17)"));
    }
    @Test public void missingIsDistinctFromNegativeReport(){
        assertNotEquals(GeckoConnectionStatus.NOT_REPORTED.unverifiedLabel(),GeckoConnectionStatus.NOT_SECURE.unverifiedLabel());
        assertNotEquals(GeckoConnectionStatus.ORIGIN_NOT_MATCHED.unverifiedLabel(),GeckoConnectionStatus.NOT_SECURE.unverifiedLabel());
        assertNotEquals("TLS bestätigt",GeckoConnectionStatus.VERIFIED.unverifiedLabel());
    }
}
