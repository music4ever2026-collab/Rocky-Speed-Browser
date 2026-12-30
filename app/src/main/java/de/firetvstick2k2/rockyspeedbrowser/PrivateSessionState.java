package de.firetvstick2k2.rockyspeedbrowser;

/** No WebView may be opened before clean completion, or opened after exit requested. */
final class PrivateSessionState {
    enum Phase { CLEANING_BEFORE, OPEN, CLEANING_AFTER, CLOSED }
    private Phase phase=Phase.CLEANING_BEFORE;
    private boolean closing;
    boolean canBrowse(){return phase==Phase.OPEN&&!closing;}
    boolean beforeDone(){
        if(phase!=Phase.CLEANING_BEFORE)return false;
        phase=closing?Phase.CLOSED:Phase.OPEN;return phase==Phase.OPEN;
    }
    /** True means caller must destroy the view and start post-session deletion. */
    boolean requestClose(){
        closing=true;
        if(phase!=Phase.OPEN)return false;
        phase=Phase.CLEANING_AFTER;return true;
    }
    void afterDone(){if(phase==Phase.CLEANING_AFTER)phase=Phase.CLOSED;}
    void fail(){closing=true;phase=Phase.CLOSED;}
    boolean closed(){return phase==Phase.CLOSED;}
}
