package de.firetvstick2k2.rockyspeedbrowser.gecko;

import java.util.concurrent.atomic.AtomicReference;

/** Copy starts at most once, after foreground promotion. Cleanup owns its slot until finished. */
final class GeckoTransferLifetime {
    private enum Stage { WAITING, COPYING, FINISHED }
    private final AtomicReference<Stage> state=new AtomicReference<>(Stage.WAITING);
    boolean waiting(){return state.get()==Stage.WAITING;}
    boolean outstanding(){return state.get()!=Stage.FINISHED;}
    boolean begin(){return state.compareAndSet(Stage.WAITING,Stage.COPYING);}
    boolean finishWaiting(){return state.compareAndSet(Stage.WAITING,Stage.FINISHED);}
    boolean finish(){return state.getAndSet(Stage.FINISHED)!=Stage.FINISHED;}
}
