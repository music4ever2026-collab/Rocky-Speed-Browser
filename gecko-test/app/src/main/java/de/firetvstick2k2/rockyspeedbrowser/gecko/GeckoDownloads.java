package de.firetvstick2k2.rockyspeedbrowser.gecko;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicReference;

/** Transfers the already-open Gecko response to a new pending MediaStore Downloads row. */
final class GeckoDownloads {
    enum State { RUNNING, SAVING, COMPLETE, FAILED, CANCELLED }
    static final class Job {
        volatile String name;
        final String mime;
        final long total,limit;
        volatile long bytes;
        volatile Uri uri;
        volatile InputStream input;
        final AtomicReference<State> state=new AtomicReference<>(State.RUNNING);
        Job(String n,String m,long length,InputStream stream){this(n,m,length,stream,GeckoDownloadPolicy.HARD_LIMIT);}
        Job(String n,String m,long length,InputStream stream,long maxBytes){name=n;mime=m;total=length;input=stream;limit=maxBytes;}
        String label(){
            State s=state.get();String info=s==State.RUNNING?"Lädt · "+GeckoDownloadPolicy.progress(bytes,total):
                s==State.SAVING?"Wird gespeichert":s==State.COMPLETE?"Fertig · "+GeckoDownloadPolicy.bytes(bytes):
                s==State.CANCELLED?"Abgebrochen":"Fehlgeschlagen · keine fertige Datei";
            return name+"\n"+info;
        }
    }

