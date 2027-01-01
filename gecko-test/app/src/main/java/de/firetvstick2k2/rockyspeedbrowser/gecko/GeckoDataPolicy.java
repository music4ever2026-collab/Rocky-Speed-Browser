package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.mozilla.geckoview.StorageController;

/** Narrow, separately confirmed Gecko storage categories; never ALL or security settings. */
final class GeckoDataPolicy {
    private GeckoDataPolicy(){}
    static long cacheFlags(){
        return StorageController.ClearFlags.NETWORK_CACHE | StorageController.ClearFlags.IMAGE_CACHE;
    }
    static long cookieFlags(){return StorageController.ClearFlags.COOKIES;}
    static long domStorageFlags(){return StorageController.ClearFlags.DOM_STORAGES;}
    static boolean canClearSiteData(boolean runtimeReady,boolean currentNormalForeground,boolean privateTabs,boolean busy,boolean onlyLocalHome){
        return canClearCache(runtimeReady,currentNormalForeground,privateTabs,busy)&&onlyLocalHome;
    }
    static boolean canClearCache(boolean runtimeReady,boolean currentNormalForeground,
                                 boolean privateTabs,boolean busy){
        return runtimeReady&&currentNormalForeground&&!privateTabs&&!busy;
    }
}
