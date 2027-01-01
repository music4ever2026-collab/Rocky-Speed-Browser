package de.firetvstick2k2.rockyspeedbrowser.gecko;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.nio.file.Files;

/** Only copies the explicitly selected stream into a new app-controlled cache directory. */
final class GeckoUploadFiles {
    static final long FILE_LIMIT=32L*1024*1024, TOTAL_LIMIT=128L*1024*1024;
    static final int MAX_STAGED=8;
    private static final String PREFIX="pick-";
    private GeckoUploadFiles(){}
    static String[] mimeTypes(String[] accept){
        List<String> out=new ArrayList<>();
        if(accept!=null)for(String raw:accept){
            if(raw==null||raw.length()>160)continue;
            String value=raw.trim().toLowerCase(Locale.ROOT);
            if(value.equals("*/*"))return new String[]{"*/*"};
            if(value.matches("[a-z0-9!#$&^_.+-]{1,64}/(?:\\*|[a-z0-9!#$&^_.+-]{1,96})")&&!out.contains(value)){
                out.add(value);if(out.size()>=16)break;
            }
        }
        return out.isEmpty()?new String[]{"*/*"}:out.toArray(new String[0]);
    }
    static boolean fits(long expected,long available,int count){
        return expected>=-1&&available>0&&count<MAX_STAGED&&(expected==-1||expected<=FILE_LIMIT&&expected<=available);
    }
    static boolean canOffer(boolean currentForeground,boolean normal,boolean tls,boolean ready,boolean single,boolean busy){
        return currentForeground&&normal&&tls&&ready&&single&&!busy;
    }
    static final class Staged{
        final File directory,file;
        final long bytes;
        Staged(File directory,File file,long bytes){this.directory=directory;this.file=file;this.bytes=bytes;}
    }
    static Staged copy(File root,String name,long expected,long available,InputStream input,BooleanSupplier cancelled) throws IOException{
        String safe=GeckoDownloadPolicy.safeName(name);
        if(safe==null||input==null||!fits(expected,available,0))throw new IOException("invalid upload");
        if(!root.isDirectory()&&!root.mkdirs())throw new IOException("cache directory");
        File dir=Files.createTempDirectory(root.toPath(),PREFIX).toFile();
        File file=new File(dir,safe);boolean ok=false;long bytes=0;long limit=Math.min(FILE_LIMIT,available);
        try{
            try(OutputStream out=new FileOutputStream(file)){
                byte[] buffer=new byte[32768];
                while(true){
                    if(cancelled.getAsBoolean()||Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                    int n=input.read(buffer);if(n<0)break;if(n==0){int one=input.read();if(one<0)break;buffer[0]=(byte)one;n=1;}
                    if(bytes>limit-n)throw new IOException("upload limit");
                    out.write(buffer,0,n);bytes+=n;
                }
                if(cancelled.getAsBoolean()||expected>=0&&bytes!=expected)throw new IOException("upload incomplete");
                out.flush();
            }
            ok=true;return new Staged(dir,file,bytes);
        }finally{if(!ok)erase(new Staged(dir,file,bytes));}
    }
    static void erase(Staged staged){
        if(staged==null)return;
        // Only the exact newly created file and its dedicated directory.
        try{Files.deleteIfExists(staged.file.toPath());Files.deleteIfExists(staged.directory.toPath());}catch(IOException ignored){}
    }
    static void eraseAbandoned(File root){
        File[] children=root.listFiles();if(children==null)return;
        for(File d:children){
            if(!d.getName().startsWith(PREFIX)||Files.isSymbolicLink(d.toPath())||!d.isDirectory())continue;
            File[] files=d.listFiles();if(files==null)continue;
            for(File f:files)if(!f.isDirectory()||Files.isSymbolicLink(f.toPath()))try{Files.deleteIfExists(f.toPath());}catch(IOException ignored){}
            try{Files.deleteIfExists(d.toPath());}catch(IOException ignored){}
        }
    }
}
