package de.firetvstick2k2.rockyspeedbrowser.gecko;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import org.mozilla.geckoview.GeckoSession;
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

/** Process-local owner of explicitly confirmed, already-open Gecko response streams. */
final class GeckoDownloads {
    enum State { RUNNING, SAVING, COMPLETE, FAILED, CANCELLED }
    static final class Job {
        volatile String name;
        final String mime;
        final long total,limit;
        volatile long bytes;
        volatile Uri uri;
        volatile InputStream input;
        volatile GeckoSession owner;
        volatile String failure="Datenübertragung unterbrochen";
        final GeckoTransferLifetime lifetime=new GeckoTransferLifetime();
        final AtomicReference<State> state=new AtomicReference<>(State.RUNNING);
        Job(String n,String m,long length,InputStream stream){this(n,m,length,stream,GeckoDownloadPolicy.HARD_LIMIT);}
        Job(String n,String m,long length,InputStream stream,long maxBytes){name=n;mime=m;total=length;input=stream;limit=maxBytes;}
        String label(){
            State s=state.get();String info=s==State.RUNNING?(lifetime.waiting()?"Wird gestartet":"Lädt · "+GeckoDownloadPolicy.progress(bytes,total)):
                s==State.SAVING?"Wird gespeichert":s==State.COMPLETE?"Fertig · "+GeckoDownloadPolicy.bytes(bytes):
                s==State.CANCELLED?"Abgebrochen":"Fehlgeschlagen · "+failure+" · keine fertige Datei";
            return name+"\n"+info;
        }
    }

