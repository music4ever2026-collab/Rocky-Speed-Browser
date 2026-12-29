package de.firetvstick2k2.rockyspeedbrowser;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Only local IDs of explicitly started downloads; removing an ID never deletes a file. */
final class DownloadIndex {
    static final int LIMIT=200;
    static List<Long> read(String raw){
        ArrayList<Long> ids=new ArrayList<>();
        if(raw==null||raw.length()>5000)return ids;
        for(String s:raw.split(",")){
            try{long id=Long.parseLong(s);if(id>0&&!ids.contains(id)&&ids.size()<LIMIT)ids.add(id);}
            catch(NumberFormatException ignored){}
        }
        return ids;
    }
    static String encode(List<Long> ids){
        StringBuilder out=new StringBuilder();int count=0;
        for(long id:ids){if(id<=0||count>=LIMIT)continue;if(count++>0)out.append(',');out.append(id);}
        return out.toString();
    }
    static String add(String raw,long id){
        List<Long> ids=read(raw);if(id>0){ids.remove(Long.valueOf(id));ids.add(0,id);}return encode(ids);
    }
    static String remove(String raw,long id){List<Long> ids=read(raw);ids.remove(Long.valueOf(id));return encode(ids);}
    static int category(String mime,String name){
        String type=mime==null?"":mime.toLowerCase(Locale.ROOT);
        if(type.startsWith("video/"))return 1;if(type.startsWith("audio/"))return 2;if(type.startsWith("image/"))return 3;
        String n=name==null?"":name.toLowerCase(Locale.ROOT);
        if(n.matches(".*\\.(mp4|mkv|webm|mov|avi|m4v|mpg)$"))return 1;
        if(n.matches(".*\\.(mp3|wav|flac|ogg|m4a|aac|opus)$"))return 2;
        if(n.matches(".*\\.(png|jpe?g|gif|webp|bmp|heic|avif|svg)$"))return 3;
        return 4;
    }
    static boolean matches(String name,String mime,int category,String search){
        return (category==0||category==category(mime,name))&&(name==null?"":name).toLowerCase(Locale.ROOT).contains((search==null?"":search).trim().toLowerCase(Locale.ROOT));
    }
    static int percent(long downloaded,long total){return total<=0||downloaded<0?-1:(int)Math.min(100,100d*downloaded/total);}
}