    private final Context app;
    private final ContentResolver resolver;
    private final SharedPreferences prefs;
    private final List<Job> jobs=new ArrayList<>();
    private final Set<String> pending=new HashSet<>();
    private final ExecutorService worker=Executors.newFixedThreadPool(2),closer=Executors.newSingleThreadExecutor();
    private volatile boolean closed;
    GeckoDownloads(Context context){
        app=context.getApplicationContext();resolver=app.getContentResolver();prefs=app.getSharedPreferences("gecko-downloads-v1",Context.MODE_PRIVATE);
        try{
            String raw=prefs.getString("complete","[]");
            if(raw!=null&&raw.length()<1000000){
                JSONArray a=new JSONArray(raw);
                for(int i=0;i<Math.min(a.length(),128);i++){
                    JSONObject v=a.optJSONObject(i);if(v==null)continue;Uri uri=Uri.parse(v.optString("uri",""));
                    String name=GeckoDownloadPolicy.safeName(v.optString("name",""));
                    long bytes=v.optLong("bytes",-1);
                    if(!ownDownloadUri(uri)||name==null||!GeckoDownloadPolicy.complete(bytes,-1))continue;
                    Job j=new Job(name,GeckoDownloadPolicy.mime(v.optString("mime",""),name),bytes,null);j.uri=uri;j.bytes=bytes;j.state.set(State.COMPLETE);jobs.add(j);
                }
            }
            Set<String> previous=prefs.getStringSet("pending",null);
            if(previous!=null&&previous.size()<=128)for(String value:previous)if(ownDownloadUri(Uri.parse(value)))pending.add(value);
        }catch(Exception ignored){}
        if(supported()){List<String> abandoned=new ArrayList<>(pending);worker.execute(()->cleanupAbandoned(abandoned));}
    }
    static boolean supported(){return Build.VERSION.SDK_INT>=29;}
    private static boolean ownDownloadUri(Uri uri){
        if(uri==null||!"content".equals(uri.getScheme())||!"media".equals(uri.getAuthority())||uri.getQuery()!=null||uri.getFragment()!=null)return false;
        List<String> p=uri.getPathSegments();
        return p.size()==3&&(p.get(0).equals("external")||p.get(0).equals("external_primary"))&&p.get(1).equals("downloads")&&p.get(2).matches("[0-9]+");
    }
    synchronized List<Job> snapshot(){return new ArrayList<>(jobs);}
    synchronized boolean listedComplete(Job job){
        return !closed&&job!=null&&jobs.contains(job)&&job.state.get()==State.COMPLETE&&ownDownloadUri(job.uri);
    }
    boolean apkReady(Job job){
        if(!listedComplete(job)||!GeckoDownloadPolicy.isApk(job.name,job.mime))return false;
        // Never hand the installer a pending, deleted, moved-to-other-owner or shortened row.
        try(Cursor row=resolver.query(job.uri,new String[]{MediaStore.MediaColumns.SIZE,MediaStore.MediaColumns.IS_PENDING,
            MediaStore.MediaColumns.OWNER_PACKAGE_NAME},null,null,null)){
            return row!=null&&row.moveToFirst()&&!row.isNull(0)&&!row.isNull(1)
                &&GeckoDownloadPolicy.apkReady(row.getLong(0),job.bytes,row.getInt(1)!=0,app.getPackageName().equals(row.getString(2)));
        }catch(Exception e){return false;}
    }
    synchronized boolean canStart(){
        if(closed||!supported()||jobs.size()>=128)return false;
        int n=0;for(Job j:jobs){State state=j.state.get();if(state==State.RUNNING||state==State.SAVING)n++;}
        return n<2;
    }
    synchronized boolean start(String name,String mime,long length,InputStream input){
        return start(name,mime,length,input,GeckoDownloadPolicy.HARD_LIMIT);
    }
    synchronized boolean start(String name,String mime,long length,InputStream input,long limit){
        if(input==null||!canStart()||limit<=0||limit>GeckoDownloadPolicy.HARD_LIMIT||length < -1||length>limit)return false;
        Job job=new Job(name,mime,length,input,limit);jobs.add(0,job);
        try{worker.execute(()->transfer(job));return true;}catch(RejectedExecutionException e){jobs.remove(job);return false;}
    }
    void discard(InputStream input){
        if(input==null)return;
        Runnable close=()->{try{input.close();}catch(Exception ignored){}};
        try{closer.execute(close);}catch(RejectedExecutionException e){new Thread(close,"gecko-close-response").start();}
    }
    void cancel(Job job){
        if(job.state.compareAndSet(State.RUNNING,State.CANCELLED))discard(job.input);
    }
    synchronized void remove(Job job){
        State state=job.state.get();if(state==State.RUNNING||state==State.SAVING)return;
        jobs.remove(job);saveCompleted();
    }
    private synchronized boolean track(Uri uri){
        pending.add(uri.toString());
        return prefs.edit().putStringSet("pending",new HashSet<>(pending)).commit();
    }
    private synchronized void untrack(Uri uri){
        pending.remove(uri.toString());
        prefs.edit().putStringSet("pending",new HashSet<>(pending)).apply();
    }
    private void cleanupAbandoned(List<String> abandoned){
        // Snapshot taken in constructor before accepting transfers; only our own pending rows.
        for(String value:abandoned){
            Uri uri=Uri.parse(value);
            try(Cursor c=resolver.query(uri,new String[]{MediaStore.MediaColumns.IS_PENDING,MediaStore.MediaColumns.OWNER_PACKAGE_NAME},null,null,null)){
                if(c==null)continue;
                if(!c.moveToFirst()){untrack(uri);continue;}
                boolean isPending=c.getInt(0)==1,ours=app.getPackageName().equals(c.getString(1));
                if(isPending&&ours){if(resolver.delete(uri,null,null)>0)untrack(uri);}
                else if(!isPending||!ours)untrack(uri);
            }catch(Exception ignored){}
        }
    }
    private String displayName(Uri uri,String fallback){
        try(Cursor c=resolver.query(uri,new String[]{MediaStore.MediaColumns.DISPLAY_NAME},null,null,null)){
            if(c!=null&&c.moveToFirst()){
                String name=GeckoDownloadPolicy.safeName(c.getString(0));if(name!=null)return name;
            }
        }catch(Exception ignored){}
        return fallback;
    }
    private void transfer(Job job){
        Uri dst=null;boolean published=false;
        try{
            if(job.state.get()!=State.RUNNING||closed)throw new IOException("cancelled");
            // Insert a new row; never select an existing row or path for overwriting.
            ContentValues values=new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME,job.name);
            values.put(MediaStore.MediaColumns.MIME_TYPE,job.mime);
            values.put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/");
            values.put(MediaStore.MediaColumns.IS_PENDING,1);
            dst=resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);
            if(!ownDownloadUri(dst))throw new IOException("invalid destination");
            if(!track(dst))throw new IOException("could not track pending destination");
            job.uri=dst;job.name=displayName(dst,job.name);
            try(InputStream in=job.input;OutputStream out=resolver.openOutputStream(dst,"w")){
                if(in==null||out==null)throw new IOException("stream");
                byte[] buffer=new byte[65536];int n;
                while((n=in.read(buffer))!=-1){
                    if(closed||job.state.get()!=State.RUNNING)throw new IOException("cancelled");
                    if(n==0)continue;
                    if(job.bytes>job.limit-n)throw new IOException("limit");
                    out.write(buffer,0,n);job.bytes+=n;
                }
                out.flush();
            }
            if(job.bytes>job.limit||!GeckoDownloadPolicy.complete(job.bytes,job.total))throw new IOException("length");
            if(closed||!job.state.compareAndSet(State.RUNNING,State.SAVING))throw new IOException("cancelled");
            ContentValues done=new ContentValues();done.put(MediaStore.MediaColumns.IS_PENDING,0);
            if(resolver.update(dst,done,null,null)!=1)throw new IOException("publish");
            published=true;job.state.set(State.COMPLETE);
            untrack(dst);saveCompleted();
        }catch(Exception ignored){
            if(job.state.get()!=State.CANCELLED)job.state.set(State.FAILED);
        }finally{
            InputStream in=job.input;job.input=null;if(in!=null)try{in.close();}catch(Exception ignored){}
            if(dst!=null&&ownDownloadUri(dst)&&!published){
                try{resolver.delete(dst,null,null);untrack(dst);}catch(Exception ignored){}
                job.uri=null;
            }
        }
    }
    private synchronized void saveCompleted(){
        try{
            JSONArray a=new JSONArray();for(Job j:jobs){
                if(j.state.get()==State.COMPLETE&&ownDownloadUri(j.uri))a.put(new JSONObject().put("name",j.name).put("mime",j.mime).put("bytes",j.bytes).put("uri",j.uri.toString()));
            }
            prefs.edit().putString("complete",a.toString()).apply();
        }catch(Exception ignored){}
    }
    void shutdown(){
        closed=true;for(Job j:snapshot())cancel(j);
        worker.shutdown();closer.shutdown();
    }
}
