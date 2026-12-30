package de.firetvstick2k2.rockyspeedbrowser;

import java.util.concurrent.Executor;

/** Coalesces writes of existing normal-profile cookies. No reading, setting or deleting cookies. */
final class CookiePersistence {
    private final Executor worker;
    private Runnable pending;
    private boolean scheduled;
    CookiePersistence(Executor worker){this.worker=worker;}
    void request(Runnable flush){
        if(flush==null)return;
        synchronized(this){
            pending=flush;
            if(scheduled)return;
            scheduled=true;
        }
        try{worker.execute(this::drain);}
        catch(RuntimeException rejected){synchronized(this){scheduled=false;pending=null;}}
    }
    synchronized void cancelPending(){pending=null;}
    private void drain(){
        while(true){
            Runnable next;
            synchronized(this){
                next=pending;pending=null;
                if(next==null){scheduled=false;return;}
            }
            // CookieManager.flush() can block on disk I/O. It never sets consent or extends expiry.
            try{next.run();}catch(RuntimeException ignored){}
        }
    }
}
