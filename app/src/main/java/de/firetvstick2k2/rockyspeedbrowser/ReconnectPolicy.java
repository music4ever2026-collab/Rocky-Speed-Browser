package de.firetvstick2k2.rockyspeedbrowser;

import java.net.URI;
import java.util.Locale;
import java.util.Objects;

/** Conservative foreground reconnect policy. Never consumes an alternative media URL. */
final class ReconnectPolicy {
    static final int MAX_ATTEMPTS=2;
    private static final long[] DELAYS={3000,10000};

    static boolean samePage(String first,String second){
        URI a=BrowserPolicy.webUri(first),b=BrowserPolicy.webUri(second);
        if(a==null||b==null)return false;
        int ap=a.getPort()<0?("https".equalsIgnoreCase(a.getScheme())?443:80):a.getPort();
        int bp=b.getPort()<0?("https".equalsIgnoreCase(b.getScheme())?443:80):b.getPort();
        String pathA=a.getRawPath(),pathB=b.getRawPath();
        if(pathA==null||pathA.isEmpty())pathA="/";
        if(pathB==null||pathB.isEmpty())pathB="/";
        return a.getScheme().equalsIgnoreCase(b.getScheme())&&a.getHost().equalsIgnoreCase(b.getHost())
            &&ap==bp&&pathA.equals(pathB)&&Objects.equals(a.getRawQuery(),b.getRawQuery());
    }

    /** Android WebView ERROR_CONNECT=-6, ERROR_TIMEOUT=-8; intentionally no other errors. */
    static boolean eligible(String page,String request,String method,boolean mainFrame,int error){
        if(error!=-6&&error!=-8)return false;
        if(!"GET".equalsIgnoreCase(method))return false;
        URI a=BrowserPolicy.webUri(page),b=BrowserPolicy.webUri(request);
        // Never retry insecure or downgraded URLs, even if a manual HTTP page was allowed.
        if(a==null||b==null||!"https".equalsIgnoreCase(a.getScheme())||!"https".equalsIgnoreCase(b.getScheme()))return false;
        if(mainFrame)return samePage(page,request);
        // WebView does not expose an authoritative stream-failure callback. Only clear
        // media/manifest path suffixes; do not infer links from page source or headers.
        String path=b.getRawPath();if(path==null)return false;
        path=path.toLowerCase(Locale.ROOT);
        return path.endsWith(".m3u8")||path.endsWith(".mpd")||path.endsWith(".mp4")||
            path.endsWith(".webm")||path.endsWith(".m4s")||path.endsWith(".m4a")||
            path.endsWith(".mp3")||path.endsWith(".ogg")||path.endsWith(".aac");
    }
    static boolean accessError(int status){return status==401||status==403||status==407||status==429||status==451;}
    static boolean securityConsole(String message){
        if(message==null)return false;
        String m=message.toLowerCase(Locale.ROOT);
        return m.contains("mixed content")||m.contains("blocked by cors")||m.contains("cors policy")||
            m.contains("cross-origin request blocked")||m.contains("err_cert_")||m.contains("err_ssl_")||
            m.contains("certificate error")||m.contains("content security policy")||
            m.contains("err_blocked_by_client")||m.contains("err_blocked_by_response")||
            m.contains("401 unauthorized")||m.contains("403 forbidden")||m.contains("429 too many requests");
    }

    static final class State {
        private boolean enabled,blocked,pending;
        private int attempts;
        boolean enabled(){return enabled;}
        boolean blocked(){return blocked;}
        boolean pending(){return pending;}
        int attempts(){return attempts;}
        void setEnabled(boolean value){
            if(enabled!=value){enabled=value;pending=false;}
            // Toggling cannot replenish the budget or clear a security refusal.
        }
        void resetForUserNavigation(){pending=false;blocked=false;attempts=0;}
        void block(){blocked=true;pending=false;}
        void cancel(){pending=false;}
        long reserve(){
            if(!enabled||blocked||pending||attempts>=MAX_ATTEMPTS)return -1;
            pending=true;
            return DELAYS[attempts++];
        }
        boolean consume(){
            if(!enabled||blocked||!pending)return false;
            pending=false;return true;
        }
    }
}
