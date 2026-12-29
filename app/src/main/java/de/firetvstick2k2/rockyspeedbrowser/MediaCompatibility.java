package de.firetvstick2k2.rockyspeedbrowser;

import java.net.URI;
import java.util.Locale;

/** One transient HTTPS-origin approval per tab. No persistence or TLS bypass. */
final class MediaCompatibility {
    private String approvedOrigin;
    static String httpsOrigin(String value) {
        URI uri = BrowserPolicy.webUri(value);
        if (uri == null || !"https".equalsIgnoreCase(uri.getScheme())) return null;
        int port = uri.getPort() < 0 ? 443 : uri.getPort();
        return "https://" + uri.getHost().toLowerCase(Locale.ROOT) + ":" + port;
    }
    boolean isEnabled() { return approvedOrigin != null; }
    boolean allows(String url) {
        return approvedOrigin != null && approvedOrigin.equals(httpsOrigin(url));
    }
    boolean enable(String url) {
        approvedOrigin = httpsOrigin(url);
        return isEnabled();
    }
    boolean disable() {
        boolean changed = isEnabled();
        approvedOrigin = null;
        return changed;
    }
    /** Called on observed main-frame navigation; a different origin revokes approval. */
    boolean revokeIfOriginChanged(String url) {
        return isEnabled() && !allows(url) && disable();
    }
}
