package de.firetvstick2k2.rockyspeedbrowser.gecko;

import java.util.Locale;

/** Local-only metadata filters. Does not read file contents or submit searches. */
final class GeckoLocalSearch {
    static final String[] DOWNLOAD_FILTERS={"Alle Dateien","Laufend","Fertig","Fehlgeschlagen / abgebrochen","APK","Bilder","Videos","Audio","Andere Dateien"};
    private GeckoLocalSearch(){}
    static boolean matches(String query,String... fields){
        if(query==null||query.length()>160)return false;
        String q=query.trim().toLowerCase(Locale.ROOT);
        if(q.isEmpty())return true;
        for(String field:fields)if(field!=null&&field.toLowerCase(Locale.ROOT).contains(q))return true;
        return false;
    }
    static boolean downloadMatches(String query,int filter,String name,String mime,String state){
        if(!matches(query,name))return false;
        String m=mime==null?"":mime.toLowerCase(Locale.ROOT);
        boolean apk=GeckoDownloadPolicy.isApk(name,m),image=m.startsWith("image/"),video=m.startsWith("video/"),audio=m.startsWith("audio/");
        switch(filter){
            case 0:return true;
            case 1:return "RUNNING".equals(state)||"SAVING".equals(state);
            case 2:return "COMPLETE".equals(state);
            case 3:return "FAILED".equals(state)||"CANCELLED".equals(state);
            case 4:return apk;
            case 5:return image;
            case 6:return video;
            case 7:return audio;
            case 8:return !apk&&!image&&!video&&!audio;
            default:return false;
        }
    }
}
