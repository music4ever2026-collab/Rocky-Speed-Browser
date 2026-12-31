package de.firetvstick2k2.rockyspeedbrowser;

import android.app.DownloadManager;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import org.json.JSONObject;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Native Downloads for default; explicitly selected local SAF folder for custom destinations. */
final class DownloadDestinations {
    static final int WAITING=0,COPYING=1,DONE=2,ERROR=3;
    private static final String JOB="target_",FOLDER="folder_uri",LABEL="folder_label",STAGING="rocky-staging";
    private static DownloadDestinations instance;
    static synchronized DownloadDestinations get(Context context){if(instance==null)instance=new DownloadDestinations(context.getApplicationContext());return instance;}
    private final Context context;private final SharedPreferences prefs;private final ContentResolver resolver;
    private final ThreadPoolExecutor executor=new ThreadPoolExecutor(0,1,20,TimeUnit.SECONDS,new LinkedBlockingQueue<>());
    private final AtomicBoolean busy=new AtomicBoolean();
    private DownloadDestinations(Context c){context=c;prefs=c.getSharedPreferences("rocky-downloads",Context.MODE_PRIVATE);resolver=c.getContentResolver();}
    static final class Folder {
        final String uri,label;
        Folder(String u,String l){uri=u;label=l;}
        boolean custom(){return !uri.isEmpty();}
    }
    static final class Job {
        final long id,size;final int state;final String tree,label,name,mime,document;
        Job(long id,Folder folder,String name,String mime,int state,String document,long size){this.id=id;tree=folder.uri;label=folder.label;this.name=name;this.mime=mime;this.state=state;this.document=document;this.size=size;}
        Job next(int state,String document,long size){return new Job(id,new Folder(tree,label),name,mime,state,document,size);}
    }
    synchronized String index(){try{return prefs.getString("ids","");}catch(ClassCastException e){return "";}}
    synchronized Folder current(){try{return new Folder(prefs.getString(FOLDER,""),prefs.getString(LABEL,"Downloads (Standard)"));}catch(ClassCastException e){return new Folder("","Downloads (Standard)");}}
    private static boolean local(Uri u){return u!=null&&DownloadTransferPolicy.localProvider(u.getScheme(),u.getAuthority());}
    private boolean hasGrant(Uri u){
        if(!local(u)||!DocumentsContract.isTreeUri(u))return false;
        for(UriPermission permission:resolver.getPersistedUriPermissions())if(permission.getUri().equals(u)&&permission.isReadPermission()&&permission.isWritePermission())return true;
        return false;
    }
    boolean usable(Folder f){try{return !f.custom()||hasGrant(Uri.parse(f.uri));}catch(Exception e){return false;}}
    synchronized void choose(Uri u,int flags)throws Exception{
        if(!local(u)||!DocumentsContract.isTreeUri(u)||u.toString().length()>4096)throw new IOException("Nur lokaler Geräteordner");
        int both=Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
        if((flags&both)!=both)throw new IOException("Kein Lese-/Schreibzugriff");
        Folder old=current();boolean existed=hasGrant(u);
        resolver.takePersistableUriPermission(u,both);
        try{
            if(!hasGrant(u))throw new IOException("Dauerhafte Ordnerfreigabe fehlt");
            Uri dir=DocumentsContract.buildDocumentUriUsingTree(u,DocumentsContract.getTreeDocumentId(u));
            String title;
            try(Cursor c=resolver.query(dir,new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE,DocumentsContract.Document.COLUMN_FLAGS},null,null,null)){
                if(c==null||!c.moveToFirst()||!DocumentsContract.Document.MIME_TYPE_DIR.equals(c.getString(1))||(c.getInt(2)&DocumentsContract.Document.FLAG_DIR_SUPPORTS_CREATE)==0)throw new IOException("Ordner nicht beschreibbar");
                title=c.getString(0);if(title==null||title.trim().isEmpty())title="Gewählter Ordner";
                String docId=DocumentsContract.getTreeDocumentId(u);int colon=docId.indexOf(':');
                if(colon>=0&&colon+1<docId.length())title=(docId.startsWith("primary:")?"Interner Speicher":"SD-Speicher")+"/"+docId.substring(colon+1);
            }
            if(!prefs.edit().putString(FOLDER,u.toString()).putString(LABEL,title).commit())throw new IOException("Speicherung fehlgeschlagen");
        }catch(Exception e){if(!existed)try{resolver.releasePersistableUriPermission(u,both);}catch(Exception ignored){}throw e;}
        releaseUnused(old.uri);
    }
    synchronized boolean reset(){
        Folder old=current();if(!prefs.edit().remove(FOLDER).remove(LABEL).commit())return false;
        releaseUnused(old.uri);return true;
    }
    private void releaseUnused(String tree){
        if(tree.isEmpty()||tree.equals(current().uri))return;
        for(Job j:jobs())if(tree.equals(j.tree))return;
        try{resolver.releasePersistableUriPermission(Uri.parse(tree),Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);}catch(Exception ignored){}
    }
    synchronized Job job(long id){
        if(id<=0)return null;
        try{
            String raw=prefs.getString(JOB+id,"");if(raw.isEmpty()||raw.length()>24000)return null;
            JSONObject o=new JSONObject(raw);String tree=o.getString("tree"),name=o.getString("name"),doc=o.optString("doc","");
            if(!local(Uri.parse(tree))||!DocumentsContract.isTreeUri(Uri.parse(tree))||name.length()>140||name.contains("/")||name.contains("\\")||name.startsWith(".")||(!doc.isEmpty()&&!local(Uri.parse(doc))))return null;
            int state=o.getInt("state");if(state<WAITING||state>ERROR)return null;
            return new Job(id,new Folder(tree,o.getString("label")),name,o.optString("mime","application/octet-stream"),state,doc,o.optLong("size",-1));
        }catch(Exception e){return null;}
    }
    private String serialize(Job j)throws Exception{return new JSONObject().put("tree",j.tree).put("label",j.label).put("name",j.name).put("mime",j.mime).put("state",j.state).put("doc",j.document).put("size",j.size).toString();}
    synchronized List<Job> jobs(){
        List<Job> data=new ArrayList<>();for(String key:prefs.getAll().keySet())if(key.startsWith(JOB)){
            try{Job j=job(Long.parseLong(key.substring(JOB.length())));if(j!=null)data.add(j);}catch(NumberFormatException ignored){}
        }return data;
    }
    synchronized boolean canQueue(){int pending=0;for(Job j:jobs())if(j.state!=DONE)pending++;return DownloadTransferPolicy.canQueue(pending);}
    synchronized boolean remember(long id,Folder folder,String name,String mime){
        try{
            SharedPreferences.Editor edit=prefs.edit().putString("ids",DownloadIndex.add(index(),id));
            if(folder.custom())edit.putString(JOB+id,serialize(new Job(id,folder,name,mime!=null&&mime.matches("[a-zA-Z0-9.+-]{1,64}/[a-zA-Z0-9.+-]{1,64}")?mime:"application/octet-stream",WAITING,"",-1)));
            if(!edit.commit())return false;for(Job j:jobs())if(j.state==DONE)prune(j);return true;
        }catch(Exception e){return false;}
    }
    synchronized void forgetFromList(long id){
        prefs.edit().putString("ids",DownloadIndex.remove(index(),id)).apply();
        Job j=job(id);if(j!=null&&j.state==DONE){prefs.edit().remove(JOB+id).apply();releaseUnused(j.tree);}
    }
    synchronized void restorePending(){
        String ids=index();for(Job j:jobs())if(j.state!=DONE)ids=DownloadIndex.add(ids,j.id);
        prefs.edit().putString("ids",ids).apply();
    }
    /** User-requested recovery of active jobs hidden from Rocky's index; only app-owned DM rows.
     * This changes list metadata, never starts, cancels, resumes or removes a download. */
    int restoreActive()throws IOException{
        ArrayList<Long> active=new ArrayList<>();
        DownloadManager dm=(DownloadManager)context.getSystemService(Context.DOWNLOAD_SERVICE);
        try(Cursor c=dm.query(new DownloadManager.Query().setFilterByStatus(
            DownloadManager.STATUS_PENDING|DownloadManager.STATUS_RUNNING|DownloadManager.STATUS_PAUSED))){
            if(c==null)throw new IOException("Downloadliste nicht verfügbar");
            while(c.moveToNext()&&active.size()<DownloadIndex.LIMIT){
                long id=c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_ID));
                int status=c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                if(id>0&&DownloadStatusPolicy.active(status))active.add(id);
            }
        }
        synchronized(this){
            String old=index(),ids=old;int changed=0;
            // Keep the existing order for listed rows; restore previously hidden active IDs.
            for(long id:active)if(!DownloadIndex.read(ids).contains(id)){ids=DownloadIndex.add(ids,id);changed++;}
            if(!prefs.edit().putString("ids",ids).commit())throw new IOException("Liste konnte nicht gespeichert werden");
            return changed;
        }
    }
    synchronized boolean hasPending(){for(Job j:jobs())if(j.state!=DONE)return true;return false;}
    synchronized boolean hasWork(){for(Job j:jobs())if(j.state==WAITING||j.state==COPYING)return true;return false;}
    synchronized boolean retry(long id,Folder folder){
        Job j=job(id);if(j==null||j.state!=ERROR||!folder.custom()||!usable(folder))return false;
        if(!save(new Job(j.id,folder,j.name,j.mime,WAITING,"",-1)))return false;
        releaseUnused(j.tree);return true;
    }
    private synchronized boolean save(Job j){try{return prefs.edit().putString(JOB+j.id,serialize(j)).commit();}catch(Exception e){return false;}}
    /** Candidate names, not reservations: Android DownloadManager refuses existing destinations. */
    synchronized String availableName(Folder folder,String original)throws IOException{
        Set<String> used=new HashSet<>();
        if(folder.custom()){
            if(!usable(folder))throw new IOException("Zielordner nicht verfügbar");
            used.addAll(folderNames(Uri.parse(folder.uri)));
            File base=context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            if(base==null)throw new IOException("Zwischenspeicher fehlt");
            addFileNames(used,new File(base,STAGING));
            for(Job j:jobs())if(j.state!=DONE)used.add(j.name);
        }else{
            File dir=android.os.Build.VERSION.SDK_INT>=29?Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS):context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            if(dir==null)throw new IOException("Downloadordner fehlt");
            addFileNames(used,dir);
        }
        // Include pending own DownloadManager destinations even before the file appears on disk.
        DownloadManager dm=(DownloadManager)context.getSystemService(Context.DOWNLOAD_SERVICE);
        try(Cursor c=dm.query(new DownloadManager.Query())){
            if(c==null)throw new IOException("Downloadliste nicht verfügbar");
            int count=0;while(c.moveToNext()){
                if(++count>10000)throw new IOException("Zu viele Downloads für sichere Namenswahl");
                int status=c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                if(status!=DownloadManager.STATUS_FAILED||c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))==DownloadManager.ERROR_FILE_ALREADY_EXISTS){
                    String name=c.getString(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE));
                    if(name!=null)used.add(name);
                }
            }
        }
        return DownloadNames.available(original,used);
    }
    private static void addFileNames(Set<String> names,File dir)throws IOException{
        String[] files=dir.list();
        if(files!=null){if(files.length>10000)throw new IOException("Zu viele Dateien für sichere Namenswahl");Collections.addAll(names,files);}
    }
    private Set<String> folderNames(Uri tree)throws IOException{
        Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
        Set<String> names=new HashSet<>();
        try(Cursor c=resolver.query(children,new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME},null,null,null)){
            if(c==null)throw new IOException("Zielordner nicht lesbar");
            int count=0;while(c.moveToNext()){
                if(++count>10000)throw new IOException("Zu viele Zieldateien");
                String name=c.getString(0);if(name!=null)names.add(name);
            }
        }
        return names;
    }
    void stage(DownloadManager.Request request,String name)throws IOException{
        File base=context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if(base==null)throw new IOException("Zwischenspeicher fehlt");
        File dir=new File(base,STAGING);if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Zwischenspeicher nicht verfügbar");
        request.setDestinationInExternalFilesDir(context,Environment.DIRECTORY_DOWNLOADS,STAGING+"/"+name);
    }
    void pump(){
        if(!hasWork()||!busy.compareAndSet(false,true))return;
        executor.execute(()->{
            try{
                DownloadManager dm=(DownloadManager)context.getSystemService(Context.DOWNLOAD_SERVICE);
                for(Job j:jobs()){
                    if(j.state==DONE){prune(j);continue;}
                    // Only a prior interrupted process can leave COPYING while this single worker is idle.
                    if(j.state==COPYING){save(j.next(ERROR,"",-1));continue;}
                    if(j.state!=WAITING)continue;
                    try(Cursor c=dm.query(new DownloadManager.Query().setFilterById(j.id))){
                        if(c==null||!c.moveToFirst()){save(j.next(ERROR,"",-1));continue;}
                        int state=c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                        if(state==DownloadManager.STATUS_FAILED){save(j.next(ERROR,"",-1));continue;}
                        if(state!=DownloadManager.STATUS_SUCCESSFUL)continue;
                        long expected=c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                        String localUri=c.getString(c.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI));
                        transfer(dm,j,expected,localUri);
                    }catch(Exception e){save(j.next(ERROR,"",-1));}
                }
            }finally{busy.set(false);}
        });
    }
    private synchronized void prune(Job j){
        if(!DownloadIndex.read(index()).contains(j.id)){prefs.edit().remove(JOB+j.id).apply();releaseUnused(j.tree);}
    }
    private void transfer(DownloadManager dm,Job j,long expected,String localUri){
        Uri temporary=null; boolean renamed=false,committed=false;
        if(!usable(new Folder(j.tree,j.label))||!save(j.next(COPYING,"",-1))){save(j.next(ERROR,"",-1));return;}
        try{
            Uri tree=Uri.parse(j.tree),dir=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
            // An explicitly created partial document, unique name; never open a pre-existing user file for writing.
            String partial=j.name+"-"+UUID.randomUUID().toString().substring(0,8)+".rocky-part";
            temporary=DocumentsContract.createDocument(resolver,dir,"application/octet-stream",partial);
            if(!local(temporary))throw new IOException("Kein Zieldokument");
            DownloadTransferPolicy.Copy written,verified;
            try(InputStream in=new ParcelFileDescriptor.AutoCloseInputStream(dm.openDownloadedFile(j.id));OutputStream out=resolver.openOutputStream(temporary,"w")){
                if(out==null)throw new IOException("Kein Schreibzugriff");
                written=DownloadTransferPolicy.stream(in,out);
            }
            try(InputStream in=resolver.openInputStream(temporary)){if(in==null)throw new IOException("Kein Lesezugriff");verified=DownloadTransferPolicy.stream(in,null);}
            if(!DownloadTransferPolicy.validCopy(written,verified,expected))throw new IOException("Prüfsumme oder Länge abweichend");
            // Check again at publication time; another app may have created a file meanwhile.
            String finalName=DownloadNames.available(j.name,folderNames(tree));
            Uri result=DocumentsContract.renameDocument(resolver,temporary,finalName);
            if(!local(result))throw new IOException("Zieldatei konnte nicht benannt werden");
            renamed=true;
            try(InputStream in=resolver.openInputStream(result)){if(in==null||!DownloadTransferPolicy.validCopy(written,DownloadTransferPolicy.stream(in,null),expected))throw new IOException("Zieldatei nicht verifiziert");}
            String displayedName;
            try(Cursor c=resolver.query(result,new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME},null,null,null)){
                if(c==null||!c.moveToFirst())throw new IOException("Dateiname nicht verfügbar");
                displayedName=c.getString(0);
                if(!DownloadNames.valid(displayedName))throw new IOException("Dateiname ungültig");
            }
            Job done=new Job(j.id,new Folder(j.tree,j.label),displayedName,j.mime,DONE,result.toString(),written.bytes);
            if(!save(done))throw new IOException("Ziel konnte nicht registriert werden");
            committed=true;
            // Delete only the app-owned temporary DownloadManager stage after verified final copy and durable metadata.
            // Never call remove() for user files or when the user removes a list entry.
            try{
                File base=context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                Uri original=localUri==null?null:Uri.parse(localUri);
                if(base!=null&&original!=null&&"file".equals(original.getScheme())&&original.getPath()!=null&&
                    DownloadTransferPolicy.ownStage(base,STAGING,j.name,new File(original.getPath())))dm.remove(j.id);
            }catch(Exception ignored){}
            prune(done);
        }catch(Exception e){
            // Only our unpublished .rocky-part may be deleted. A renamed/published file or original is never removed on error.
            if(!renamed&&temporary!=null&&local(temporary))try{DocumentsContract.deleteDocument(resolver,temporary);}catch(Exception ignored){}
            if(!committed)save(j.next(ERROR,"",-1));
        }
    }
}
