package de.firetvstick2k2.rockyspeedbrowser;

/** Compact chrome hides routine messages only, never HTTP or error notices. */
final class BrowserChromeStatus {
    private static final String HTTP = "HTTP · unverschlüsselt";
    final String text;
    final boolean warning, visible;

    private BrowserChromeStatus(String text, boolean warning, boolean visible) {
        this.text = text; this.warning = warning; this.visible = visible;
    }

    static BrowserChromeStatus of(String message, boolean warning, boolean http) {
        return of(message,warning,http,false);
    }

    static BrowserChromeStatus of(String message, boolean warning, boolean http, boolean compatible) {
        String text = http && !message.startsWith(HTTP) ? HTTP + " — " + message : message;
        if (compatible) text = "HTTP-Medienkompatibilität EIN · unverschlüsselte Inhalte möglich" + (message.equals("HTTPS") ? "" : " — " + text);
        boolean warn = warning || http || compatible;
        boolean routine = text.equals("Bereit") || text.equals("HTTPS") || text.equals("Lädt …");
        return new BrowserChromeStatus(text, warn, warn || !routine);
    }
}
