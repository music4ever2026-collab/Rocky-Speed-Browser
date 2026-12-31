package de.firetvstick2k2.rockyspeedbrowser;

/** Native page-scale hint, never a virtual oversized Android drawing surface. */
final class DesktopFrame {
    static final int TARGET_CSS_WIDTH=1280;
    private DesktopFrame(){}
    static int initialScalePercent(int widthPixels,float density){
        if(widthPixels<=0||!Float.isFinite(density)||density<=0)return 0;
        if(widthPixels/(double)density>=TARGET_CSS_WIDTH)return 0;
        // WebView#setInitialScale takes an absolute pixel percentage; it does not
        // incorporate display density like the HTML viewport meta scale does.
        // Narrow or unusual windows remain bounded; WebView may clamp per page.
        return (int)Math.max(10,Math.min(500,Math.round(100.0*widthPixels/TARGET_CSS_WIDTH)));
    }
}
