package de.firetvstick2k2.rockyspeedbrowser.gecko;

import java.util.ArrayDeque;
import java.util.Locale;

/** Volatile UI observations only. No transfer control or network status inference. */
final class GeckoDownloadRate {
    private static final long MIN_INTERVAL=800,MAX_GAP=5000,WINDOW=5000,STALL=3000;
    private static final class Sample{
        final long time,bytes;
        Sample(long t,long b){time=t;bytes=b;}
    }
    private final ArrayDeque<Sample> samples=new ArrayDeque<>();
    private long lastAdvance;
    private String previous="";
    String observe(long time,long bytes,long total){
        if(time<0||bytes<0||bytes>GeckoDownloadPolicy.HARD_LIMIT){
            samples.clear();previous="";lastAdvance=0;return "";
        }
        Sample last=samples.peekLast();
        if(last==null||time<last.time||time-last.time>MAX_GAP||bytes<last.bytes){
            samples.clear();samples.add(new Sample(time,bytes));lastAdvance=time;
            previous="Tempo wird gemessen …";return previous;
        }
        if(total>0&&bytes>=total){previous="Abschluss ausstehend";return previous;}
        // Typing/filter events must not reset or exaggerate the measured rate.
        if(time-last.time<MIN_INTERVAL)return previous;
        if(bytes>last.bytes)lastAdvance=time;
        samples.addLast(new Sample(time,bytes));
        while(samples.size()>2&&time-samples.peekFirst().time>WINDOW)samples.removeFirst();
        if(time-lastAdvance>=STALL){previous="Momentan kein Fortschritt";return previous;}
        Sample first=samples.peekFirst();
        long elapsed=time-first.time,delta=bytes-first.bytes;
        if(elapsed<MIN_INTERVAL||delta<=0){previous="Tempo wird gemessen …";return previous;}
        double rate=delta*1000.0/elapsed;
        String speed=rate>=1000000?String.format(Locale.GERMANY,"%.1f MB/s",rate/1000000.0):
            rate>=1000?String.format(Locale.GERMANY,"%.0f kB/s",rate/1000.0):String.format(Locale.GERMANY,"%.0f B/s",rate);
        if(total<=0||total<bytes){previous=speed;return previous;}
        double seconds=Math.ceil((total-bytes)/rate);
        previous=speed+" · Rest ca. "+duration(seconds);return previous;
    }
    private static String duration(double seconds){
        if(seconds>86400)return "> 24 Std.";
        long n=Math.max(1,(long)seconds);
        if(n<60)return n+" s";
        if(n<3600)return (n/60)+" Min. "+(n%60)+" s";
        return (n/3600)+" Std. "+(n%3600/60)+" Min.";
    }
}
