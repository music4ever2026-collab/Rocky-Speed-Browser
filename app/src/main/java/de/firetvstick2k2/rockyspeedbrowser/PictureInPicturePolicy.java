package de.firetvstick2k2.rockyspeedbrowser;

/** Explicit native fullscreen action only. Never fetches or transforms media. */
final class PictureInPicturePolicy {
    private PictureInPicturePolicy(){}
    static boolean eligible(boolean supported,boolean fullscreen,boolean active,boolean failed,boolean mixed,String url){
        return supported&&fullscreen&&active&&!failed&&!mixed&&BrowserPolicy.webUri(url)!=null&&!BrowserPolicy.isHttp(url);
    }
    static boolean keepPlayingOnPause(boolean requested,boolean inPip,boolean fullscreen){
        return fullscreen&&(requested||inPip);
    }
}
