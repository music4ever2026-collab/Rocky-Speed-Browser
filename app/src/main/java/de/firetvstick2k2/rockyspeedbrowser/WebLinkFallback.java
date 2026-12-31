package de.firetvstick2k2.rockyspeedbrowser;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/** Extracts only a normal HTTPS alternative. Never constructs or dispatches an Android Intent. */
final class WebLinkFallback {
    private static final String PREFIX = "intent://";
    private static final String MARKER = "#Intent;";
    private static final String FALLBACK = "S.browser_fallback_url=";
    private WebLinkFallback() {}

    static String httpsAlternative(String raw) {
        if (raw == null || raw.length() > BrowserPolicy.MAX_URL
                || !raw.startsWith(PREFIX) || !raw.endsWith(";end")
                || raw.chars().anyMatch(c -> c < 33 || c == 127 || c == '\\')) return null;
        int marker = raw.indexOf(MARKER);
        if (marker < PREFIX.length() || marker != raw.lastIndexOf(MARKER)) return null;
        String params = raw.substring(marker + MARKER.length(), raw.length() - 3);
        String scheme = null, fallback = null;
        for (String token : params.split(";", -1)) {
            if (token.startsWith(FALLBACK)) {
                if (fallback != null) return null;
                try {
                    // Android intent URIs use percent encoding, not HTML form encoding.
                    fallback = URLDecoder.decode(token.substring(FALLBACK.length()).replace("+", "%2B"), StandardCharsets.UTF_8.name());
                } catch (Exception malformed) { return null; }
            } else if (token.startsWith("scheme=")) {
                if (scheme != null) return null;
                scheme = token.substring("scheme=".length());
            }
        }
        // Never silently downgrade or reinterpret arbitrary custom-protocol data as a web address.
        if (fallback != null) return httpsOnly(fallback);
        if ("https".equalsIgnoreCase(scheme)) {
            return httpsOnly("https://" + raw.substring(PREFIX.length(), marker));
        }
        return null;
    }

    private static String httpsOnly(String url) {
        URI parsed = BrowserPolicy.webUri(url);
        return parsed != null && "https".equalsIgnoreCase(parsed.getScheme()) ? url : null;
    }
}
