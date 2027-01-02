package de.firetvstick2k2.rockyspeedbrowser.gecko;

import java.util.List;

/** Aggregate only active, confirmed transfers; no URL, filename or Android dependency. */
final class GeckoDownloadNotice {
    static final class Entry {
        final long bytes,total;
        final boolean copying;
        Entry(long bytes,long total,boolean copying){this.bytes=bytes;this.total=total;this.copying=copying;}
    }
    final int count,percent;
    final long bytes,total;
    final boolean indeterminate;
    private GeckoDownloadNotice(int count,long bytes,long total,int percent,boolean indeterminate){
        this.count=count;this.bytes=bytes;this.total=total;this.percent=percent;this.indeterminate=indeterminate;
    }
    static GeckoDownloadNotice aggregate(List<Entry> active){
        long loaded=0,expected=0;boolean known=!active.isEmpty(),copying=true;
        for(Entry e:active){
            loaded+=Math.max(0,Math.min(GeckoDownloadPolicy.HARD_LIMIT,e.bytes));
            if(e.total<=0||e.total>GeckoDownloadPolicy.HARD_LIMIT||e.bytes>e.total)known=false;
            else expected+=e.total;
            if(!e.copying)copying=false;
        }
        boolean uncertain=!known||!copying;
        // Publication is separate; never report 100% as a finished transfer while outstanding.
        int percent=uncertain?0:Math.min(99,(int)(100.0*loaded/expected));
        return new GeckoDownloadNotice(active.size(),loaded,known?expected:-1,percent,uncertain);
    }
    String label(){
        if(count==0)return "Keine laufende Datei";
        if(indeterminate){
            if(total>0)return GeckoDownloadPolicy.bytes(bytes)+" / "+GeckoDownloadPolicy.bytes(total)+" · bitte warten";
            return GeckoDownloadPolicy.bytes(bytes)+" · Gesamtgröße unbekannt";
        }
        return percent+" % · "+GeckoDownloadPolicy.bytes(bytes)+" / "+GeckoDownloadPolicy.bytes(total);
    }
}
