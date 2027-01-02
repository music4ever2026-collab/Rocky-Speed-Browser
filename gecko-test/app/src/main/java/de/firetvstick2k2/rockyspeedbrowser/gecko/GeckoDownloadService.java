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

/** Visible, non-sticky service for already-confirmed live Gecko response streams only. */
public final class GeckoDownloadService extends Service {
    private static final String CHANNEL="gecko_confirmed_downloads";
    private static final int NOTICE=3817;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private GeckoDownloads downloads;
    private boolean stoppingIdle;
    private int latestId;
    private final Runnable tick=this::checkIdle;

    @Override public IBinder onBind(Intent intent){return null;}
    @Override public void onCreate(){
        super.onCreate();downloads=GeckoDownloads.get(this);
    }
    private Notification notice(){
        NotificationManager manager=getSystemService(NotificationManager.class);
        NotificationChannel channel=new NotificationChannel(CHANNEL,"Dateidownloads",NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("Nur ausdrücklich bestätigte laufende Downloads");
        channel.setShowBadge(false);manager.createNotificationChannel(channel);
        Intent open=new Intent(this,GeckoTestActivity.class).setAction(Intent.ACTION_MAIN).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent target=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder builder=new Notification.Builder(this,CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Rocky Gecko · Download")
            .setContentText("Bestätigte Dateien werden gespeichert")
            .setVisibility(Notification.VISIBILITY_SECRET)
            .setContentIntent(target).setOnlyAlertOnce(true).setOngoing(true);
        if(Build.VERSION.SDK_INT>=31)builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        return builder.build();
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        latestId=startId;stoppingIdle=false;
        try{
            Notification notification=notice();
            if(Build.VERSION.SDK_INT>=29)startForeground(NOTICE,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            else startForeground(NOTICE,notification);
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
        if(downloads.activeCount()==0){stoppingIdle=true;stopNow();}
        else ui.postDelayed(tick,500);
    }
    private void stopNow(){
        ui.removeCallbacks(tick);stopForeground(STOP_FOREGROUND_REMOVE);stopSelfResult(latestId);
    }
    @Override public void onTimeout(int startId,int fgsType){
        downloads.failActive("Android-Hintergrundzeit abgelaufen");
        ui.removeCallbacks(tick);stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
    }
    @Override public void onDestroy(){
        ui.removeCallbacks(tick);
        if(!stoppingIdle&&downloads!=null)downloads.failActive("Android hat den Hintergrunddienst beendet");
        stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();
    }
}
