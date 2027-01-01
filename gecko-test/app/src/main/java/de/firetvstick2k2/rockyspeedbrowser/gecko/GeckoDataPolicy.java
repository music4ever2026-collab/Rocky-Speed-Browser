package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.mozilla.geckoview.StorageController;

/** Deliberately limited to the two disposable Gecko cache classes. */
final class GeckoDataPolicy {
    private GeckoDataPolicy(){}
    static long cacheFlags(){
        return StorageController.ClearFlags.NETWORK_CACHE | StorageController.ClearFlags.IMAGE_CACHE;
    }
    static boolean canClearCache(boolean runtimeReady,boolean currentNormalForeground,
                                 boolean privateTabs,boolean busy){
        return runtimeReady&&currentNormalForeground&&!privateTabs&&!busy;
    }
}
