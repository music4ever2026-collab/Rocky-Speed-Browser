package de.firetvstick2k2.rockyspeedbrowser;

import org.junit.Test;
import static org.junit.Assert.*;

public class AutofillPolicyTest {
    private static final String HTTPS="https://login.example.org/form";
    @Test public void validHttpsPageWithNativeProviderPreference(){
        assertTrue(AutofillPolicy.allow(true,true,true,false,false,HTTPS,HTTPS));
        assertTrue(AutofillPolicy.allow(true,true,true,false,false,"HTTPS://example.org","HTTPS://example.org"));
    }
    @Test public void optOutInactiveOrUnreadyTabNotEligible(){
        assertFalse(AutofillPolicy.allow(false,true,true,false,false,HTTPS,HTTPS));
        assertFalse(AutofillPolicy.allow(true,false,true,false,false,HTTPS,HTTPS));
        assertFalse(AutofillPolicy.allow(true,true,false,false,false,HTTPS,HTTPS));
    }
    @Test public void mixedContentOrSecurityProblemNotEligible(){
        assertFalse(AutofillPolicy.allow(true,true,true,true,false,HTTPS,HTTPS));
        assertFalse(AutofillPolicy.allow(true,true,true,false,true,HTTPS,HTTPS));
        assertFalse(AutofillPolicy.allow(true,true,true,true,true,HTTPS,HTTPS));
    }
    @Test public void staleOrInsecureOrMalformedAddressNotEligible(){
        for(String url:new String[]{null,"","http://example.org","file:///tmp/x","javascript:alert(1)","https://u:p@example.org","https://example.org:0"})assertFalse(AutofillPolicy.allow(true,true,true,false,false,url,url));
        assertFalse(AutofillPolicy.allow(true,true,true,false,false,HTTPS,"https://other.example.org"));
        assertFalse(AutofillPolicy.allow(true,true,true,false,false,HTTPS,"https://login.example.org/other"));
    }
}
