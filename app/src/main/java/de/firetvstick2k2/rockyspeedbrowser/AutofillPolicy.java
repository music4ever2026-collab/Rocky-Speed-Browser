package de.firetvstick2k2.rockyspeedbrowser;

import java.net.URI;

/** Gate system Autofill participation, not a credential provider or password store. */
final class AutofillPolicy {
    static boolean allow(boolean enabled,boolean active,boolean ready,boolean mixed,boolean blocked,String expected,String actual){
        if(!enabled||!active||!ready||mixed||blocked||expected==null||!expected.equals(actual))return false;
        URI uri=BrowserPolicy.webUri(expected);
        return uri!=null&&"https".equalsIgnoreCase(uri.getScheme());
    }
}
