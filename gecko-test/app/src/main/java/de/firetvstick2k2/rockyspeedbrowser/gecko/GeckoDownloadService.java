package de.firetvstick2k2.rockyspeedbrowser.gecko;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

/** Visible, non-sticky service for already-confirmed live Gecko response streams only. */
public final class GeckoDownloadService extends Service {
    private static final String CHANNEL="gecko_confirmed_downloads";
    private static final int NOTICE=3817;
    private static final long WAKE_LIMIT_MS=2L*60*60*1000;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private GeckoDownloads downloads;
    private PowerManager.WakeLock wakeLock;
    private boolean stoppingIdle;
    private int latestId;
    private final Runnable tick=this::checkIdle;

    @Override public IBinder onBind(Intent intent){return null;}
    @Override public void onCreate(){
        super.onCreate();downloads=GeckoDownloads.get(this);
    }
    static boolean notificationsBlocked(NotificationManager manager){
        NotificationChannel c=manager.getNotificationChannel(CHANNEL);
        return c!=null&&c.getImportance()==NotificationManager.IMPORTANCE_NONE;
    }
    private Notification notice(GeckoDownloadNotice progress){
        NotificationManager manager=getSystemService(NotificationManager.class);
        NotificationChannel channel=new NotificationChannel(CHANNEL,"Dateidownloads",NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("Nur ausdrücklich bestätigte laufende Downloads");
        channel.setShowBadge(false);manager.createNotificationChannel(channel);
        Intent open=new Intent(this,GeckoTestActivity.class).setAction(Intent.ACTION_MAIN).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent target=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder builder=new Notification.Builder(this,CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Rocky Gecko · "+Math.max(1,progress.count)+" Download"+(progress.count>1?"s":""))
            .setContentText(progress.label())
            .setProgress(100,progress.percent,progress.indeterminate)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setVisibility(Notification.VISIBILITY_SECRET)
            .setContentIntent(target).setOnlyAlertOnce(true).setOngoing(true).setShowWhen(false);
        if(Build.VERSION.SDK_INT>=31)builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        return builder.build();
    }
    private void acquireWakeLock(){
        // A foreground service is not a CPU wake lock. Use the already merged Gecko WAKE_LOCK
        // permission only while the user-confirmed work is outstanding, with a hard timeout.
        if(downloads.activeCount()==0)return;
        try{
            if(wakeLock==null){PowerManager pm=getSystemService(PowerManager.class);if(pm==null)return;
                wakeLock=pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"RockyGecko:ConfirmedDownloads");wakeLock.setReferenceCounted(false);}
            if(!wakeLock.isHeld())wakeLock.acquire(WAKE_LIMIT_MS);
        }catch(RuntimeException ignored){/* A denied wake lock must not abort the stream. */}
    }
    private void releaseWakeLock(){
        if(wakeLock!=null)try{if(wakeLock.isHeld())wakeLock.release();}catch(RuntimeException ignored){}
        wakeLock=null;
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        latestId=startId;stoppingIdle=false;
        try{
            Notification notification=notice(downloads.progressNotice());
            if(Build.VERSION.SDK_INT>=29)startForeground(NOTICE,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            else startForeground(NOTICE,notification);
            acquireWakeLock();
            downloads.activateWaiting();checkIdle();
        }catch(RuntimeException e){
            downloads.failActive("Hintergrunddienst konnte nicht gestartet werden");
            stopNow();
        }
        // Never re-create a download or re-request a remote URL after process death.
        return START_NOT_STICKY;
    }
    private void checkIdle(){
        ui.removeCallbacks(tick);
        GeckoDownloadNotice progress=downloads.progressNotice();
        if(progress.count==0){stoppingIdle=true;stopNow();return;}
        // Optional notification permission/channel: inability to update the visible notice
        // never fails an already running job. No filenames or URL data in the status bar.
        try{NotificationManager manager=getSystemService(NotificationManager.class);
            if(manager!=null&&manager.areNotificationsEnabled()&&!notificationsBlocked(manager))manager.notify(NOTICE,notice(progress));
        }catch(RuntimeException ignored){}
        ui.postDelayed(tick,1000);
    }
    private void stopNow(){
        ui.removeCallbacks(tick);releaseWakeLock();stopForeground(STOP_FOREGROUND_REMOVE);stopSelfResult(latestId);
    }
    @Override public void onTimeout(int startId,int fgsType){
        downloads.failActive("Android-Hintergrundzeit abgelaufen");
        ui.removeCallbacks(tick);releaseWakeLock();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
    }
    @Override public void onDestroy(){
        ui.removeCallbacks(tick);releaseWakeLock();
        if(!stoppingIdle&&downloads!=null)downloads.failActive("Android hat den Hintergrunddienst beendet");
        stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();
    }
}
