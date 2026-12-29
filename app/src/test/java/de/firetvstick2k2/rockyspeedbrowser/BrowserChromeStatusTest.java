package de.firetvstick2k2.rockyspeedbrowser;

import org.junit.Test;
import static org.junit.Assert.*;

public class BrowserChromeStatusTest {
    @Test public void routineMessagesDoNotUseExtraScreenSpace() {
        for (String message : new String[]{"Bereit","HTTPS","Lädt …"}) {
            BrowserChromeStatus status = BrowserChromeStatus.of(message,false,false);
            assertEquals(message,status.text); assertFalse(status.warning); assertFalse(status.visible);
        }
    }

    @Test public void httpIsVisibleDuringLoadAndAfterwards() {
        for (String message : new String[]{"Lädt …","HTTP · unverschlüsselt","Seite nicht vollständig geladen","Quelltext wird separat abgerufen …"}) {
            BrowserChromeStatus status = BrowserChromeStatus.of(message,false,true);
            assertTrue(status.warning); assertTrue(status.visible);
            assertTrue(status.text.startsWith("HTTP · unverschlüsselt"));
            assertEquals(1,status.text.split("HTTP · unverschlüsselt",-1).length-1);
        }
    }

    @Test public void securityAndNetworkErrorsRemainVisible() {
        for (String message : new String[]{"Zertifikatfehler: Verbindung blockiert.","Seite konnte nicht geladen werden (-2).","HTTP 404","Seite nicht vollständig geladen","HTTPS"}) {
            BrowserChromeStatus status = BrowserChromeStatus.of(message,true,false);
            assertTrue(status.warning); assertTrue(status.visible); assertEquals(message,status.text);
        }
    }

    @Test public void sourceProgressRemainsVisible() {
        BrowserChromeStatus status = BrowserChromeStatus.of("Quelltext wird separat abgerufen …",false,false);
        assertFalse(status.warning); assertTrue(status.visible);
    }
    @Test public void compatibilityNoticeStaysVisibleEvenOnOrdinaryHttps() {
        BrowserChromeStatus info=BrowserChromeStatus.of("HTTPS",false,false,true);
        assertTrue(info.visible);assertTrue(info.warning);
        assertTrue(info.text.contains("HTTP-Medienkompatibilität EIN"));
        assertTrue(info.text.contains("unverschlüsselte Inhalte möglich"));
        BrowserChromeStatus error=BrowserChromeStatus.of("Zertifikatfehler: Verbindung blockiert.",true,false,true);
        assertTrue(error.warning);assertTrue(error.visible);assertTrue(error.text.contains("Zertifikatfehler"));
        assertFalse(BrowserChromeStatus.of("HTTPS",false,false,false).visible);
    }
}
