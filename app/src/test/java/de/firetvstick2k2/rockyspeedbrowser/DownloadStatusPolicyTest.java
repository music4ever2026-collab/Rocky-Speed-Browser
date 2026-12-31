package de.firetvstick2k2.rockyspeedbrowser;
import android.app.DownloadManager;
import org.junit.Test;
import static org.junit.Assert.*;
public class DownloadStatusPolicyTest {
    @Test public void actualAndroidPauseReasons(){
        assertTrue(DownloadStatusPolicy.label(DownloadManager.STATUS_PAUSED,DownloadManager.PAUSED_WAITING_FOR_NETWORK).contains("Internet"));
        assertTrue(DownloadStatusPolicy.label(DownloadManager.STATUS_PAUSED,DownloadManager.PAUSED_QUEUED_FOR_WIFI).contains("WLAN"));
        assertTrue(DownloadStatusPolicy.label(DownloadManager.STATUS_PAUSED,DownloadManager.PAUSED_WAITING_TO_RETRY).contains("Wiederholungsversuch"));
        assertTrue(DownloadStatusPolicy.label(DownloadManager.STATUS_PAUSED,DownloadManager.PAUSED_UNKNOWN).contains("Android"));
    }
    @Test public void activeOnlyUnfinished(){
        assertTrue(DownloadStatusPolicy.active(DownloadManager.STATUS_PENDING));assertTrue(DownloadStatusPolicy.active(DownloadManager.STATUS_RUNNING));assertTrue(DownloadStatusPolicy.active(DownloadManager.STATUS_PAUSED));
        assertFalse(DownloadStatusPolicy.active(DownloadManager.STATUS_SUCCESSFUL));assertFalse(DownloadStatusPolicy.active(DownloadManager.STATUS_FAILED));assertFalse(DownloadStatusPolicy.active(0));
    }
    @Test public void terminalFailureIsNotPause(){
        assertTrue(DownloadStatusPolicy.label(DownloadManager.STATUS_FAILED,DownloadManager.ERROR_CANNOT_RESUME).contains("Fortsetzen nicht möglich"));
        assertTrue(DownloadStatusPolicy.explanation(DownloadManager.STATUS_FAILED,DownloadManager.ERROR_CANNOT_RESUME).contains("endgültigen Fehler"));
    }
    @Test public void storageFailureAndHttpStatus(){
        assertTrue(DownloadStatusPolicy.label(DownloadManager.STATUS_FAILED,DownloadManager.ERROR_INSUFFICIENT_SPACE).contains("Speicher voll"));
        assertTrue(DownloadStatusPolicy.label(DownloadManager.STATUS_FAILED,403).contains("403"));
        assertTrue(DownloadStatusPolicy.label(DownloadManager.STATUS_FAILED,DownloadManager.ERROR_FILE_ALREADY_EXISTS).contains("Dateiname"));
    }
    @Test public void noFakeResume(){
        assertTrue(DownloadStatusPolicy.explanation(DownloadManager.STATUS_PAUSED,DownloadManager.PAUSED_WAITING_TO_RETRY).contains("manuelles Fortsetzen"));
        assertTrue(DownloadStatusPolicy.explanation(DownloadManager.STATUS_RUNNING,0).contains("Benachrichtigung"));
        assertFalse(DownloadStatusPolicy.explanation(DownloadManager.STATUS_SUCCESSFUL,0).contains("Pausiert"));
    }
}
