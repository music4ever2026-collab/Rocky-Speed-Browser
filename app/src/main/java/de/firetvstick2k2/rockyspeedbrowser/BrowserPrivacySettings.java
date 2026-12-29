package de.firetvstick2k2.rockyspeedbrowser;

import android.content.Context;
import android.content.SharedPreferences;

/** Browser-local preferences; never reads or exports WebView cookie contents. */
final class BrowserPrivacySettings {
    private static final String HISTORY="record_history", COOKIES="accept_cookies", AUTOFILL="system_autofill";
    private final SharedPreferences prefs;
    BrowserPrivacySettings(Context context){this(context.getSharedPreferences("rocky-browser-privacy",Context.MODE_PRIVATE));}
    BrowserPrivacySettings(SharedPreferences preferences){prefs=preferences;}
    private boolean read(String key){
        try{return prefs.getBoolean(key,true);}catch(ClassCastException e){return false;}
    }
    boolean recordHistory(){return read(HISTORY);}
    boolean acceptCookies(){return read(COOKIES);}
    boolean systemAutofill(){return read(AUTOFILL);}
    void setRecordHistory(boolean value){prefs.edit().putBoolean(HISTORY,value).apply();}
    void setAcceptCookies(boolean value){prefs.edit().putBoolean(COOKIES,value).apply();}
    void setSystemAutofill(boolean value){prefs.edit().putBoolean(AUTOFILL,value).apply();}
}
