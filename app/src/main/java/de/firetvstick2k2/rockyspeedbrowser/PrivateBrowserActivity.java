package de.firetvstick2k2.rockyspeedbrowser;

import android.app.Activity;
import android.app.Application;
import android.graphics.Color;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import android.webkit.*;
import androidx.webkit.WebStorageCompat;
import androidx.webkit.WebViewFeature;

/**
 * Independent, non-exported private HTTPS window. Runs only in :private_browser
 * and never calls normal browser stores. A fresh data wipe is a prerequisite.
 */
public final class PrivateBrowserActivity extends Activity {
    static final String SEARCH_ENGINE="search_engine";
    private static boolean directoryConfigured,sessionHeld;
    private final PrivateSessionState state=new PrivateSessionState();
    private WebView web;
    private EditText address;
    private LinearLayout root,content;
    private TextView status;
    private SearchEngine engine=SearchEngine.GOOGLE;
    private boolean ownsSession,dead;
    private int dp(int value){return (int)(getResources().getDisplayMetrics().density*value+.5f);}

    @Override public void onCreate(Bundle ignored){
        super.onCreate(ignored);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        // Fail closed before any WebView API if process isolation is not in effect.
        if(Build.VERSION.SDK_INT<28||!(getPackageName()+":private_browser").equals(Application.getProcessName())){
            unavailable("Privatmodus benötigt einen getrennten Android-WebView-Prozess.");return;
        }
        if(sessionHeld){unavailable("Das vorherige private Fenster wird noch bereinigt. Bitte etwas warten.");return;}
        sessionHeld=true;ownsSession=true;
        engine=SearchEngine.fromId(getIntent().getStringExtra(SEARCH_ENGINE));
        buildUi();
        try{
            if(!directoryConfigured){
                WebView.setDataDirectorySuffix("rocky_private");directoryConfigured=true;
            }
            if(!WebViewFeature.isFeatureSupported(WebViewFeature.DELETE_BROWSING_DATA)){
                unavailable("Die installierte Android System WebView unterstützt die notwendige Datenbereinigung noch nicht. Bitte aktualisieren.");return;
            }
            WebView.setWebContentsDebuggingEnabled(false);
            status.setText("Privates Fenster wird vorbereitet …");
            // Includes cookies, network cache, JavaScript storage and service workers.
            // No page is created until Android reports completion.
            WebStorageCompat.deleteBrowsingData(WebStorage.getInstance(),()->{
                if(!state.beforeDone()){releaseAndFinish();return;}
                if(dead||isFinishing()){closeSession();return;}
                createPrivateWeb();
            });
            root.postDelayed(()->{
                if(ownsSession&&!state.canBrowse()){closeSession();if(!dead&&!isFinishing()){toast("Bereinigung dauert länger. Der Privatmodus bleibt geschlossen.");finish();}}
            },15000);
        }catch(Exception|LinkageError failure){unavailable("Privater WebView-Speicher konnte nicht sicher vorbereitet werden.");}
    }
    private void buildUi(){
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(0xff020817);
        root.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        root.setSaveFromParentEnabled(false);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Insets i=insets.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout()|android.view.WindowInsets.Type.ime());
                v.setPadding(i.left,i.top,i.right,i.bottom);
            }else v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        status=new TextView(this);status.setPadding(dp(10),dp(8),dp(10),dp(8));status.setTextColor(0xff20bfff);status.setTextSize(15);
        root.addView(status);
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setPadding(dp(4),0,dp(4),dp(4));
        address=new EditText(this);address.setSingleLine(true);address.setHint("HTTPS-Adresse / Suche");address.setSaveEnabled(false);
        address.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);address.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        address.setOnEditorActionListener((v,action,event)->{if(action==EditorInfo.IME_ACTION_GO){navigate();return true;}return false;});
        row.addView(address,new LinearLayout.LayoutParams(0,-2,1));
        Button go=new Button(this);go.setText("Los");go.setAllCaps(false);go.setOnClickListener(v->navigate());row.addView(go);
        Button close=new Button(this);close.setText("✕");close.setContentDescription("Privates Fenster schließen");close.setOnClickListener(v->closeSession());row.addView(close);
        root.addView(row);
        content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);root.requestApplyInsets();
    }
    @SuppressWarnings("deprecation") private void createPrivateWeb(){
        if(!state.canBrowse()||dead)return;
        try{
            WebView w=new WebView(this);web=w;w.setBackgroundColor(Color.BLACK);w.setSaveEnabled(false);
            w.setSaveFromParentEnabled(false);w.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
            WebSettings s=w.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
            s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setSafeBrowsingEnabled(true);
            s.setJavaScriptCanOpenWindowsAutomatically(false);s.setSupportMultipleWindows(false);s.setMediaPlaybackRequiresUserGesture(true);
            s.setSaveFormData(false);s.setSavePassword(false);s.setCacheMode(WebSettings.LOAD_NO_CACHE);
            s.setUseWideViewPort(true);s.setLoadWithOverviewMode(true);s.setBuiltInZoomControls(true);s.setDisplayZoomControls(false);
            // Only private-process cookies: not copied from the regular browser.
            CookieManager.getInstance().setAcceptCookie(true);CookieManager.getInstance().setAcceptThirdPartyCookies(w,false);
            w.setWebViewClient(new WebViewClient(){
                @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !state.canBrowse()||r.isForMainFrame()&&!allowed(r.getUrl().toString());}
                @Override public boolean shouldOverrideUrlLoading(WebView v,String u){return !state.canBrowse()||!allowed(u);}
                @Override public void onPageStarted(WebView v,String url,android.graphics.Bitmap icon){
                    if(!state.canBrowse()||v!=web)return;
                    if(!allowed(url)){v.stopLoading();status.setText("PRIVAT · Nur HTTPS erlaubt");return;}
                    address.setText(url);status.setText("PRIVAT · HTTPS");
                }
                @Override public void onReceivedSslError(WebView v,SslErrorHandler h,SslError e){h.cancel();status.setText("PRIVAT · Zertifikatsfehler");}
                @Override public void onSafeBrowsingHit(WebView v,WebResourceRequest r,int type,SafeBrowsingResponse response){response.backToSafety(false);}
                @Override public void onReceivedHttpAuthRequest(WebView v,HttpAuthHandler handler,String host,String realm){handler.cancel();}
                @Override public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail detail){if(v==web)closeSession();return true;}
            });
            w.setWebChromeClient(new WebChromeClient(){
                @Override public void onPermissionRequest(PermissionRequest request){request.deny();}
                @Override public void onGeolocationPermissionsShowPrompt(String origin,GeolocationPermissions.Callback cb){cb.invoke(origin,false,false);}
                @Override public boolean onShowFileChooser(WebView v,ValueCallback<android.net.Uri[]> cb,FileChooserParams p){cb.onReceiveValue(null);return true;}
                @Override public boolean onConsoleMessage(ConsoleMessage m){return true;}
            });
            w.setDownloadListener((u,agent,disposition,mime,size)->toast("Downloads sind im privaten Fenster ausgeschaltet."));
            content.addView(w,new LinearLayout.LayoutParams(-1,-1));
            status.setText("PRIVAT · Beim Verlassen wird die Sitzung geschlossen");
        }catch(Exception|LinkageError e){toast("Privates Fenster konnte nicht geöffnet werden.");closeSession();}
    }
    private static boolean allowed(String u){return BrowserPolicy.webUri(u)!=null&&!BrowserPolicy.isHttp(u);}
    private void navigate(){
        WebView w=web;if(w==null||!state.canBrowse())return;
        String u=BrowserPolicy.address(address.getText().toString(),engine,false);
        if(!allowed(u)){toast("Im Privatmodus sind nur HTTPS-Adressen erlaubt.");return;}
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);address.clearFocus();w.loadUrl(u);
    }
    private void destroyPrivateWeb(){
        WebView w=web;web=null;if(w==null)return;
        if(w.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)w.getParent()).removeView(w);
        try{w.stopLoading();w.onPause();w.clearHistory();w.setWebChromeClient(null);w.setWebViewClient(new WebViewClient());}catch(Exception ignored){}
        try{w.destroy();}catch(Exception ignored){}
    }
    private void closeSession(){
        if(!ownsSession)return;
        boolean clear=state.requestClose();if(address!=null){address.setText("");address.setEnabled(false);}
        if(status!=null)status.setText("Private Sitzungsdaten werden bereinigt …");
        if(!clear){if(state.closed())releaseAndFinish();return;}
        destroyPrivateWeb();
        try{WebStorageCompat.deleteBrowsingData(WebStorage.getInstance(),()->{state.afterDone();releaseAndFinish();});}
        catch(Exception|LinkageError e){state.fail();toast("Bereinigung nicht bestätigt; vor dem nächsten Start wird erneut bereinigt.");releaseAndFinish();}
        if(root!=null)root.postDelayed(()->{
            if(ownsSession&&!state.closed()&&!dead){toast("Bereinigung läuft noch; vor der nächsten Sitzung wird erneut bereinigt.");finish();}
        },15000);
    }
    private void unavailable(String text){state.fail();toast(text);releaseAndFinish();}
    private void releaseAndFinish(){if(ownsSession){ownsSession=false;sessionHeld=false;}if(!dead&&!isFinishing())finish();}
    private void toast(String text){if(!dead)Toast.makeText(this,text,Toast.LENGTH_LONG).show();}
    @Override public void onBackPressed(){if(web!=null&&state.canBrowse()&&web.canGoBack()){web.goBack();return;}closeSession();}
    @Override protected void onPause(){if(web!=null)web.onPause();super.onPause();}
    @Override protected void onStop(){super.onStop();closeSession();}
    @Override protected void onDestroy(){dead=true;closeSession();super.onDestroy();}
}
