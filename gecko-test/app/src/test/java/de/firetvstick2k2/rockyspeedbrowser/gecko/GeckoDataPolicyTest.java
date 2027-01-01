package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import org.mozilla.geckoview.StorageController;
import static org.junit.Assert.*;

public class GeckoDataPolicyTest {
    @Test public void cacheFlagsAreExactlyNetworkAndImage(){
        long f=GeckoDataPolicy.cacheFlags();
        assertEquals(6L,f);
        assertEquals(StorageController.ClearFlags.ALL_CACHES,f);
    }
    @Test public void noCookieWebsiteAuthOrSecuritySettingsFlags(){
        long excluded=StorageController.ClearFlags.COOKIES | StorageController.ClearFlags.DOM_STORAGES
            | StorageController.ClearFlags.AUTH_SESSIONS | StorageController.ClearFlags.SITE_SETTINGS
            | StorageController.ClearFlags.ALL;
        assertEquals(0L,GeckoDataPolicy.cacheFlags()&excluded);
    }
    @Test public void canClearOnlyWithReadyRuntimeAndCurrentForegroundNormalTab(){
        assertTrue(GeckoDataPolicy.canClearCache(true,true,false,false));
        assertFalse(GeckoDataPolicy.canClearCache(false,true,false,false));
        assertFalse(GeckoDataPolicy.canClearCache(true,false,false,false));
    }
    @Test public void exactSeparateStorageFlags(){
        assertEquals(1L,GeckoDataPolicy.cookieFlags());
        assertEquals(16L,GeckoDataPolicy.domStorageFlags());
        assertEquals(0L,(GeckoDataPolicy.cookieFlags()|GeckoDataPolicy.domStorageFlags())
            &(StorageController.ClearFlags.AUTH_SESSIONS|StorageController.ClearFlags.SITE_SETTINGS|StorageController.ClearFlags.ALL_CACHES|StorageController.ClearFlags.ALL));
    }
    @Test public void websiteDataRequiresLoneLocalHomeAndNoPrivateOrBusyWork(){
        assertTrue(GeckoDataPolicy.canClearSiteData(true,true,false,false,true));
        assertFalse(GeckoDataPolicy.canClearSiteData(true,true,false,false,false));
        assertFalse(GeckoDataPolicy.canClearSiteData(true,true,true,false,true));
        assertFalse(GeckoDataPolicy.canClearSiteData(true,true,false,true,true));
    }
    @Test public void rejectPrivateSessionsAndBusyOperations(){
        assertFalse(GeckoDataPolicy.canClearCache(true,true,true,false));
        assertFalse(GeckoDataPolicy.canClearCache(true,true,false,true));
        assertFalse(GeckoDataPolicy.canClearCache(true,true,true,true));
    }
}
