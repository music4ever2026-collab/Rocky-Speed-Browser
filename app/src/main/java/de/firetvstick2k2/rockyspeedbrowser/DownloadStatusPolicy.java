package de.firetvstick2k2.rockyspeedbrowser;

import android.app.DownloadManager;

/** Only public Android DownloadManager status and reason values. No hidden control APIs.
 * STATUS_PAUSED means the platform is waiting for a retry/resume, not necessarily user pause. */
final class DownloadStatusPolicy {
    private DownloadStatusPolicy(){}
    static boolean active(int status){
        return status==DownloadManager.STATUS_PENDING||status==DownloadManager.STATUS_RUNNING||status==DownloadManager.STATUS_PAUSED;
    }
    static String label(int status,int reason){
        switch(status){
            case DownloadManager.STATUS_PENDING: return "Wartet auf Start";
            case DownloadManager.STATUS_RUNNING: return "Lädt";
            case DownloadManager.STATUS_SUCCESSFUL: return "Fertig";
            case DownloadManager.STATUS_PAUSED:
                switch(reason){
                    case DownloadManager.PAUSED_WAITING_TO_RETRY: return "Wartet auf automatischen Wiederholungsversuch";
                    case DownloadManager.PAUSED_WAITING_FOR_NETWORK: return "Wartet auf Internetverbindung";
                    case DownloadManager.PAUSED_QUEUED_FOR_WIFI: return "Wartet auf WLAN (Android-Datenlimit)";
                    default: return "Wartet auf Fortsetzung durch Android";
                }
            case DownloadManager.STATUS_FAILED:
                switch(reason){
                    case DownloadManager.ERROR_CANNOT_RESUME:return "Fehlgeschlagen · Fortsetzen nicht möglich";
                    case DownloadManager.ERROR_INSUFFICIENT_SPACE:return "Fehlgeschlagen · Speicher voll";
                    case DownloadManager.ERROR_DEVICE_NOT_FOUND:return "Fehlgeschlagen · Speicher nicht verfügbar";
                    case DownloadManager.ERROR_FILE_ALREADY_EXISTS:return "Fehlgeschlagen · Dateiname bereits vorhanden";
                    case DownloadManager.ERROR_TOO_MANY_REDIRECTS:return "Fehlgeschlagen · zu viele Weiterleitungen";
                    case DownloadManager.ERROR_HTTP_DATA_ERROR:return "Fehlgeschlagen · Übertragungsfehler";
                    case DownloadManager.ERROR_FILE_ERROR:return "Fehlgeschlagen · Dateifehler";
                    case DownloadManager.ERROR_UNHANDLED_HTTP_CODE:return "Fehlgeschlagen · Serverantwort";
                    default:return reason>=400&&reason<600?"Fehlgeschlagen · HTTP "+reason:"Fehlgeschlagen";
                }
            default:return "Nicht mehr verfügbar";
        }
    }
    static String explanation(int status,int reason){
        if(status==DownloadManager.STATUS_PAUSED)
            return label(status,reason)+". Android verwaltet Fortsetzung und Wiederholungen selbst. Ein manuelles Fortsetzen ist über die öffentliche Schnittstelle nicht möglich. Die vorhandenen Daten nicht vorschnell verwerfen.";
        if(status==DownloadManager.STATUS_FAILED)return label(status,reason)+". Android meldet einen endgültigen Fehler; es wird nicht automatisch neu versucht. Ein neuer Download muss ausdrücklich gestartet werden.";
        if(active(status))return label(status,reason)+". Android lädt bzw. plant den Auftrag unabhängig von der sichtbaren Benachrichtigung.";
        return label(status,reason)+".";
    }
}
