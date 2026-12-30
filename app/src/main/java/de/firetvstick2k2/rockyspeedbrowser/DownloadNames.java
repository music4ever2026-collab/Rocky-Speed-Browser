package de.firetvstick2k2.rockyspeedbrowser;

import java.io.IOException;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

final class DownloadNames {
    private DownloadNames(){}
    static boolean valid(String name){
        return name!=null&&!name.trim().isEmpty()&&name.length()<=140&&!name.startsWith(".")&&!name.contains("/")&&!name.contains("\\")&&name.indexOf(0)<0;
    }
    static String available(String original,Set<String> used)throws IOException{
        if(!valid(original))throw new IOException("Ungültiger Dateiname");
        Set<String> folded=new HashSet<>();
        for(String name:used)if(name!=null)folded.add(name.toLowerCase(Locale.ROOT));
        if(!folded.contains(original.toLowerCase(Locale.ROOT)))return original;
        int dot=original.lastIndexOf('.');
        String stem=dot>0?original.substring(0,dot):original,ext=dot>0?original.substring(dot):"";
        for(int i=1;i<=999;i++){
            String candidate=stem+" ("+i+")"+ext;
            if(valid(candidate)&&!folded.contains(candidate.toLowerCase(Locale.ROOT)))return candidate;
        }
        throw new IOException("Kein freier Dateiname");
    }
}
