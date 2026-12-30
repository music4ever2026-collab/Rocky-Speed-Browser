package de.firetvstick2k2.rockyspeedbrowser;

import java.util.Locale;

final class DownloadOpenPolicy {
    static final String APK_MIME="application/vnd.android.package-archive";
    private DownloadOpenPolicy(){}
    static boolean isApk(String name,String mime){
        String type=mime==null?"":mime.split(";",2)[0].trim().toLowerCase(Locale.ROOT);
        if(APK_MIME.equals(type))return true;
        return (type.isEmpty()||"application/octet-stream".equals(type)||"binary/octet-stream".equals(type))
            &&name!=null&&name.toLowerCase(Locale.ROOT).endsWith(".apk");
    }
}
