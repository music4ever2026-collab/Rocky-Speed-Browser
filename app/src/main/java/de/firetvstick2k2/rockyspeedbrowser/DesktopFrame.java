package de.firetvstick2k2.rockyspeedbrowser;

/** Native desktop canvas, fitted uniformly into the real WebView host. */
final class DesktopFrame {
    static final int TARGET_CSS_WIDTH=1280;
    static final int MAX_EDGE=8192;
    static final long MAX_AREA=32_000_000L;
    final int width,height;
    final float scale;
    private DesktopFrame(int width,int height,float scale){this.width=width;this.height=height;this.scale=scale;}
    static DesktopFrame fit(int hostWidth,int hostHeight,float density){
        if(hostWidth<=0||hostHeight<=0)return null;
        if(!Float.isFinite(density)||density<=0)return new DesktopFrame(hostWidth,hostHeight,1f);
        // Keep high-density or very narrow splits within a bounded virtual surface.
        // Never shrink below the visible native area if the actual display is already large.
        double desired=Math.max(hostWidth,Math.round(TARGET_CSS_WIDTH*(double)density));
        double maxFactor=Math.min(Math.min(MAX_EDGE/(double)hostWidth,(MAX_EDGE-1)/(double)hostHeight),
            Math.sqrt((MAX_AREA-MAX_EDGE)/(double)((long)hostWidth*hostHeight)));
        int width=(int)Math.max(hostWidth,Math.min(desired,Math.floor(hostWidth*maxFactor)));
        if(width==hostWidth)return new DesktopFrame(hostWidth,hostHeight,1f);
        float scale=hostWidth/(float)width;
        int height=(int)Math.ceil(hostHeight/(double)scale);
        return new DesktopFrame(width,height,scale);
    }
}
