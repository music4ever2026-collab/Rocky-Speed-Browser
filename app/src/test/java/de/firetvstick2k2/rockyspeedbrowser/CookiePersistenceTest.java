package de.firetvstick2k2.rockyspeedbrowser;

import java.util.ArrayDeque;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import static org.junit.Assert.*;

public class CookiePersistenceTest {
    private static final class Manual implements Executor {
        final ArrayDeque<Runnable> jobs=new ArrayDeque<>();
        public void execute(Runnable job){jobs.add(job);}
        void run(){jobs.remove().run();}
    }
    @Test public void burstIsCoalescedAndWorkerOnly(){
        Manual e=new Manual();CookiePersistence p=new CookiePersistence(e);AtomicInteger writes=new AtomicInteger();
        for(int i=0;i<20;i++)p.request(writes::incrementAndGet);
        assertEquals(0,writes.get());assertEquals(1,e.jobs.size());e.run();assertEquals(1,writes.get());assertTrue(e.jobs.isEmpty());
    }
    @Test public void preservesARequestDuringAnActiveFlush(){
        Manual e=new Manual();CookiePersistence p=new CookiePersistence(e);AtomicInteger writes=new AtomicInteger();
        p.request(()->{writes.incrementAndGet();p.request(writes::incrementAndGet);p.request(writes::incrementAndGet);});
        e.run();assertEquals(2,writes.get());assertTrue(e.jobs.isEmpty());
    }
    @Test public void cancellingPendingDoesNotWrite(){
        Manual e=new Manual();CookiePersistence p=new CookiePersistence(e);AtomicInteger writes=new AtomicInteger();
        p.request(writes::incrementAndGet);p.cancelPending();e.run();assertEquals(0,writes.get());
        p.request(writes::incrementAndGet);e.run();assertEquals(1,writes.get());
    }
    @Test public void failedFlushDoesNotWedgeFutureRequests(){
        Manual e=new Manual();CookiePersistence p=new CookiePersistence(e);AtomicInteger writes=new AtomicInteger();
        p.request(()->{throw new IllegalStateException();});e.run();p.request(writes::incrementAndGet);e.run();assertEquals(1,writes.get());
    }
    @Test public void workerRejectionCanRecover(){
        Manual e=new Manual();AtomicInteger calls=new AtomicInteger(),writes=new AtomicInteger();
        CookiePersistence p=new CookiePersistence(job->{if(calls.getAndIncrement()==0)throw new java.util.concurrent.RejectedExecutionException();e.execute(job);});
        p.request(writes::incrementAndGet);assertTrue(e.jobs.isEmpty());p.request(writes::incrementAndGet);e.run();assertEquals(1,writes.get());
    }
}