    private final Context app;
    private final ContentResolver resolver;
    private final SharedPreferences prefs;
    private final List<Job> jobs=new ArrayList<>();
    private final Set<String> pending=new HashSet<>();
    private final ExecutorService worker=Executors.newFixedThreadPool(2),closer=Executors.newSingleThreadExecutor();
    private static GeckoDownloads instance;
    static synchronized GeckoDownloads get(Context context){
        if(instance==null)instance=new GeckoDownloads(context.getApplicationContext());
        return instance;
    }
    private final Handler ui=new Handler(Looper.getMainLooper());
    // Access only on the main looper: counts ensure one finished transfer cannot deboost another.
    private final java.util.IdentityHashMap<GeckoSession,Integer> priorities=new java.util.IdentityHashMap<>();
    // Detached transfer owners survive Activity recreation, but cannot open new pages or prompts.
    private final Set<GeckoSession> retired=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private GeckoDownloads(Context context){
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
                    Job j=new Job(name,GeckoDownloadPolicy.mime(v.optString("mime",""),name),bytes,null);j.uri=uri;j.bytes=bytes;j.state.set(State.COMPLETE);j.lifetime.finish();jobs.add(j);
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
        return job!=null&&jobs.contains(job)&&job.state.get()==State.COMPLETE&&ownDownloadUri(job.uri);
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
        return supported()&&jobs.size()<128&&activeCount()<2;
    }
    synchronized int activeCount(){
        int n=0;for(Job j:jobs)if(j.lifetime.outstanding())n++;return n;
    }
    synchronized boolean ownsSession(GeckoSession session){
        if(session==null)return false;
        for(Job j:jobs)if(j.owner==session&&j.lifetime.outstanding())return true;return false;
    }
    int retiredSessionCount(){return retired.size();} // main looper only
    boolean retireSession(GeckoSession session){
        if(!ownsSession(session)||!session.isOpen())return false;
        retired.add(session);
        try{
            session.setScrollDelegate(null);session.setProgressDelegate(null);
            session.setNavigationDelegate(new GeckoSession.NavigationDelegate(){
                @Override public org.mozilla.geckoview.GeckoResult<org.mozilla.geckoview.AllowOrDeny> onLoadRequest(GeckoSession s,LoadRequest r){return org.mozilla.geckoview.GeckoResult.deny();}
                @Override public org.mozilla.geckoview.GeckoResult<GeckoSession> onNewSession(GeckoSession s,String uri){return org.mozilla.geckoview.GeckoResult.fromValue(null);}
            });
            session.setContentDelegate(new GeckoSession.ContentDelegate(){
                @Override public void onExternalResponse(GeckoSession s,org.mozilla.geckoview.WebResponse response){if(response!=null)discard(response.body);}
                @Override public void onCrash(GeckoSession s){failSession(s,"Gecko-Sitzung abgestürzt");}
                @Override public void onKill(GeckoSession s){failSession(s,"Gecko-Sitzung beendet");}
            });
            session.setPermissionDelegate(new GeckoSession.PermissionDelegate(){
                @Override public void onAndroidPermissionsRequest(GeckoSession s,String[] permissions,Callback callback){callback.reject();}
                @Override public org.mozilla.geckoview.GeckoResult<Integer> onContentPermissionRequest(GeckoSession s,ContentPermission permission){return org.mozilla.geckoview.GeckoResult.fromValue(ContentPermission.VALUE_DENY);}
                @Override public void onMediaPermissionRequest(GeckoSession s,String uri,MediaSource[] video,MediaSource[] audio,MediaCallback callback){callback.reject();}
            });
            session.setPromptDelegate(new GeckoSession.PromptDelegate(){});
            session.setFocused(false);
            return true;
        }catch(RuntimeException e){retired.remove(session);failSession(session,"Gecko-Sitzung konnte nicht erhalten werden");return false;}
    }
    synchronized void failSession(GeckoSession session,String reason){
        for(Job job:jobs)if(job.owner==session&&job.state.compareAndSet(State.RUNNING,State.FAILED)){job.failure=reason;stopStream(job);}
    }
    // Called only on the main UI thread from the explicit "Speichern" button.
    synchronized boolean start(String name,String mime,long length,InputStream input,long limit,GeckoSession owner){
        if(Looper.myLooper()!=Looper.getMainLooper()||input==null||!canStart()||limit<=0||limit>GeckoDownloadPolicy.HARD_LIMIT||length < -1||length>limit)return false;
        Job job=new Job(name,mime,length,input,limit);job.owner=owner;jobs.add(0,job);
        retainPriority(owner);
        try{
            app.startForegroundService(new Intent(app,GeckoDownloadService.class));
            return true;
        }catch(RuntimeException e){
            jobs.remove(job);job.lifetime.finish();releasePriority(job);return false;
        }
    }
    private void retainPriority(GeckoSession owner){
        if(owner==null)return;
        int count=priorities.getOrDefault(owner,0);priorities.put(owner,count+1);
        if(count==0&&owner.isOpen())try{owner.setPriorityHint(GeckoSession.PRIORITY_HIGH);}catch(RuntimeException ignored){}
    }
    private void releasePriority(Job job){
        GeckoSession owner=job.owner;job.owner=null;if(owner==null)return;
        int count=priorities.getOrDefault(owner,0);
        if(count>1)priorities.put(owner,count-1);
        else{
            priorities.remove(owner);
            if(retired.remove(owner)){if(owner.isOpen())try{owner.close();}catch(RuntimeException ignored){}}
            else if(owner.isOpen())try{owner.setPriorityHint(GeckoSession.PRIORITY_DEFAULT);}catch(RuntimeException ignored){}
        }
    }
    private void finish(Job job){
        if(job.lifetime.finish())ui.post(()->releasePriority(job));
    }
    // Service calls this only after successfully promoting itself to foreground.
    synchronized void activateWaiting(){
        for(Job job:jobs){
            if(job.state.get()!=State.RUNNING||!job.lifetime.begin())continue;
            try{worker.execute(()->transfer(job));}
            catch(RejectedExecutionException e){
                job.failure="Download-Dienst nicht verfügbar";job.state.set(State.FAILED);
                discard(job.input);job.input=null;finish(job);
            }
        }
    }
    synchronized void failActive(String reason){
        for(Job job:jobs){
            if(job.state.compareAndSet(State.RUNNING,State.FAILED)){
                job.failure=reason;stopStream(job);
            }
        }
    }
    private void stopStream(Job job){
        discard(job.input);
        if(job.lifetime.finishWaiting()){job.input=null;ui.post(()->releasePriority(job));}
    }
    void discard(InputStream input){
        if(input==null)return;
        Runnable close=()->{try{input.close();}catch(Exception ignored){}};
        try{closer.execute(close);}catch(RejectedExecutionException e){new Thread(close,"gecko-close-response").start();}
    }
    synchronized void cancel(Job job){
        if(jobs.contains(job)&&job.state.compareAndSet(State.RUNNING,State.CANCELLED))stopStream(job);
    }
    synchronized void remove(Job job){
        if(!GeckoDownloadPolicy.removable(job.state.get().name(),job.lifetime.outstanding()))return;
        jobs.remove(job);saveCompleted();
    }
    synchronized int clearFinished(){
        int before=jobs.size();jobs.removeIf(j->GeckoDownloadPolicy.removable(j.state.get().name(),j.lifetime.outstanding()));
        if(before!=jobs.size())saveCompleted();return before-jobs.size();
    }
    synchronized GeckoDownloadNotice progressNotice(){
        List<GeckoDownloadNotice.Entry> active=new ArrayList<>();
        for(Job j:jobs)if(j.lifetime.outstanding()){
            State state=j.state.get();active.add(new GeckoDownloadNotice.Entry(j.bytes,j.total,state==State.RUNNING&&!j.lifetime.waiting()));
        }
        return GeckoDownloadNotice.aggregate(active);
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
        Uri dst=null;boolean published=false;String phase="Datei konnte nicht angelegt werden";
        try{
            if(job.state.get()!=State.RUNNING)throw new IOException("cancelled");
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
            phase="Datenübertragung oder Schreiben unterbrochen";
            try(InputStream in=job.input;OutputStream out=resolver.openOutputStream(dst,"w")){
                if(in==null||out==null)throw new IOException("stream");
                byte[] buffer=new byte[65536];
                for(;;){
                    if(job.state.get()!=State.RUNNING)throw new IOException("cancelled");
                    phase="Netzwerk oder Gecko-Datenstrom unterbrochen";
                    int n=in.read(buffer);if(n<0)break;
                    if(job.state.get()!=State.RUNNING)throw new IOException("cancelled");
                    if(n==0)continue;
                    if(job.bytes>job.limit-n){phase="Dateigrößenlimit erreicht";throw new IOException("limit");}
                    phase="Schreiben auf Android-Speicher unterbrochen";out.write(buffer,0,n);job.bytes+=n;
                }
                phase="Schreiben auf Android-Speicher unterbrochen";out.flush();
            }
            phase="Übertragung unvollständig (Dateigröße stimmt nicht)";
            if(job.bytes>job.limit||!GeckoDownloadPolicy.complete(job.bytes,job.total))throw new IOException("length");
            if(!job.state.compareAndSet(State.RUNNING,State.SAVING))throw new IOException("cancelled");
            phase="Datei konnte nicht fertig gespeichert werden";
            ContentValues done=new ContentValues();done.put(MediaStore.MediaColumns.IS_PENDING,0);
            if(resolver.update(dst,done,null,null)!=1)throw new IOException("publish");
            published=true;job.state.set(State.COMPLETE);
            untrack(dst);saveCompleted();
        }catch(Exception error){
            if(job.state.compareAndSet(State.RUNNING,State.FAILED)||job.state.compareAndSet(State.SAVING,State.FAILED))
                job.failure=GeckoDownloadPolicy.failureReason(error,phase);
        }finally{
            InputStream in=job.input;job.input=null;if(in!=null)try{in.close();}catch(Exception ignored){}
            if(dst!=null&&ownDownloadUri(dst)&&!published){
                try{if(resolver.delete(dst,null,null)>0)untrack(dst);}catch(Exception ignored){}
                job.uri=null;
            }
            finish(job);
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
}
