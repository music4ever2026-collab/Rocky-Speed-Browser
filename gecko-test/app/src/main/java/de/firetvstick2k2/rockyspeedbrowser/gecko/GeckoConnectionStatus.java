package de.firetvstick2k2.rockyspeedbrowser.gecko;

/** Read-only explanation of Gecko's security callback. Never grants trust or bypasses a block. */
enum GeckoConnectionStatus {
    NOT_REPORTED, ORIGIN_NOT_MATCHED, NOT_SECURE, EXCEPTION, MIXED_CONTENT, VERIFIED;

    static GeckoConnectionStatus fromReport(String current,String reported,boolean secure,boolean exception,boolean mixed){
        if(exception)return EXCEPTION;
        if(mixed)return MIXED_CONTENT;
        if(current==null||current.isEmpty()||!current.equals(reported))return ORIGIN_NOT_MATCHED;
        return secure?VERIFIED:NOT_SECURE;
    }

    boolean requiresVisibleWarning(String error){
        return this==EXCEPTION||this==MIXED_CONTENT||error!=null&&(
            error.startsWith("Sicherheitsfehler")||error.startsWith("Navigation blockiert")
            ||error.startsWith("HTTP blockiert")||error.startsWith("HTTPS nicht verfügbar")
            ||error.startsWith("Nicht unterstützte Seite"));
    }

    String unverifiedLabel(){
        switch(this){
            case NOT_REPORTED:return "TLS-Status fehlt";
            case ORIGIN_NOT_MATCHED:return "TLS-Status nicht zuordenbar";
            case EXCEPTION:return "Zertifikatsausnahme gemeldet";
            case MIXED_CONTENT:return "Unsichere Mischinhalte gemeldet";
            default:return "TLS nicht bestätigt";
        }
    }

    String unverifiedDetails(){
        switch(this){
            case NOT_REPORTED:return "Gecko hat noch keinen Sicherheitsstatus für diese Navigation gemeldet. Eine sichtbare Seite allein bestätigt TLS nicht.";
            case ORIGIN_NOT_MATCHED:return "Geckos Sicherheitsmeldung lässt sich der sichtbaren HTTPS-Adresse nicht eindeutig zuordnen. Das kann bei internen Ansichten wie dem PDF-Viewer vorkommen.";
            case EXCEPTION:return "Gecko meldet eine Zertifikatsausnahme. Rocky stuft diese Verbindung nicht als bestätigt ein.";
            case MIXED_CONTENT:return "Gecko meldet geladene unverschlüsselte Mischinhalte. Rocky stuft diese Verbindung nicht als vollständig bestätigt ein.";
            default:return "Gecko hat die Verbindung zur sichtbaren Adresse nicht eindeutig als sicher bestätigt.";
        }
    }
}
