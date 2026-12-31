package de.firetvstick2k2.rockyspeedbrowser;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.InputType;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.*;
import android.widget.*;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public final class MainActivity extends Activity {
    private static final int BG=0xff020817, PANEL=0xff071a31, BLUE=0xff20bfff, TEXT=0xffeef6ff, MUTED=0xffa4bad0, WARN=0xffffc45d;
    private static final int FIRST_PICKER_REQUEST=1000, BOOKMARK_IMPORT_REQUEST=999, DOWNLOAD_FOLDER_REQUEST=998;
    private final ExecutorService bookmarkImportWorker=Executors.newSingleThreadExecutor();
    private boolean bookmarkImportBusy;
    private final List<Tab> tabs=new ArrayList<>();
    private final ThreadPoolExecutor sourceExecutor=new ThreadPoolExecutor(1,1,0L,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<>(1));
    private Future<?> sourceJob;
    private long sourceGeneration;
    private long webContextGeneration;
    private int selected=-1, nextId=1;
    private long tabAccessClock;
    private FrameLayout root, webHost;
    private PullRefreshHost pullHost;
    private LinearLayout chrome,compactRow,findBar;
    private EditText findText;
    private TextView findCount;
    private EditText address;
    private ScrollView addressSuggestions;
    private LinearLayout addressSuggestionRows;
    private boolean updatingAddress;
    private final Runnable suggestAddress=this::showAddressSuggestions;
    private TextView status;
    private ProgressBar progress;
    private Button tabCount,restoreToolbar;
    private BrowserStore store;
    private DownloadDestinations destinations;
    private final ExecutorService downloadUiWorker=Executors.newSingleThreadExecutor();
    private final android.os.Handler downloadUiHandler=new android.os.Handler(android.os.Looper.getMainLooper());
    private AlertDialog downloadDialog;
    private AlertDialog externalWebDialog;
    private Runnable downloadDialogTick;
    private final Runnable downloadPoll=new Runnable(){public void run(){if(foreground&&!destroyed&&destinations!=null&&destinations.hasWork()){destinations.pump();root.postDelayed(this,3000);}}};
    private BrowserPrivacySettings privacy;
    private CookieManager normalCookies;
    private static final CookiePersistence COOKIE_PERSISTENCE=new CookiePersistence(new ThreadPoolExecutor(0,1,20,TimeUnit.SECONDS,new LinkedBlockingQueue<>(),r->{Thread t=new Thread(r,"rocky-cookie-persistence");t.setDaemon(true);return t;}));
    private boolean clearingData;
    private long dataGeneration;
    private AlertDialog dataDialog;
    private BrowserSessionStore sessionStore;
    private String domScript="",desktopViewportScript="";
    private View customView;
    private Button pipButton;
    private boolean pipRequested,pipSession;
    private WebChromeClient.CustomViewCallback customCallback;
    private int oldSystemUi;
    private boolean oldFullscreen,oldKeepScreen;
    private ValueCallback<Uri[]> fileCallback;
    private Tab fileOwner;
    private long fileEpoch;
    private int nextPickerRequest=FIRST_PICKER_REQUEST, fileRequest=-1;
    private boolean destroyed,foreground;

    private final class Tab {
        final int id=nextId++;
        WebView web;
        String url="",title="Neuer Tab";
        long epoch,desktopReloadGeneration,lastUsed;
        boolean desktopReload;
        boolean desktop,loading,finished,failed,pendingRestore,autofillNavPending,autofillBlocked;
        androidx.webkit.UserAgentMetadata originalUaMetadata;
        androidx.webkit.ScriptHandler desktopViewportHandler;
        boolean desktopViewportUsed;
        int progress;
        final ArrayDeque<String> console=new ArrayDeque<>();
        final MediaCompatibility mediaCompatibility=new MediaCompatibility();
        final ReconnectPolicy.State reconnect=new ReconnectPolicy.State();
        Runnable reconnectTask;
        String reconnectNotice="";
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        // Built-in local Developer Tools need no system developer/debug flag.
        WebView.setWebContentsDebuggingEnabled(false);
        privacy=new BrowserPrivacySettings(this);store=new BrowserStore(this,privacy);sessionStore=new BrowserSessionStore(this);destinations=DownloadDestinations.get(this);
        try(InputStream in=getAssets().open("read-dom.js"); ByteArrayOutputStream b=new ByteArrayOutputStream()){
            byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){b.write(buf,0,n);if(b.size()>64*1024)throw new IllegalStateException("DOM script limit");}
            domScript=new String(b.toByteArray(),StandardCharsets.UTF_8);
        }catch(Exception ignored){}
        try(InputStream in=getAssets().open("desktop-viewport.js"); ByteArrayOutputStream b=new ByteArrayOutputStream()){
            byte[] buf=new byte[2048];int n;while((n=in.read(buf))!=-1){b.write(buf,0,n);if(b.size()>8192)throw new IllegalStateException("Viewport script limit");}
            desktopViewportScript=new String(b.toByteArray(),StandardCharsets.UTF_8);
        }catch(Exception ignored){}
        createUi();
        Intent launch=getIntent();boolean external=state==null&&launch!=null&&Intent.ACTION_VIEW.equals(launch.getAction())&&BrowserPolicy.webUri(launch.getDataString())!=null;
        BrowserSession previous=sessionStore.read();
        if(!previous.pages.isEmpty()){
            for(BrowserSession.Page saved:previous.pages){
                Tab tab=new Tab();tab.url=saved.url;tab.title=saved.title;tab.desktop=saved.desktop;tab.pendingRestore=!saved.url.isEmpty();tabs.add(tab);
            }
            switchTab(previous.selected,!external);
        }else{
            addTab(false);
            if(!external&&!sessionStore.homeUrl().isEmpty())navigate(sessionStore.homeUrl());
        }
        if(external)openIncoming(launch);
    }
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);if(isInPictureInPictureMode()){toast("Bitte Bild-in-Bild zuerst verlassen.");return;}setIntent(intent);openIncoming(intent);}
    private void openIncoming(Intent intent) {
        if(intent==null||!Intent.ACTION_VIEW.equals(intent.getAction()))return;
        if(clearingData){toast("Browserdaten werden gerade gelöscht.");return;}
        String url=intent.getDataString();if(BrowserPolicy.webUri(url)==null)return;
        if(active()!=null&&active().pendingRestore&&url.equals(active().url)){switchTab(selected);return;}
        if(active()!=null&&!active().url.isEmpty()){if(tabs.size()>=BrowserPolicy.MAX_TABS){toast("Maximal "+BrowserPolicy.MAX_TABS+" Tabs geöffnet.");if(active().pendingRestore)switchTab(selected);return;}addTab(true);}
        navigate(url);
    }
    private int dp(float d){return (int)(d*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable box(int color,int stroke){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(9));d.setStroke(dp(1),stroke);return d;
    }
    private Button button(String text,Runnable action){
        Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextColor(TEXT);b.setTextSize(14);
        b.setMinHeight(dp(48));b.setMinimumWidth(dp(48));b.setPadding(dp(13),0,dp(13),0);b.setBackground(box(PANEL,BLUE));
        b.setOnClickListener(v->action.run());return b;
    }
    private TextView label(String t,int size,int color){
        TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);return v;
    }
    private LinearLayout line(boolean vertical){
        LinearLayout l=new LinearLayout(this);l.setOrientation(vertical?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);return l;
    }
    private void addAction(LinearLayout row,Button b){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,dp(48));
        lp.setMargins(0,0,dp(5),0);row.addView(b,lp);
    }
    private HorizontalScrollView horizontal(LinearLayout row){
        HorizontalScrollView s=new HorizontalScrollView(this);s.setHorizontalScrollBarEnabled(false);
        s.setFillViewport(false);s.addView(row,new HorizontalScrollView.LayoutParams(-2,-2));return s;
    }
    private void createUi(){
        root=new FrameLayout(this);root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            if(customView!=null){v.setPadding(0,0,0,0);return insets;}
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                v.setPadding(i.left,i.top,i.right,i.bottom);
            }else v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        LinearLayout layout=line(true);root.addView(layout,new FrameLayout.LayoutParams(-1,-1));
        chrome=line(true);chrome.setPadding(dp(8),dp(5),dp(8),dp(4));layout.addView(chrome,new LinearLayout.LayoutParams(-1,-2));
        // A single, weighted address row: four fixed 48dp touch targets, the rest for the URL.
        compactRow=line(false);compactRow.setGravity(Gravity.CENTER_VERTICAL);
        addCompact(compactRow,compactButton("⌂","Startseite",this::home));
        address=new EditText(this);address.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);address.setTextColor(TEXT);address.setHintTextColor(MUTED);address.setTextSize(15);
        address.setHint("Adresse oder Suche");address.setSingleLine(true);address.setSelectAllOnFocus(true);
        address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);address.setPadding(dp(9),0,dp(9),0);address.setBackground(box(PANEL,BLUE));
        address.setContentDescription("Adresse oder Suche");
        address.setOnEditorActionListener((v,action,event)->{
            if(action==EditorInfo.IME_ACTION_GO||(event!=null&&event.getKeyCode()==android.view.KeyEvent.KEYCODE_ENTER&&event.getAction()==android.view.KeyEvent.ACTION_DOWN)){submitAddress();return true;}return false;
        });
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(0,dp(48),1);ip.rightMargin=dp(3);compactRow.addView(address,ip);
        addCompact(compactRow,compactButton("+","Neuer Tab",()->addTab(true)));
        tabCount=compactButton("1","Tabs",this::tabMenu);addCompact(compactRow,tabCount);
        Button menu=compactButton("☰","Browser-Menü",()->{});menu.setOnClickListener(v->browserMenu(menu));
        compactRow.addView(menu,new LinearLayout.LayoutParams(dp(48),dp(48)));
        chrome.addView(compactRow,new LinearLayout.LayoutParams(-1,dp(48)));
        addressSuggestions=new ScrollView(this);addressSuggestions.setFillViewport(false);addressSuggestions.setBackground(box(PANEL,BLUE));
        addressSuggestionRows=line(true);addressSuggestions.addView(addressSuggestionRows,new ScrollView.LayoutParams(-1,-2));
        chrome.addView(addressSuggestions,new LinearLayout.LayoutParams(-1,0));addressSuggestions.setVisibility(View.GONE);
        address.setOnFocusChangeListener((v,focused)->{if(!focused)dismissAddressSuggestions();});
        address.addTextChangedListener(new TextWatcher(){
            @Override public void beforeTextChanged(CharSequence value,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence value,int start,int before,int count){}
            @Override public void afterTextChanged(Editable value){
                dismissAddressSuggestions();
                if(!updatingAddress&&canSuggestAddress()&&!value.toString().trim().isEmpty())
                    address.postDelayed(suggestAddress,120);
            }
        });
        findBar=line(false);findBar.setGravity(Gravity.CENTER_VERTICAL);findBar.setPadding(0,dp(4),0,0);
        findText=new EditText(this);findText.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);findText.setSingleLine(true);findText.setTextSize(14);findText.setTextColor(TEXT);findText.setHintTextColor(MUTED);findText.setHint("Auf Seite finden");
        findText.setInputType(InputType.TYPE_CLASS_TEXT);findText.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        findBar.addView(findText,new LinearLayout.LayoutParams(0,dp(48),1));
        findText.setOnEditorActionListener((v,action,event)->{if(action==EditorInfo.IME_ACTION_SEARCH){runFind();return true;}return false;});
        addCompact(findBar,compactButton("⌕","Suche starten",this::runFind));
        addCompact(findBar,compactButton("‹","Vorheriger Treffer",()->findNext(false)));
        addCompact(findBar,compactButton("›","Nächster Treffer",()->findNext(true)));
        findCount=label("",11,BLUE);
        findCount.setMaxWidth(dp(54));findCount.setSingleLine(true);findBar.addView(findCount);
        findBar.addView(compactButton("×","Seitensuche schließen",this::closeFind),new LinearLayout.LayoutParams(dp(48),dp(48)));
        chrome.addView(findBar);findBar.setVisibility(View.GONE);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);
        chrome.addView(progress,new LinearLayout.LayoutParams(-1,dp(3)));
        status=label("",12,MUTED);status.setMaxLines(3);chrome.addView(status);status.setVisibility(View.GONE);
        webHost=new FrameLayout(this);webHost.setBackgroundColor(BG);
        webHost.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(r-l!=or-ol||b-t!=ob-ot)updateWebFrame(active());
        });
        pullHost=new PullRefreshHost(this,webHost,this::canPullRefresh,this::pullRefreshPage,this::pullRefresh);
        layout.addView(pullHost,new LinearLayout.LayoutParams(-1,0,1));
        restoreToolbar=compactButton("⌃","Browserleiste einblenden",this::showToolbar);
        FrameLayout.LayoutParams restoreParams=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.BOTTOM|Gravity.END);
        restoreParams.setMargins(dp(6),dp(6),dp(8),dp(8));root.addView(restoreToolbar,restoreParams);
        restoreToolbar.setVisibility(View.GONE);
        setContentView(root);root.requestApplyInsets();
    }
    private Button compactButton(String glyph,String description,Runnable action){
        Button b=button(glyph,action);b.setTextSize(21);b.setTextColor(BLUE);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);
        b.setPadding(0,0,0,0);b.setGravity(Gravity.CENTER);b.setSingleLine(true);b.setIncludeFontPadding(false);
        b.setAutoSizeTextTypeUniformWithConfiguration(14,21,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        b.setContentDescription(description);b.setTooltipText(description);return b;
    }
    private void addCompact(LinearLayout row,Button b){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(48),dp(48));p.rightMargin=dp(3);row.addView(b,p);
    }
    private void showToolbar(){
        compactRow.setVisibility(View.VISIBLE);restoreToolbar.setVisibility(View.GONE);chrome.setPadding(dp(8),dp(5),dp(8),dp(4));
    }
    private void hideToolbar(){
        Tab t=active();if(t==null||t.web==null){toast("Öffne zuerst eine Webseite.");return;}
        closeFind();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
        address.clearFocus();compactRow.setVisibility(View.GONE);restoreToolbar.setVisibility(View.VISIBLE);chrome.setPadding(dp(8),0,dp(8),0);
        toast("Leiste über ⌃ oder Android-Zurück einblenden.");
    }
    private void menuAction(PopupMenu menu,String title,boolean enabled,Runnable action){
        menu.getMenu().add(title).setEnabled(enabled).setOnMenuItemClickListener(item->{action.run();return true;});
    }
    private void browserMenu(View anchor){
        dismissAddressSuggestions();
        Tab t=active();boolean web=t!=null&&t.web!=null;
        boolean url=t!=null&&BrowserPolicy.webUri(t.url)!=null;
        PopupMenu m=new PopupMenu(this,anchor);
        menuAction(m,"Adresse öffnen / suchen",true,this::submitAddress);
        menuAction(m,"Zurück",web&&t.web.canGoBack(),()->historyPage(false));
        menuAction(m,"Vorwärts",web&&t.web.canGoForward(),()->historyPage(true));
        menuAction(m,web&&(t.loading||t.reconnect.pending())?"Stopp":"Neu laden",web,this::reloadPage);
        menuAction(m,url&&store.isBookmarked(t.url)?"★ Lesezeichen entfernen":"☆ Lesezeichen speichern",url,this::bookmark);
        menuAction(m,"Lesezeichen",true,()->showList(true));
        menuAction(m,"Verlauf",true,()->showList(false));
        menuAction(m,"Downloads",true,this::showDownloads);
        menuAction(m,"Privates Fenster",!clearingData,this::openPrivateWindow);
        menuAction(m,"Desktop-Modus: "+(t!=null&&t.desktop?"EIN":"AUS"),t!=null&&!clearingData,this::toggleDesktop);
        menuAction(m,"Seitensuche",web,this::showFind);
        menuAction(m,"Adresse teilen",url,this::sharePage);
        menuAction(m,"</> Developer Tools",web,this::developerMenu);
        menuAction(m,"Webseitenansicht: Leiste ausblenden",web,this::hideToolbar);
        menuAction(m,"Einstellungen",true,this::showSettings);
        menuAction(m,"Über Rocky Speed Browser",true,this::showAbout);
        m.show();
    }
    private void openPrivateWindow(){
        dismissAddressSuggestions();
        if(clearingData||destroyed)return;
        if(Build.VERSION.SDK_INT<28){toast("Privatmodus benötigt Android 9 oder neuer.");return;}
        new AlertDialog.Builder(this).setTitle("Privates Fenster")
            .setMessage("Separates HTTPS-Fenster ohne Rocky-Verlauf, Lesezeichen, Autofill oder Downloads. Beim Verlassen wird die Sitzung geschlossen und ihr eigener Webseitenspeicher bereinigt. Webseiten und Netzanbieter können deinen Besuch weiterhin erkennen. Bei einem Absturz wird vor dem nächsten Start erneut bereinigt.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Öffnen",(d,i)->{
                try{startActivity(new Intent(this,PrivateBrowserActivity.class).putExtra(PrivateBrowserActivity.SEARCH_ENGINE,sessionStore.searchEngine().name()));}
                catch(Exception e){toast("Privates Fenster nicht verfügbar.");}
            }).show();
    }
    private void saveSession(){
        if(sessionStore==null||destroyed||active()==null)return;
        List<BrowserSession.Page> pages=new ArrayList<>();
        for(Tab tab:tabs)pages.add(new BrowserSession.Page(tab.url,tab.title,tab.desktop));
        sessionStore.save(new BrowserSession(pages,selected));
    }
    private void homeSettings(){
        Tab tab=active();String current=tab==null?"":tab.url;
        String saved=sessionStore.homeUrl();
        String[] entries={"Aktuelle Webseite verwenden","Adresse eingeben","Rocky-Startseite (Standard)"};
        new AlertDialog.Builder(this).setTitle("Startseite festlegen")
            .setItems(entries,(d,i)->{
                if(i==0){if(BrowserPolicy.webUri(current)==null){toast("Öffne zuerst eine Webseite.");return;}
                    sessionStore.setHomeUrl(current);toast("Startseite gespeichert.");}
                else if(i==1)enterHomeAddress(saved);
                else {sessionStore.setHomeUrl("");toast("Rocky-Startseite gespeichert.");}
            }).setNegativeButton("Abbrechen",null).show();
    }
    private void enterHomeAddress(String saved){
        EditText input=new EditText(this);input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);input.setSingleLine(true);input.setHint("https://example.org");
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);input.setText(saved);
        LinearLayout wrap=line(true);wrap.setPadding(dp(16),dp(8),dp(16),0);wrap.addView(input,new LinearLayout.LayoutParams(-1,-2));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Eigene Startseite").setView(wrap)
            .setNegativeButton("Abbrechen",null).setPositiveButton("Speichern",null).create();
        dialog.show();dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String url=BrowserSession.homeInput(input.getText().toString());
            if(url==null){input.setError("Gültige HTTP(S)-Adresse eingeben");return;}
            sessionStore.setHomeUrl(url);dialog.dismiss();toast("Startseite gespeichert.");
        });
    }
    private void sessionSettings(){
        boolean enabled=sessionStore.restoreEnabled();
        new AlertDialog.Builder(this).setTitle("Letzte Tabs merken")
            .setMessage(enabled?"Bei AUS werden die gespeicherten Tab-Adressen gelöscht. Offene Tabs und Lesezeichen bleiben erhalten.":"Beim nächsten Start werden die zuletzt geöffneten Adressen, Titel, Reihenfolge und der aktive Tab lokal wiederhergestellt. Nur der aktive Tab wird geladen. Formulare, Verlauf innerhalb eines Tabs und HTTP-Medienfreigaben werden nicht wiederhergestellt.")
            .setNegativeButton("Abbrechen",null).setPositiveButton(enabled?"Ausschalten":"Einschalten",(d,i)->{
                sessionStore.setRestoreEnabled(!enabled);if(!enabled)saveSession();
                toast(enabled?"Tab-Wiederherstellung AUS":"Tab-Wiederherstellung EIN");
            }).show();
    }
    private void showSettings(){
        dismissAddressSuggestions();
        Tab t=active();boolean web=t!=null&&t.web!=null;
        String[] entries={
            "Startseite festlegen",
            "Letzte Tabs merken: "+(sessionStore.restoreEnabled()?"EIN":"AUS"),
            "Verlauf speichern: "+(privacy.recordHistory()?"EIN":"AUS"),
            "Cookies zulassen: "+(privacy.acceptCookies()?"EIN":"AUS"),
            "Verlauf löschen",
            "Cookies löschen",
            "Webseitenspeicher löschen",
            "Cache löschen",
            "Passwortmanager (System): "+(privacy.systemAutofill()?"EIN":"AUS"),
            "HTTP-Medienkompatibilität (Tab): "+(web&&t.mediaCompatibility.isEnabled()?"EIN":"AUS"),
            "Autom. Wiederverbinden (Tab): "+(web&&t.reconnect.enabled()?"EIN":"AUS"),
            "Suchmaschine: "+sessionStore.searchEngine().label,
            "Download-Zielordner",
            "Herunterziehen zum Aktualisieren: "+(sessionStore.pullRefreshEnabled()?"EIN":"AUS")
        };
        new AlertDialog.Builder(this).setTitle("Browser-Einstellungen")
            .setItems(entries,(d,i)->{
                switch(i){
                    case 0:homeSettings();break;
                    case 1:sessionSettings();break;
                    case 2:historySettings();break;
                    case 3:cookieSettings();break;
                    case 4:confirmClearHistory();break;
                    case 5:confirmClearCookies();break;
                    case 6:confirmClearWebStorage();break;
                    case 7:confirmClearCache();break;
                    case 8:showAutofillSettings();break;
                    case 9:toggleMediaCompatibility();break;
                    case 10:toggleReconnect();break;
                    case 11:showSearchEngineSettings();break;
                    case 12:showDownloadFolderSettings();break;
                    case 13:togglePullRefresh();break;
                }
            }).setNegativeButton("Schließen",null).show();
    }
    private void togglePullRefresh(){
        boolean enabled=!sessionStore.pullRefreshEnabled();
        sessionStore.setPullRefreshEnabled(enabled);
        if(pullHost!=null)pullHost.cancelGesture();
        toast(enabled?"Herunterziehen zum Aktualisieren EIN":"Herunterziehen zum Aktualisieren AUS");
    }
    private long pullRefreshPage(){
        Tab t=active();return t==null?-1:((long)t.id<<32)^(t.epoch&0xffffffffL);
    }
    private boolean canPullRefresh(){
        Tab t=active();return sessionStore!=null&&sessionStore.pullRefreshEnabled()&&foreground&&!destroyed&&!clearingData&&customView==null&&!isInPictureInPictureMode()
            &&address!=null&&!address.hasFocus()&&findBar!=null&&findBar.getVisibility()!=View.VISIBLE&&t!=null&&t.web!=null&&t.web.getParent()==webHost
            &&!t.loading&&!t.reconnect.pending()&&(t.finished||t.failed)&&BrowserPolicy.webUri(t.url)!=null
            &&t.web.getScrollY()<=0&&!t.web.canScrollVertically(-1);
    }
    private void pullRefresh(){if(canPullRefresh())reloadPage();}
    private void showSearchEngineSettings(){
        SearchEngine[] engines=SearchEngine.values();String[] labels=new String[engines.length];
        for(int i=0;i<engines.length;i++)labels[i]=engines[i].label;
        new AlertDialog.Builder(this).setTitle("Suchmaschine").setSingleChoiceItems(labels,sessionStore.searchEngine().ordinal(),(d,i)->{
            sessionStore.setSearchEngine(engines[i]);d.dismiss();toast("Suchmaschine: "+engines[i].label);
        }).setNegativeButton("Abbrechen",null).show();
    }
    private void showAutofillSettings(){
        android.view.autofill.AutofillManager manager=getSystemService(android.view.autofill.AutofillManager.class);
        boolean supported=manager!=null&&manager.isAutofillSupported();
        boolean available=supported&&manager.isEnabled();
        boolean enabled=privacy.systemAutofill();
        String state=!supported?"Android-Autofill auf diesem Gerät nicht verfügbar.":available?"Android-Autofill-Dienst aktiv.":"Aktuell kein Android-Autofill-Dienst aktiv.";
        new AlertDialog.Builder(this).setTitle("Passwortmanager / Autofill")
            .setMessage(state+"\n\nRocky Speed Browser nutzt den von dir in Android gewählten Dienst für normale HTTPS-Formulare (z. B. Google Passwortmanager). Der Dienst entscheidet, ob er Zugangsdaten anbietet oder speichert. Keine eigene Passwortdatenbank, kein Passwortimport. Unsichere HTTP-Seiten und Seiten mit aktivierter Medienkompatibilität sind ausgeschlossen.\n\nSuche in den Android-Einstellungen nach „Automatisch ausfüllen“ bzw. „Passwörter, Passkeys und Konten“ und wähle den gewünschten Dienst.")
            .setNeutralButton("Android-Einstellungen",(d,i)->{
                try{startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));}
                catch(Exception e){toast("Bitte Android-Einstellungen manuell öffnen.");}
            })
            .setNegativeButton("Schließen",null).setPositiveButton(enabled?"Ausschalten":"Einschalten",(d,i)->{
                privacy.setSystemAutofill(!enabled);
                if(enabled)cancelSystemAutofill();
                syncAutofill();toast(enabled?"System-Autofill AUS":"System-Autofill EIN");
            }).show();
    }
    private void cancelSystemAutofill(){
        android.view.autofill.AutofillManager manager=getSystemService(android.view.autofill.AutofillManager.class);
        if(manager!=null)try{manager.cancel();}catch(RuntimeException ignored){}
    }
    private void suspendAutofill(Tab t,boolean cancel){
        if(t!=null&&t.web!=null){
            boolean wasAllowed=t.web.getImportantForAutofill()==View.IMPORTANT_FOR_AUTOFILL_YES;
            t.web.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
            if(cancel&&wasAllowed)cancelSystemAutofill();
        }
    }
    private void prepareAutofillForNavigation(Tab t,boolean cancel){
        if(t==null)return;t.autofillNavPending=true;suspendAutofill(t,cancel);
    }
    private void syncAutofill(){
        if(destroyed)return;
        for(Tab t:tabs){
            if(t.web==null)continue;
            boolean ready=t.finished&&!t.loading&&!t.failed&&!t.autofillNavPending&&customView==null&&!clearingData&&!t.reconnect.pending();
            boolean allow=AutofillPolicy.allow(privacy.systemAutofill(),t==active(),ready,
                t.mediaCompatibility.isEnabled(),t.autofillBlocked,t.url,t.web.getUrl());
            int mode=allow?View.IMPORTANT_FOR_AUTOFILL_YES:View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS;
            if(t.web.getImportantForAutofill()!=mode)t.web.setImportantForAutofill(mode);
        }
    }
    private void historySettings(){
        boolean enabled=privacy.recordHistory();
        new AlertDialog.Builder(this).setTitle("Verlauf speichern")
            .setMessage(enabled?"Nach dem Ausschalten werden keine neuen Verlaufseinträge gespeichert und keine Adressvorschläge aus dem Verlauf angezeigt. Alte Einträge, offene Tabs und Lesezeichen bleiben erhalten.":"Besuchte HTTP(S)-Adressen und Titel werden wieder lokal in der Verlaufsliste gespeichert. Keine Cloud-Synchronisierung.")
            .setNegativeButton("Abbrechen",null).setPositiveButton(enabled?"Ausschalten":"Einschalten",(d,i)->{
                privacy.setRecordHistory(!enabled);dismissAddressSuggestions();toast(enabled?"Verlauf speichern AUS":"Verlauf speichern EIN");
            }).show();
    }
    private void persistNormalCookies(){
        if(normalCookies==null||privacy==null||!privacy.acceptCookies()||clearingData)return;
        // The normal WebView process only; no access to the private window's isolated store.
        COOKIE_PERSISTENCE.request(normalCookies::flush);
    }
    private void cookieSettings(){
        boolean enabled=privacy.acceptCookies();
        new AlertDialog.Builder(this).setTitle("Cookies zulassen")
            .setMessage(enabled?"Nach dem Ausschalten sendet und akzeptiert Rocky Speed Browser keine Cookies mehr. Bereits gespeicherte Cookies werden nicht automatisch gelöscht. Anmeldungen und manche Webseiten können nicht mehr richtig funktionieren.":"Erlaubt reguläre Cookies für Webseiten in dieser App wieder. Drittanbieter-Cookies bleiben blockiert. Andere Apps sind nicht betroffen.")
            .setNegativeButton("Abbrechen",null).setPositiveButton(enabled?"Ausschalten":"Einschalten",(d,i)->{
                try{
                    normalCookies=CookieManager.getInstance();normalCookies.setAcceptCookie(!enabled);privacy.setAcceptCookies(!enabled);
                    if(enabled)COOKIE_PERSISTENCE.cancelPending();else persistNormalCookies();
                    toast(enabled?"Cookies AUS":"Cookies EIN");
                }catch(RuntimeException e){toast("Cookie-Einstellung konnte nicht geändert werden.");}
            }).show();
    }
    private void confirmClearHistory(){
        new AlertDialog.Builder(this).setTitle("Verlauf löschen?")
            .setMessage("Löscht die gespeicherte Verlaufsliste und den Vor-/Zurück-Verlauf aktuell geöffneter Tabs. Lesezeichen, Cookies, Webseitenspeicher und gesicherte Tab-Adressen bleiben erhalten.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Löschen",(d,i)->{
                dismissAddressSuggestions();store.clearHistory();
                for(Tab t:tabs)if(t.web!=null)t.web.clearHistory();
                toast("Verlauf gelöscht.");
            }).show();
    }
    /** Retire live renderers so the open pages cannot immediately recreate cleared data. */
    private void parkPagesForDataClear(){
        hideCustom();cancelSource();cancelFile();closeFind();webHost.removeAllViews();
        for(Tab t:tabs){
            dispose(t);t.loading=false;t.finished=false;t.failed=false;t.progress=0;
            t.pendingRestore=BrowserPolicy.webUri(t.url)!=null;
        }
        showToolbar();Tab t=active();
        if(t!=null){
            address.clearFocus();setAddressText(t.url);
            if(t.pendingRestore)showParkedPage(t);else showHome();
            refresh();saveSession();
        }
    }
    private void showParkedPage(Tab t){
        LinearLayout body=line(true);body.setGravity(Gravity.CENTER);body.setPadding(dp(16),dp(16),dp(16),dp(16));
        TextView title=label("Seite angehalten",20,BLUE);title.setGravity(Gravity.CENTER);body.addView(title);
        TextView url=label(t.url,14,MUTED);url.setMaxLines(3);url.setGravity(Gravity.CENTER);body.addView(url);
        Button open=button("Seite erneut öffnen",()->{
            if(t==active()&&t.pendingRestore&&!clearingData)navigate(t.url);
        });LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(48));lp.topMargin=dp(12);body.addView(open,lp);
        webHost.addView(body,new FrameLayout.LayoutParams(-1,-1));
    }
    private void confirmClearCookies(){
        new AlertDialog.Builder(this).setTitle("Cookies löschen?")
            .setMessage("Löscht alle Cookies dieser App. Alle geladenen Webseiten werden angehalten; Tab-Adressen und Lesezeichen bleiben erhalten. Beim erneuten Öffnen können Anmeldungen nötig sein. Verlauf, Cache und Webseitenspeicher bleiben erhalten.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Löschen",(d,i)->clearCookies()).show();
    }
    private void clearCookies(){
        if(clearingData)return;
        long token=++dataGeneration;clearingData=true;COOKIE_PERSISTENCE.cancelPending();
        dataDialog=new AlertDialog.Builder(this).setTitle("Cookies löschen").setMessage("Cookie-Speicher wird bereinigt …").setCancelable(false).create();
        dataDialog.show();
        root.postDelayed(()->finishCookieClear(token,"Cookie-Löschung nicht bestätigt. Bitte später prüfen."),15000);
        try{
            parkPagesForDataClear();
            CookieManager manager=CookieManager.getInstance();
            manager.removeAllCookies(removed->{
                Thread worker=new Thread(()->{
                    String message;
                    try{manager.flush();message=Boolean.TRUE.equals(removed)?"Cookie-Löschung abgeschlossen.":"Cookie-Löschung abgeschlossen; keine entfernten Cookies gemeldet.";}
                    catch(RuntimeException e){message="Cookie-Löschung nicht vollständig bestätigt.";}
                    final String result=message;
                    runOnUiThread(()->finishCookieClear(token,result));
                },"rocky-cookie-flush");
                worker.setDaemon(true);worker.start();
            });
        }catch(RuntimeException e){finishCookieClear(token,"Cookie-Löschung fehlgeschlagen.");}
    }
    private void finishCookieClear(long token,String message){
        if(destroyed||!clearingData||token!=dataGeneration)return;
        clearingData=false;
        if(dataDialog!=null){dataDialog.dismiss();dataDialog=null;}
        toast(message);
    }
    private void confirmClearWebStorage(){
        new AlertDialog.Builder(this).setTitle("Webseitenspeicher löschen?")
            .setMessage("Entfernt den von Android WebStorage verwalteten JavaScript-Webseitenspeicher (z. B. Local Storage). Alle gerade geladenen Seiten werden angehalten; Webseiten können Einstellungen oder Anmeldestatus verlieren. Cookies, Verlauf, Cache und Lesezeichen werden nicht separat gelöscht.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Löschen",(d,i)->{
                try{parkPagesForDataClear();WebStorage.getInstance().deleteAllData();toast("Löschung des Webseitenspeichers ausgelöst.");}
                catch(RuntimeException e){toast("Webseitenspeicher konnte nicht gelöscht werden.");}
            }).show();
    }
    private void confirmClearCache(){
        new AlertDialog.Builder(this).setTitle("Cache löschen?")
            .setMessage("Entfernt den WebView-Ressourcencache dieser App. Webseiten müssen Ressourcen danach gegebenenfalls neu laden; Cookies, Verlauf, Lesezeichen und Tab-Adressen bleiben erhalten.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Löschen",(d,i)->{
                WebView view=null;boolean temporary=false;
                try{
                    for(Tab t:tabs)if(t.web!=null){view=t.web;break;}
                    if(view==null){view=new WebView(this);temporary=true;}
                    view.clearCache(true);toast("Cache gelöscht.");
                }catch(RuntimeException e){toast("Cache konnte nicht gelöscht werden.");}
                finally{if(temporary&&view!=null)view.destroy();}
            }).show();
    }
    private static final String PROJECT_URL="https://github.com/music4ever2026-collab/Rocky-Speed-Browser";
    private void showAbout(){
        // Native offline content. The user's explicitly approved portrait is bundled with the APK.
        LinearLayout body=line(true);body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(dp(16),dp(8),dp(16),dp(16));body.setBackgroundColor(BG);
        TextView title=label("ROCKY SPEED BROWSER",22,BLUE);
        title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);title.setGravity(Gravity.CENTER);
        body.addView(title,new LinearLayout.LayoutParams(-1,-2));
        String version="Version nicht verfügbar";
        try{
            android.content.pm.PackageInfo info=getPackageManager().getPackageInfo(getPackageName(),0);
            long code=Build.VERSION.SDK_INT>=28?info.getLongVersionCode():info.versionCode;
            version="Version "+info.versionName+" · Build "+code;
        }catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
        TextView build=label(version,14,MUTED);build.setGravity(Gravity.CENTER);
        body.addView(build,new LinearLayout.LayoutParams(-1,-2));
        try(InputStream in=getAssets().open("developer-team.webp")){
            android.graphics.Bitmap portrait=android.graphics.BitmapFactory.decodeStream(in);
            if(portrait!=null){
                ImageView image=new ImageView(this);image.setImageBitmap(portrait);
                image.setAdjustViewBounds(true);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                image.setMaxHeight(dp(420));image.setContentDescription("Gemeinsames Entwicklerporträt von Andre und Robo-Rocky");
                LinearLayout.LayoutParams art=new LinearLayout.LayoutParams(-1,-2);
                art.topMargin=dp(12);art.bottomMargin=dp(12);body.addView(image,art);
            }
        }catch(java.io.IOException ignored){}
        TextView credits=label("Andre & Robo-Rocky",19,BLUE);
        credits.setTypeface(Typeface.DEFAULT,Typeface.BOLD);credits.setGravity(Gravity.CENTER);body.addView(credits);
        TextView message=label("Gemeinsam entwickelt.\nWeb · Streaming · Development",15,TEXT);
        message.setGravity(Gravity.CENTER);message.setPadding(0,dp(8),0,dp(8));body.addView(message);
        TextView engine=label("Native Android-Oberfläche · Chromium-basierte Android System WebView",13,MUTED);
        engine.setGravity(Gravity.CENTER);engine.setPadding(0,0,0,dp(10));body.addView(engine);
        TextView link=label(PROJECT_URL,13,BLUE);link.setGravity(Gravity.CENTER);link.setTextIsSelectable(true);
        body.addView(link,new LinearLayout.LayoutParams(-1,-2));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        new AlertDialog.Builder(this).setTitle("Über").setView(scroll)
            .setNegativeButton("GitHub",(d,w)->{
                if(tabs.size()>=BrowserPolicy.MAX_TABS){toast("Maximal "+BrowserPolicy.MAX_TABS+" Tabs geöffnet. Schließe zuerst einen Tab.");return;}
                addTab(true);navigate(PROJECT_URL);
            }).setPositiveButton("Schließen",null).show();
    }
    private void cancelReconnect(Tab t){
        if(t==null)return;
        if(t.reconnectTask!=null){root.removeCallbacks(t.reconnectTask);t.reconnectTask=null;}
        t.reconnect.cancel();t.reconnectNotice="";
    }
    private void resetReconnect(Tab t){cancelReconnect(t);t.reconnect.resetForUserNavigation();}
    private void blockReconnect(Tab t){
        cancelReconnect(t);t.reconnect.block();
    }
    private void toggleReconnect(){
        Tab t=active();if(t==null||t.web==null){toast("Öffne zuerst eine Webseite.");return;}
        if(t.reconnect.enabled()){
            cancelReconnect(t);t.reconnect.setEnabled(false);refresh();toast("Automatisches Wiederverbinden AUS");return;
        }
        final WebView w=t.web;final long epoch=t.epoch;
        new AlertDialog.Builder(this).setTitle("Automatisch wiederverbinden?")
            .setMessage("Nur in diesem Tab. Bei einem gemeldeten Verbindungs- oder Zeitüberschreitungsfehler einer HTTPS-Seite bzw. ausgewählter HTTPS-Mediendateien wird die aktuelle Seite maximal zweimal als normaler GET neu geöffnet (nach 3 und 10 Sekunden). Dabei können Wiedergabe und Vollbild unterbrochen werden. Keine automatische Wiedergabe, keine Sicherheits-/Zugriffsausnahmen, keine Hintergrundabrufe. Für Formulare oder vertrauliche Eingaben ausgeschaltet lassen.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Einschalten",(d,i)->{
                if(t!=active()||!live(t,w)||t.epoch!=epoch)return;
                t.reconnect.setEnabled(true);
                toast(t.reconnect.blocked()?"EIN · automatische Versuche wegen Sicherheitsmeldung gesperrt":"Automatisches Wiederverbinden EIN");
            }).show();
    }
    private void scheduleReconnect(Tab t,WebView w,WebResourceRequest q,int error){
        if(!foreground||t!=active()||!live(t,w)||(!q.isForMainFrame()&&(!t.finished||t.loading)))return;
        String page=t.url;
        if(!ReconnectPolicy.eligible(page,q.getUrl().toString(),q.getMethod(),q.isForMainFrame(),error))return;
        long delay=t.reconnect.reserve();if(delay<0)return;
        long epoch=t.epoch;
        t.reconnectNotice="Wiederverbinden in "+(delay/1000)+" s ("+t.reconnect.attempts()+"/"+ReconnectPolicy.MAX_ATTEMPTS+")";
        t.reconnectTask=()->{
            t.reconnectTask=null;t.reconnectNotice="";
            if(!foreground||t!=active()||!live(t,w)||t.epoch!=epoch||!page.equals(t.url)||
                !ReconnectPolicy.samePage(page,w.getUrl())){t.reconnect.cancel();if(t==active())refresh();return;}
            if(!t.reconnect.consume()){refresh();return;}
            hideCustom();cancelSource();cancelFile();closeFind();
            prepareAutofillForNavigation(t,true);t.loading=true;t.finished=false;t.failed=false;t.epoch++;t.console.clear();refresh();
            // The same top-level GET only. Never fetch the failing resource directly,
            // replay POST data, inspect alternative sources, or change WebView security.
            w.loadUrl(page);
        };
        root.postDelayed(t.reconnectTask,delay);refresh();
    }
    private void applyMediaMode(Tab t){
        prepareAutofillForNavigation(t,true);
        if(t.web!=null)t.web.getSettings().setMixedContentMode(t.mediaCompatibility.isEnabled()
            ?WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE:WebSettings.MIXED_CONTENT_NEVER_ALLOW);
    }
    private void revokeMediaMode(Tab t){
        if(t.mediaCompatibility.disable())applyMediaMode(t);
    }
    private void checkMediaOrigin(Tab t,String url){
        if(t.mediaCompatibility.revokeIfOriginChanged(url))applyMediaMode(t);
    }
    private void toggleMediaCompatibility(){
        Tab t=active();if(t==null||t.web==null){toast("Öffne zuerst eine HTTPS-Webseite.");return;}
        WebView w=t.web;long epoch=t.epoch;
        if(t.mediaCompatibility.isEnabled()){
            new AlertDialog.Builder(this).setTitle("HTTP-Medienkompatibilität ausschalten?")
                .setMessage("Die Seite wird neu geladen, damit bereits geladene unverschlüsselte Inhalte nicht weiterverwendet werden.")
                .setNegativeButton("Abbrechen",null).setPositiveButton("Ausschalten und neu laden",(d,i)->{
                    if(t!=active()||!live(t,w)||t.epoch!=epoch)return;
                    resetReconnect(t);revokeMediaMode(t);refresh();w.reload();
                }).show();
            return;
        }
        String url=w.getUrl(),origin=MediaCompatibility.httpsOrigin(url);
        if(!t.finished||t.loading||origin==null||!origin.equals(MediaCompatibility.httpsOrigin(t.url))){
            toast("Öffne zuerst eine fertig geladene HTTPS-Seite.");return;
        }
        new AlertDialog.Builder(this).setTitle("HTTP-Medienkompatibilität einschalten?")
            .setMessage("Nur dieser Tab und die aktuell angezeigte HTTPS-Herkunft:\n"+origin+
                "\n\nAndroid WebView darf bestimmte unverschlüsselte Ressourcen zulassen. Diese können mitgelesen oder verändert werden. Nicht für Logins, Zahlungen oder vertrauliche Eingaben nutzen. Die Zertifikatsprüfung bleibt aktiv. Bei einer anderen Herkunft wird der Modus zurückgesetzt. Die tatsächliche Medienunterstützung hängt von WebView und Anbieter ab. Die Seite wird neu geladen.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Aktivieren und neu laden",(d,i)->{
                if(t!=active()||!live(t,w)||t.epoch!=epoch||!origin.equals(MediaCompatibility.httpsOrigin(w.getUrl()))||!t.finished||t.loading)return;
                if(t.mediaCompatibility.enable(w.getUrl())){resetReconnect(t);applyMediaMode(t);refresh();w.reload();}
            }).show();
    }
    private void historyPage(boolean forward){
        Tab t=active();if(t==null||t.web==null)return;
        if(forward?t.web.canGoForward():t.web.canGoBack()){
            resetReconnect(t);prepareAutofillForNavigation(t,true);revokeMediaMode(t);
            if(forward)t.web.goForward();else t.web.goBack();
            refresh();
        }
    }
    private void reloadPage(){
        Tab t=active();if(t==null||t.web==null)return;
        if(t.reconnect.pending()){cancelReconnect(t);refresh();return;}
        if(t.loading){finishDesktopReload(t,t.web);cancelSource();cancelFile();cancelReconnect(t);revokeMediaMode(t);t.epoch++;t.web.stopLoading();t.loading=false;t.finished=false;t.failed=true;refresh();}
        else {resetReconnect(t);prepareAutofillForNavigation(t,true);t.web.reload();}
    }
    private Tab active(){return selected>=0&&selected<tabs.size()?tabs.get(selected):null;}
    private boolean live(Tab t, WebView w){return !destroyed&&tabs.contains(t)&&t.web==w;}
    private void cancelSource(){
        ++sourceGeneration;
        if(sourceJob!=null){sourceJob.cancel(true);sourceJob=null;}
        sourceExecutor.purge();
    }
    private void addTab(boolean select){
        if(tabs.size()>=BrowserPolicy.MAX_TABS){toast("Maximal "+BrowserPolicy.MAX_TABS+" Tabs geöffnet.");return;}
        Tab t=new Tab();t.desktop=sessionStore.desktopDefault();tabs.add(t);
        if(select||selected<0)switchTab(tabs.size()-1);else {refresh();saveSession();}
    }
    private void switchTab(int index){switchTab(index,true);}
    private void switchTab(int index,boolean loadPending){
        dismissExternalWeb();dismissAddressSuggestions();
        if(index<0||index>=tabs.size())return;
        ++webContextGeneration;
        if(pullHost!=null)pullHost.cancelGesture();
        hideCustom();showToolbar();cancelSource();cancelFile();closeFind();
        Tab old=active();cancelReconnect(old);suspendAutofill(old,true);if(old!=null&&old.web!=null)old.web.onPause();
        webHost.removeAllViews();selected=index;
        Tab t=active();t.lastUsed=++tabAccessClock;
        if(t.web!=null){detach(t.web);webHost.addView(t.web,new FrameLayout.LayoutParams(-1,-1));updateWebFrame(t);t.web.onResume();}
        else if(loadPending&&t.pendingRestore){t.pendingRestore=false;navigate(t.url);return;}
        else showHome();
        address.clearFocus();setAddressText(t.url);refresh();saveSession();
    }
    private void closeTab(int index){
        if(index<0||index>=tabs.size())return;
        Tab old=tabs.get(index);boolean wasActive=old==active();
        if(wasActive){hideCustom();cancelSource();cancelFile();closeFind();webHost.removeAllViews();}
        tabs.remove(index);dispose(old);
        if(tabs.isEmpty()){selected=-1;addTab(false);}
        else if(wasActive){selected=-1;switchTab(Math.min(index,tabs.size()-1));}
        else {if(index<selected)selected--;refresh();saveSession();}
    }
    private void confirmCloseAllTabs(){
        if(clearingData||tabs.isEmpty())return;
        new AlertDialog.Builder(this).setTitle("Alle Tabs schließen?")
            .setMessage("Alle geöffneten Webseiten werden geschlossen. Lesezeichen, Verlauf, Cookies und die Startseiten-Einstellung bleiben erhalten.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Alle schließen",(d,i)->{
                if(clearingData||destroyed)return;
                hideCustom();cancelSource();cancelFile();closeFind();cancelSystemAutofill();
                List<Tab> old=new ArrayList<>(tabs);tabs.clear();selected=-1;webHost.removeAllViews();
                for(Tab t:old)dispose(t);
                addTab(false);
                toast("Alle Tabs geschlossen.");
            }).show();
    }
    private void dispose(Tab t){
        t.desktopReload=false;t.desktopReloadGeneration++;
        if(t.web!=null)persistNormalCookies();
        suspendAutofill(t,true);cancelReconnect(t);t.reconnect.setEnabled(false);t.reconnect.resetForUserNavigation();t.mediaCompatibility.disable();
        if(t.web==null)return;WebView w=t.web;t.web=null;t.epoch++;t.console.clear();
        t.originalUaMetadata=null;t.desktopViewportHandler=null;t.desktopViewportUsed=false;
        detach(w);w.stopLoading();w.setWebViewClient(new WebViewClient());w.setWebChromeClient(null);w.destroy();
    }
    private static void detach(View v){if(v.getParent() instanceof ViewGroup)((ViewGroup)v.getParent()).removeView(v);}
    private void showHome(){
        showToolbar();
        LinearLayout h=line(true);h.setGravity(Gravity.CENTER);h.setPadding(dp(16),dp(16),dp(16),dp(16));
        TextView name=label("ROCKY SPEED BROWSER",24,BLUE);name.setTypeface(Typeface.DEFAULT,Typeface.BOLD);name.setGravity(Gravity.CENTER);
        h.addView(name);TextView desc=label("Web · Streaming · Development",15,MUTED);desc.setGravity(Gravity.CENTER);h.addView(desc);
        Button search=button("Adresse eingeben",()->{address.requestFocus();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(address,InputMethodManager.SHOW_IMPLICIT);});
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(48));p.topMargin=dp(20);h.addView(search,p);
        webHost.addView(h,new FrameLayout.LayoutParams(-1,-1));
    }
    private void home(){
        Tab t=active();if(t==null)return;
        String configured=sessionStore.homeUrl();if(!configured.isEmpty()){showToolbar();navigate(configured);return;}
        hideCustom();cancelSource();cancelFile();closeFind();webHost.removeAllViews();dispose(t);
        t.url="";t.title="Neuer Tab";t.failed=false;t.loading=false;t.finished=false;t.pendingRestore=false;
        showHome();address.clearFocus();setAddressText("");refresh();saveSession();
    }
    private void setAddressText(String value){
        updatingAddress=true;
        try{address.setText(value);}finally{updatingAddress=false;}
    }
    private boolean canSuggestAddress(){
        return foreground&&!destroyed&&!clearingData&&customView==null&&privacy!=null&&privacy.recordHistory()
            &&address!=null&&address.hasFocus()&&address.hasWindowFocus()&&compactRow.getVisibility()==View.VISIBLE;
    }
    private void dismissAddressSuggestions(){
        if(address!=null)address.removeCallbacks(suggestAddress);
        if(addressSuggestions!=null)addressSuggestions.setVisibility(View.GONE);
        if(addressSuggestionRows!=null)addressSuggestionRows.removeAllViews();
    }
    private void showAddressSuggestions(){
        if(!canSuggestAddress())return;
        final String input=address.getText().toString();
        List<BrowserStore.Entry> matches=store.suggestHistory(input);
        if(matches.isEmpty()||!canSuggestAddress()||!input.equals(address.getText().toString()))return;
        for(BrowserStore.Entry match:matches){
            LinearLayout row=line(true);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(3),dp(12),dp(3));
            String caption=AddressSuggestions.caption(match);
            TextView title=label(caption,15,TEXT);title.setSingleLine(true);title.setEllipsize(TextUtils.TruncateAt.END);
            TextView detail=label(AddressSuggestions.visibleAddress(match.url),12,MUTED);detail.setSingleLine(true);detail.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(title,new LinearLayout.LayoutParams(-1,-2));row.addView(detail,new LinearLayout.LayoutParams(-1,-2));
            row.setBackground(box(PANEL,0xff26425b));row.setClickable(true);
            row.setContentDescription(caption+", "+AddressSuggestions.visibleAddress(match.url));
            row.setOnClickListener(v->{
                if(!canSuggestAddress()||!input.equals(address.getText().toString())||BrowserPolicy.webUri(match.url)==null){dismissAddressSuggestions();return;}
                dismissAddressSuggestions();
                ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
                address.clearFocus();navigate(match.url);
            });
            addressSuggestionRows.addView(row,new LinearLayout.LayoutParams(-1,dp(56)));
        }
        // Keep the address row and keyboard usable, even with many matches.
        int available=root.getHeight()-root.getPaddingTop()-root.getPaddingBottom()-compactRow.getHeight()-dp(48);
        int height=Math.max(dp(56),Math.min(dp(168),available));
        addressSuggestions.getLayoutParams().height=Math.min(height,dp(56*matches.size()));
        addressSuggestions.setVisibility(View.VISIBLE);addressSuggestions.scrollTo(0,0);
    }
    private void submitAddress(){
        dismissAddressSuggestions();
        String resolved=BrowserPolicy.address(address.getText().toString(),sessionStore.searchEngine());
        if(resolved==null){toast("Ungültige Adresse oder nicht unterstütztes Protokoll.");return;}
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
        address.clearFocus();navigate(resolved);
    }
    private boolean makeRoomForRenderer(Tab requested){
        // Tab metadata stays in the list; only old inactive WebViews may be retired.
        for(int pass=0;pass<tabs.size();pass++){
            long[] lastUsed=new long[tabs.size()];boolean[] loaded=new boolean[tabs.size()];
            for(int i=0;i<tabs.size();i++){Tab entry=tabs.get(i);lastUsed[i]=entry.lastUsed;loaded[i]=entry.web!=null;}
            if(TabResidency.count(loaded)<TabResidency.MAX_RESIDENT)return true;
            int index=TabResidency.victim(lastUsed,loaded,tabs.indexOf(requested),tabs.indexOf(fileOwner));
            if(index<0)return false;
            Tab victim=tabs.get(index);
            if(victim==active()||victim==fileOwner||victim.web==null)return false;
            dispose(victim);
            victim.loading=false;victim.finished=false;victim.failed=false;victim.progress=0;
            victim.autofillBlocked=false;victim.autofillNavPending=false;
            victim.pendingRestore=BrowserPolicy.webUri(victim.url)!=null;
        }
        return false;
    }
    // An Android app link may advertise a normal HTTPS webpage. Show its actual
    // host, keep navigation in Rocky and require a fresh, explicit confirmation.
    private void offerExternalWeb(Tab t, WebView w, String target){
        if(externalWebDialog!=null||clearingData||isFinishing()||customView!=null)return;
        java.net.URI uri=BrowserPolicy.webUri(target);
        if(uri==null||!"https".equalsIgnoreCase(uri.getScheme()))return;
        long epoch=t.epoch;
        String page=w.getUrl();
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Webseite in Rocky öffnen?")
            .setMessage("Dieser Link möchte eine andere App öffnen. Stattdessen die HTTPS-Webseite öffnen?\n\n"+uri.getHost()+(uri.getPort()==-1?"":":"+uri.getPort()))
            .setNegativeButton("Abbrechen",null).setPositiveButton("Webseite öffnen",(d,i)->{
                if(foreground&&!clearingData&&t==active()&&live(t,w)&&t.epoch==epoch&&java.util.Objects.equals(page,w.getUrl()))navigate(target);
            }).create();
        externalWebDialog=dialog;
        dialog.setOnDismissListener(d->{if(externalWebDialog==dialog)externalWebDialog=null;});
        dialog.show();
    }
    private void dismissExternalWeb(){if(externalWebDialog!=null){externalWebDialog.dismiss();externalWebDialog=null;}}
    private void navigate(String url){
        dismissAddressSuggestions();
        Tab t=active();if(t==null||BrowserPolicy.webUri(url)==null)return;
        if(clearingData){toast("Browserdaten werden gerade gelöscht.");return;}
        if(pullHost!=null)pullHost.cancelGesture();
        t.lastUsed=++tabAccessClock;
        finishDesktopReload(t,t.web);
        hideCustom();cancelSource();cancelFile();closeFind();resetReconnect(t);prepareAutofillForNavigation(t,true);revokeMediaMode(t);t.epoch++;t.url=url;t.title=url;t.pendingRestore=false;t.loading=true;t.finished=false;t.failed=false;t.console.clear();saveSession();
        if(t.web==null){
            if(!makeRoomForRenderer(t)){t.loading=false;t.failed=true;t.pendingRestore=true;refresh();toast("Nicht genug freie WebView-Plätze. Bitte einen Tab schließen.");return;}
            try{t.web=createWeb(t);webHost.removeAllViews();webHost.addView(t.web,new FrameLayout.LayoutParams(-1,-1));updateWebFrame(t);}
            catch(Exception e){t.loading=false;t.failed=true;updateStatus("Android System WebView fehlt oder ist nicht verfügbar.",true);refresh();return;}}
        address.clearFocus();setAddressText(url);t.web.loadUrl(url);refresh();
    }
    @SuppressWarnings("deprecation") private WebView createWeb(Tab t){
        WebView w=new WebView(this);w.setBackgroundColor(Color.BLACK);w.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        WebSettings s=w.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setSafeBrowsingEnabled(true);
        s.setJavaScriptCanOpenWindowsAutomatically(false);s.setSupportMultipleWindows(false);
        s.setMediaPlaybackRequiresUserGesture(true);s.setUseWideViewPort(true);s.setLoadWithOverviewMode(true);
        s.setBuiltInZoomControls(true);s.setDisplayZoomControls(false);s.setCacheMode(WebSettings.LOAD_DEFAULT);
        if(t.desktop)applyDesktopPresentation(t,w);
        normalCookies=CookieManager.getInstance();normalCookies.setAcceptCookie(privacy.acceptCookies());
        normalCookies.setAcceptThirdPartyCookies(w,false);
        w.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){
                if(live(t,v)&&req.isForMainFrame()){cancelReconnect(t);checkMediaOrigin(t,req.getUrl().toString());}
                if(BrowserPolicy.engineNavigationOrigin(req.getUrl().toString())==null){
                    if(req.isForMainFrame()&&t==active()&&live(t,v)&&foreground){
                        String alternative=WebLinkFallback.httpsAlternative(req.getUrl().toString());
                        if(alternative!=null&&(req.hasGesture()||req.isRedirect()))offerExternalWeb(t,v,alternative);
                        else {String scheme=req.getUrl().getScheme();toast("Kein sicherer Webseiten-Link verfügbar"+(scheme!=null&&scheme.matches("[A-Za-z][A-Za-z0-9+.-]{0,23}")?" ("+scheme+")":"")+". Adresse direkt öffnen.");}
                    }
                    return true;
                }
                if(live(t,v)&&req.isForMainFrame()&&!ReconnectPolicy.samePage(t.url,req.getUrl().toString()))prepareAutofillForNavigation(t,false);
                return false;
            }
            @Override public void onPageStarted(WebView v,String url,android.graphics.Bitmap favicon){
                if(!live(t,v))return;prepareAutofillForNavigation(t,false);t.autofillBlocked=false;cancelReconnect(t);checkMediaOrigin(t,url);t.epoch++;t.url=url==null?"":url;t.title=t.url;t.console.clear();t.finished=false;t.failed=false;t.loading=true;saveSession();
                if(t==active()){if(pullHost!=null)pullHost.cancelGesture();cancelSource();cancelFile();closeFind();if(!address.hasFocus())setAddressText(t.url);refresh();}
            }
            @Override public void onPageFinished(WebView v,String url){
                if(!live(t,v)||url==null||!url.equals(v.getUrl()))return;
                checkMediaOrigin(t,url);t.autofillNavPending=false;t.url=url;t.title=v.getTitle()==null?url:v.getTitle();t.loading=false;t.finished=!t.failed;
                if(t.finished&&BrowserPolicy.webUri(url)!=null){store.history(url,t.title);persistNormalCookies();}
                finishDesktopReload(t,v);if(t.finished)synchronizeDesktopViewport(t,v);saveSession();
                if(t==active()){if(!address.hasFocus())setAddressText(t.url);refresh();}
            }
            @Override public void doUpdateVisitedHistory(WebView v,String url,boolean reload){
                if(live(t,v)){
                    checkMediaOrigin(t,url);
                    if(BrowserPolicy.webUri(url)!=null&&url.equals(v.getUrl())){if(!url.equals(t.url)){if(t==active()&&pullHost!=null)pullHost.cancelGesture();cancelReconnect(t);synchronizeDesktopViewport(t,v);}t.url=url;saveSession();}
                    if(t==active()){if(!address.hasFocus())setAddressText(t.url);refresh();}
                }
            }
            @Override public void onReceivedSslError(WebView v,SslErrorHandler h,SslError e){
                h.cancel();if(live(t,v)){finishDesktopReload(t,v);t.autofillBlocked=true;suspendAutofill(t,true);blockReconnect(t);revokeMediaMode(t);t.failed=true;t.finished=false;t.loading=false;if(t==active()){refresh();updateStatus("Zertifikatfehler: Verbindung blockiert.",true);}}
            }
            @Override public void onReceivedError(WebView v,WebResourceRequest q,WebResourceError e){
                if(!live(t,v))return;
                int error=e.getErrorCode();
                if(error==ERROR_FAILED_SSL_HANDSHAKE||error==ERROR_AUTHENTICATION||error==ERROR_PROXY_AUTHENTICATION||error==ERROR_UNSAFE_RESOURCE){
                    t.autofillBlocked=true;suspendAutofill(t,true);blockReconnect(t);if(t==active())refresh();
                }
                if(q.isForMainFrame()){finishDesktopReload(t,v);t.autofillBlocked=true;suspendAutofill(t,true);t.failed=true;t.finished=false;t.loading=false;if(t==active()){refresh();updateStatus("Seite konnte nicht geladen werden ("+error+").",true);}}
                scheduleReconnect(t,v,q,error);
            }
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest q,WebResourceResponse res){
                if(!live(t,v))return;int code=res.getStatusCode();
                if(ReconnectPolicy.accessError(code)||(q.isForMainFrame()&&code>=400&&code<500)){blockReconnect(t);if(t==active())refresh();}
                if(q.isForMainFrame()){t.autofillBlocked=true;suspendAutofill(t,true);if(t==active())updateStatus("HTTP "+code,true);}
            }
            @Override public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail detail){
                if(live(t,v)){if(t==active())cancelSystemAutofill();cancelReconnect(t);t.reconnect.setEnabled(false);t.mediaCompatibility.disable();t.web=null;t.desktopViewportHandler=null;t.desktopViewportUsed=false;t.originalUaMetadata=null;t.epoch++;t.finished=false;t.loading=false;t.failed=true;t.console.clear();
                    if(t==active()){hideCustom();cancelSource();cancelFile();}
                    else t.pendingRestore=BrowserPolicy.webUri(t.url)!=null;
                    detach(v);v.destroy();
                    if(t==active()){webHost.removeAllViews();showHome();refresh();updateStatus("WebView beendet. Seite bei Bedarf neu öffnen.",true);}}
                return true;
            }
        });
        w.setWebChromeClient(new WebChromeClient(){
            @Override public void onProgressChanged(WebView v,int p){if(live(t,v)){t.progress=p;if(t==active())progress.setProgress(p);}}
            @Override public void onReceivedTitle(WebView v,String title){if(live(t,v)&&title!=null){t.title=title;if(t==active())refreshTabs();}}
            @Override public boolean onConsoleMessage(ConsoleMessage m){
                if(t.web!=null&&tabs.contains(t)){
                    if(t.console.size()>=BrowserPolicy.MAX_CONSOLE)t.console.removeFirst();
                    String msg=m.message()==null?"":m.message(),source=m.sourceId()==null?"":m.sourceId();
                    if(ReconnectPolicy.securityConsole(msg)){blockReconnect(t);if(t==active())refresh();}
                    t.console.addLast(m.messageLevel()+" "+source.substring(0,Math.min(160,source.length()))+":"+m.lineNumber()+"\n"+msg.substring(0,Math.min(1024,msg.length())));
                }return true;
            }
            @Override public void onPermissionRequest(PermissionRequest request){request.deny();}
            @Override public void onGeolocationPermissionsShowPrompt(String origin,GeolocationPermissions.Callback cb){cb.invoke(origin,false,false);}
            @Override public void onShowCustomView(View view,CustomViewCallback cb){
                if(t!=active()||customView!=null||destroyed){cb.onCustomViewHidden();return;}
                dismissAddressSuggestions();
                if(pullHost!=null)pullHost.cancelGesture();
                suspendAutofill(t,true);customView=view;customCallback=cb;detach(view);
                oldSystemUi=getWindow().getDecorView().getSystemUiVisibility();
                int flags=getWindow().getAttributes().flags;oldFullscreen=(flags&WindowManager.LayoutParams.FLAG_FULLSCREEN)!=0;oldKeepScreen=(flags&WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)!=0;
                root.addView(view,new FrameLayout.LayoutParams(-1,-1));view.setBackgroundColor(Color.BLACK);
                showPipControl(t);
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN|WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
                root.requestApplyInsets();
            }
            @Override public void onHideCustomView(){hideCustom();}
            @Override public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> callback,FileChooserParams params){
                cancelFile();if(t!=active()||!live(t,view)||nextPickerRequest>=65535||
                    params.getMode()==FileChooserParams.MODE_SAVE){callback.onReceiveValue(null);return true;}
                fileCallback=callback;fileOwner=t;fileEpoch=t.epoch;fileRequest=nextPickerRequest++;
                Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);pick.addCategory(Intent.CATEGORY_OPENABLE);
                pick.setType("*/*");pick.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,params.getMode()==FileChooserParams.MODE_OPEN_MULTIPLE);
                List<String> types=new ArrayList<>();String[] accepted=params.getAcceptTypes();
                if(accepted!=null)for(String type:accepted)if(type!=null&&type.matches("[a-zA-Z0-9.+-]+/[a-zA-Z0-9.*+-]+"))types.add(type);
                if(types.size()==1)pick.setType(types.get(0));else if(!types.isEmpty())pick.putExtra(Intent.EXTRA_MIME_TYPES,types.toArray(new String[0]));
                try{startActivityForResult(pick,fileRequest);}catch(Exception e){cancelFile();toast("Dateiauswahl nicht verfügbar.");}return true;
            }
        });
        w.setFindListener((ordinal,count,done)->{
            if(t==active()&&t.web==w&&findBar.getVisibility()==View.VISIBLE)
                findCount.setText(count>0?(ordinal+1)+"/"+count:"0");
        });
        w.setDownloadListener((url,ua,disposition,mime,size)->{if(t==active()&&live(t,w))confirmDownload(url,disposition,mime,size);});
        w.setOnLongClickListener(v->handleWebLongPress(t,w));
        return w;
    }
    /** Native WebView hit testing only. Linked images have independent href/src values. */
    private boolean handleWebLongPress(Tab t,WebView w){
        long request=++webContextGeneration;
        if(!foreground||clearingData||customView!=null||t!=active()||!live(t,w))return false;
        WebView.HitTestResult hit=w.getHitTestResult();
        if(hit==null)return false;
        int type=hit.getType();
        if(type!=WebView.HitTestResult.SRC_ANCHOR_TYPE&&type!=WebView.HitTestResult.IMAGE_TYPE&&type!=WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE)return false;
        long epoch=t.epoch;
        String page=w.getUrl(),extra=hit.getExtra();
        if(BrowserPolicy.webUri(page)==null)return false;
        if(type==WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE){
            // getExtra() is not necessarily the anchor destination for a linked image.
            // Use documented href and src separately; never guess one from the other.
            android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper(),message->{
                if(!webContextCurrent(t,w,request,epoch,page))return true;
                WebView.HitTestResult current=w.getHitTestResult();
                if(current==null||current.getType()!=type||!java.util.Objects.equals(extra,current.getExtra()))return true;
                Bundle data=message.getData();
                showWebContextMenu(t,w,request,epoch,page,WebContextActions.linked(data.getString("url"),data.getString("src")));
                return true;
            });
            w.requestFocusNodeHref(handler.obtainMessage());
        }else{
            WebContextActions.Targets targets=type==WebView.HitTestResult.IMAGE_TYPE?WebContextActions.image(extra):WebContextActions.link(extra);
            showWebContextMenu(t,w,request,epoch,page,targets);
        }
        // Known image/link targets only. Ordinary text selection remains with WebView.
        return true;
    }
    private boolean webContextCurrent(Tab t,WebView w,long request,long epoch,String page){
        return foreground&&!isFinishing()&&!clearingData&&customView==null&&live(t,w)&&t==active()
            &&webContextGeneration==request&&t.epoch==epoch&&java.util.Objects.equals(page,w.getUrl());
    }
    private void showWebContextMenu(Tab t,WebView w,long request,long epoch,String page,WebContextActions.Targets targets){
        if(!webContextCurrent(t,w,request,epoch,page))return;
        List<WebContextActions.Action> actions=targets.actions();
        if(actions.isEmpty()){toast("Nur Bilder und Links mit HTTP(S)-Adresse werden unterstützt.");return;}
        String[] labels=new String[actions.size()];
        for(int i=0;i<actions.size();i++)labels[i]=actions.get(i).label;
        new AlertDialog.Builder(this).setTitle(targets.title()).setItems(labels,(d,which)->{
            if(!webContextCurrent(t,w,request,epoch,page)||which<0||which>=actions.size())return;
            WebContextActions.Action action=actions.get(which);
            switch(action.kind){
                case OPEN:
                    if(tabs.size()<BrowserPolicy.MAX_TABS){addTab(true);navigate(action.url);}
                    else toast("Maximal "+BrowserPolicy.MAX_TABS+" Tabs geöffnet.");
                    break;
                case COPY:copy(action.url);break;
                case DOWNLOAD:
                    // Same explicit confirmation, filename and destination pipeline as DownloadListener.
                    // No cookie/referrer/authorization transfer; content type/size are not guessed.
                    confirmDownload(action.url,null,null,-1);
                    break;
            }
        }).setNegativeButton("Abbrechen",null).show();
    }
    private boolean canEnterPip(Tab t){
        return t!=null&&PictureInPicturePolicy.eligible(getPackageManager().hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE),
            customView!=null,t==active()&&t.web!=null,t.failed,t.mediaCompatibility.isEnabled(),t.url);
    }
    private void showPipControl(Tab t){
        if(!canEnterPip(t))return;
        pipButton=compactButton("▣","Bild-in-Bild",this::enterVideoPip);
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(dp(54),dp(48),Gravity.TOP|Gravity.RIGHT);p.setMargins(dp(8),dp(12),dp(12),0);
        root.addView(pipButton,p);
    }
    private void enterVideoPip(){
        Tab t=active();if(!canEnterPip(t)||pipRequested||isInPictureInPictureMode())return;
        pipRequested=true;if(pipButton!=null)pipButton.setVisibility(View.GONE);
        try{
            android.app.PictureInPictureParams params=new android.app.PictureInPictureParams.Builder()
                .setAspectRatio(new android.util.Rational(16,9)).build();
            if(enterPictureInPictureMode(params)){pipSession=true;return;}
        }catch(Exception ignored){}
        pipRequested=false;if(pipButton!=null)pipButton.setVisibility(View.VISIBLE);toast("Bild-in-Bild ist auf diesem Gerät derzeit nicht verfügbar.");
    }
    @Override public void onPictureInPictureModeChanged(boolean inPip,Configuration config){
        super.onPictureInPictureModeChanged(inPip,config);pipRequested=false;
        if(inPip){pipSession=true;if(pipButton!=null)pipButton.setVisibility(View.GONE);cancelReconnect(active());}
        else if(pipButton!=null)pipButton.setVisibility(canEnterPip(active())?View.VISIBLE:View.GONE);
    }
    private void hideCustom(){
        if(customView==null)return;View v=customView;WebChromeClient.CustomViewCallback cb=customCallback;
        customView=null;customCallback=null;detach(v);
        pipRequested=false;if(pipButton!=null){detach(pipButton);pipButton=null;}
        if(!oldFullscreen)getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if(!oldKeepScreen)getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(oldSystemUi);root.requestApplyInsets();
        if(cb!=null)cb.onCustomViewHidden();updateWebFrame(active());syncAutofill();if(isInPictureInPictureMode()&&!destroyed)finish();
    }
    private void cancelFile(){ValueCallback<Uri[]> callback=fileCallback;fileCallback=null;fileOwner=null;fileRequest=-1;if(callback!=null)callback.onReceiveValue(null);}
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==DOWNLOAD_FOLDER_REQUEST){
            if(resultCode==RESULT_OK&&data!=null&&data.getData()!=null){
                try{destinations.choose(data.getData(),data.getFlags());toast("Download-Zielordner gespeichert.");}
                catch(Exception e){toast("Bitte einen beschreibbaren lokalen Ordner auswählen. Bisherige Einstellung bleibt erhalten.");}
            }return;
        }
        if(requestCode==BOOKMARK_IMPORT_REQUEST){if(resultCode==RESULT_OK&&data!=null)readBookmarkImport(data.getData());return;}
        if(requestCode!=fileRequest||fileCallback==null)return;
        ValueCallback<Uri[]> cb=fileCallback;Tab owner=fileOwner;long capturedEpoch=fileEpoch;fileCallback=null;fileOwner=null;fileRequest=-1;
        if(resultCode!=RESULT_OK||data==null||owner!=active()||owner.web==null||owner.epoch!=capturedEpoch){cb.onReceiveValue(null);return;}
        List<Uri> uris=new ArrayList<>();
        ClipData clip=data.getClipData();
        if(clip!=null&&clip.getItemCount()<=16){for(int i=0;i<clip.getItemCount();i++){Uri u=clip.getItemAt(i).getUri();if(u!=null&&"content".equals(u.getScheme()))uris.add(u);}}
        else if(clip==null&&data.getData()!=null&&"content".equals(data.getData().getScheme()))uris.add(data.getData());
        cb.onReceiveValue(uris.isEmpty()?null:uris.toArray(new Uri[0]));
    }
    private void refresh(){
        Tab t=active();if(t==null)return;
        progress.setVisibility(t.loading?View.VISIBLE:View.GONE);progress.setProgress(t.progress);
        String msg=t.failed?"Seite nicht vollständig geladen":t.loading?"Lädt …":BrowserPolicy.engineNavigationOrigin(t.url)==null?"Bereit":BrowserPolicy.engineNavigationIsHttp(t.url)?"HTTP · unverschlüsselt":"HTTPS";
        updateStatus(msg,t.failed||BrowserPolicy.engineNavigationIsHttp(t.url));refreshTabs();syncAutofill();
    }
    private void updateStatus(String msg,boolean warning){
        Tab t=active();boolean http=t!=null&&BrowserPolicy.engineNavigationIsHttp(t.url);
        if(t!=null&&!t.reconnectNotice.isEmpty()){msg=t.reconnectNotice+" — "+msg;warning=true;}
        BrowserChromeStatus info=BrowserChromeStatus.of(msg,warning,http,t!=null&&t.mediaCompatibility.isEnabled());
        status.setText(info.text);status.setTextColor(info.warning?WARN:MUTED);
        // Never hide the HTTP warning or an actual error in the clean page view.
        status.setVisibility(info.visible?View.VISIBLE:View.GONE);
    }
    private void refreshTabs(){
        int n=tabs.size();String description=n+" offene Tabs – auswählen oder schließen";
        tabCount.setText(Integer.toString(n));tabCount.setContentDescription(description);tabCount.setTooltipText(description);
    }
    private void tabMenu(){
        dismissAddressSuggestions();
        if(destroyed||clearingData)return;
        LinearLayout rows=line(true);rows.setPadding(dp(12),dp(6),dp(12),dp(6));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        scroll.addView(rows,new ScrollView.LayoutParams(-1,-2));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Tabs").setView(scroll)
            .setNeutralButton("Alle Tabs schließen",(d,i)->confirmCloseAllTabs())
            .setNegativeButton("Schließen",null).create();
        renderTabRows(rows,dialog);dialog.show();
    }
    private void renderTabRows(LinearLayout rows,AlertDialog dialog){
        rows.removeAllViews();
        for(Tab tab:new ArrayList<>(tabs)){
            boolean current=tab==active();int number=rows.getChildCount()+1;
            String title=TabCaption.shortName(tab.title,tab.url);
            LinearLayout row=line(false);row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(box(current?PANEL:BG,current?BLUE:0xff24354b));
            LinearLayout.LayoutParams rowLp=new LinearLayout.LayoutParams(-1,-2);
            rowLp.setMargins(0,0,0,dp(6));rows.addView(row,rowLp);
            TextView name=label(number+". "+(current?"● ":tab.pendingRestore?"◷ ":"")+title,16,current?BLUE:TEXT);
            name.setGravity(Gravity.CENTER_VERTICAL);name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            name.setMinHeight(dp(52));name.setPadding(dp(12),0,dp(8),0);
            name.setFocusable(true);name.setSelected(current);
            name.setContentDescription((current?"Aktiver Tab ":"Tab öffnen ")+number+": "+title+(tab.pendingRestore?" – wird bei Auswahl neu geladen":""));
            name.setOnClickListener(v->{
                int index=tabs.indexOf(tab);if(index<0||clearingData||destroyed)return;
                dialog.dismiss();switchTab(index);
            });
            row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
            Button close=button("×",()->{
                int index=tabs.indexOf(tab);if(index<0||clearingData||destroyed)return;
                closeTab(index);renderTabRows(rows,dialog);
            });
            close.setTextSize(22);close.setTypeface(Typeface.DEFAULT,Typeface.BOLD);close.setPadding(0,0,0,0);
            close.setContentDescription("Tab schließen: "+title);
            close.setTooltipText("Tab schließen");
            LinearLayout.LayoutParams closeLp=new LinearLayout.LayoutParams(dp(48),dp(48));
            closeLp.setMargins(0,dp(2),dp(2),dp(2));row.addView(close,closeLp);
        }
    }
    private void showFind(){
        Tab t=active();if(t==null||t.web==null){toast("Öffne zuerst eine Webseite.");return;}
        findBar.setVisibility(View.VISIBLE);findText.requestFocus();
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(findText,InputMethodManager.SHOW_IMPLICIT);
    }
    private void runFind(){
        Tab t=active();if(t==null||t.web==null)return;
        String q=findText.getText().toString();
        if(q.length()>256){toast("Suchbegriff zu lang.");return;}
        if(q.isEmpty()){t.web.clearMatches();findCount.setText("");return;}
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(findText.getWindowToken(),0);
        t.web.findAllAsync(q);findText.clearFocus();
    }
    private void findNext(boolean forward){
        Tab t=active();if(t!=null&&t.web!=null)t.web.findNext(forward);
    }
    private void closeFind(){
        if(findBar==null||findBar.getVisibility()!=View.VISIBLE)return;
        Tab t=active();if(t!=null&&t.web!=null)t.web.clearMatches();
        findBar.setVisibility(View.GONE);findText.setText("");findCount.setText("");
    }
    private void sharePage(){
        Tab t=active();if(t==null||BrowserPolicy.webUri(t.url)==null)return;
        Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,t.url);
        startActivity(Intent.createChooser(send,"Adresse teilen"));
    }
    /** Always keep the WebView at the real host size. Chromium owns page zoom and
     * rasterization; no huge hardware canvas or Android View transform in desktop mode. */
    private void updateWebFrame(Tab t){
        if(t==null||t.web==null||t!=active()||webHost==null||customView!=null||t.web.getParent()!=webHost)return;
        WebView w=t.web;
        ViewGroup.LayoutParams current=w.getLayoutParams();
        if(current==null||current.width!=-1||current.height!=-1)
            w.setLayoutParams(new FrameLayout.LayoutParams(-1,-1));
        if(w.getScaleX()!=1f)w.setScaleX(1f);
        if(w.getScaleY()!=1f)w.setScaleY(1f);
    }
    private void applyDesktopPresentation(Tab t,WebView web){
        WebSettings settings=web.getSettings();
        // Capture the real metadata before changing the UA, then set the mobile hint
        // after the UA override because WebView can also update client hints.
        boolean hints=androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.USER_AGENT_METADATA);
        if(hints&&t.desktop&&t.originalUaMetadata==null){
            try{t.originalUaMetadata=androidx.webkit.WebSettingsCompat.getUserAgentMetadata(settings);}catch(RuntimeException ignored){}
        }
        // Keep real-sized compositor and let Chromium fit the CSS viewport.
        // WebView has no public equivalent to Chrome's ignore-meta-viewport preference.
        settings.setUseWideViewPort(true);settings.setLoadWithOverviewMode(true);
        boolean earlyViewport=configureDesktopViewport(t,web);
        int width=webHost!=null&&webHost.getWidth()>0?webHost.getWidth():getResources().getDisplayMetrics().widthPixels;
        web.setInitialScale(t.desktop&&!earlyViewport?DesktopFrame.initialScalePercent(width,getResources().getDisplayMetrics().density):0);
        String original=WebSettings.getDefaultUserAgent(this);
        settings.setUserAgentString(t.desktop?DesktopPresentation.desktopUserAgent(original):original);
        if(hints&&t.originalUaMetadata!=null){
            try{
                if(t.desktop)androidx.webkit.WebSettingsCompat.setUserAgentMetadata(settings,new androidx.webkit.UserAgentMetadata.Builder(t.originalUaMetadata).setMobile(false).build());
                else {androidx.webkit.WebSettingsCompat.setUserAgentMetadata(settings,t.originalUaMetadata);t.originalUaMetadata=null;}
            }catch(RuntimeException ignored){}
        }
    }
    private static final String DESKTOP_VIEWPORT_OFF="window.dispatchEvent(new Event('rocky-desktop-viewport-off'));";
    private void synchronizeDesktopViewport(Tab t,WebView web){
        if(!live(t,web))return;
        if(t.desktop&&t.desktopViewportHandler!=null&&!desktopViewportScript.isEmpty()){
            // Reconcile cached documents and same-document history transitions.
            // The local script is idempotent and only touches viewport metadata.
            web.evaluateJavascript(desktopViewportScript,null);
        }else if(!t.desktop&&t.desktopViewportUsed){
            web.evaluateJavascript(DESKTOP_VIEWPORT_OFF,null);
        }
    }
    private boolean configureDesktopViewport(Tab t,WebView web){
        // Register only for subsequent documents when desktop mode is explicitly on.
        // No JavaScript bridge, no network fetch and no changes to security settings.
        if(t.desktopViewportHandler!=null){
            try{t.desktopViewportHandler.remove();}catch(RuntimeException ignored){}
            t.desktopViewportHandler=null;
        }
        if(!t.desktop||desktopViewportScript.isEmpty()||!androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.DOCUMENT_START_SCRIPT))return false;
        try{
            t.desktopViewportHandler=androidx.webkit.WebViewCompat.addDocumentStartJavaScript(web,desktopViewportScript,java.util.Collections.singleton("*"));
            t.desktopViewportUsed=true;return true;
        }catch(RuntimeException ignored){return false;}
    }
    private void finishDesktopReload(Tab t,WebView web){
        if(t!=null&&web!=null&&t.desktopReload&&t.web==web){
            t.desktopReload=false;t.desktopReloadGeneration++;
            web.getSettings().setCacheMode(WebSettings.LOAD_DEFAULT);
        }
    }
    private void toggleDesktop(){
        Tab t=active();if(t==null||clearingData||customView!=null)return;
        WebView web=t.web;
        dismissAddressSuggestions();if(web!=null&&t.loading)web.stopLoading();
        finishDesktopReload(t,web);
        t.desktop=!t.desktop;sessionStore.setDesktopDefault(t.desktop);saveSession();
        if(web==null){toast("Desktop-Modus: "+(t.desktop?"EIN":"AUS"));return;}
        if(!t.desktop&&t.desktopViewportUsed)web.evaluateJavascript(DESKTOP_VIEWPORT_OFF,null);
        resetReconnect(t);prepareAutofillForNavigation(t,true);
        // An explicitly requested presentation change gets one fresh reload, not
        // a global cache wipe or cookie reset. End cache bypass on finish or timeout.
        long generation=++t.desktopReloadGeneration;t.desktopReload=true;
        web.getSettings().setCacheMode(WebSettings.LOAD_NO_CACHE);
        applyDesktopPresentation(t,web);updateWebFrame(t);web.reload();
        root.postDelayed(()->{if(live(t,web)&&generation==t.desktopReloadGeneration)finishDesktopReload(t,web);},15000);
        toast("Desktop-Modus: "+(t.desktop?(t.desktopViewportHandler!=null?"EIN":"EIN (WebView begrenzt)"):"AUS"));
    }
    private void bookmark(){
        Tab t=active();if(t==null||BrowserPolicy.webUri(t.url)==null)return;
        String url=t.url,title=t.title;
        if(store.isBookmarked(url)){store.removeBookmark(url);toast("Lesezeichen entfernt.");refresh();return;}
        if(store.read(true).size()>=128){toast("Lesezeichenlimit erreicht. Entferne zuerst einen Eintrag.");return;}
        chooseFolder("Lesezeichen speichern",folder->{
            if(store.isBookmarked(url)||store.read(true).size()>=128)return;
            if(store.toggleBookmark(url,title)){store.moveBookmark(url,folder);toast("Lesezeichen gespeichert.");refresh();}
        });
    }
    private void chooseFolder(String heading,java.util.function.Consumer<String> action){
        List<String> paths=new ArrayList<>(store.folders());paths.sort(String.CASE_INSENSITIVE_ORDER);paths.add(0,"");
        String[] labels=new String[paths.size()];for(int i=0;i<paths.size();i++)labels[i]=paths.get(i).isEmpty()?"Hauptordner":paths.get(i);
        new AlertDialog.Builder(this).setTitle(heading).setItems(labels,(d,i)->action.accept(paths.get(i))).setNegativeButton("Abbrechen",null).show();
    }
    private void showList(boolean bookmarks){
        if(bookmarks){showBookmarkFolder("",false);return;}
        List<BrowserStore.Entry> list=store.read(false);
        String[] labels=new String[list.size()];for(int i=0;i<list.size();i++)labels[i]=list.get(i).label();
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle("Verlauf").setNegativeButton("Schließen",null).setNeutralButton("Verlauf löschen",(d,w)->confirmClearHistory());
        if(labels.length==0)builder.setMessage("Noch keine Einträge.");else builder.setItems(labels,(d,i)->navigate(list.get(i).url));builder.show();
    }
    private void showBookmarkFolder(String path,boolean imported){
        List<BrowserStore.Entry> entries=imported?store.imported():store.read(true);
        List<String> folders=imported?new ArrayList<>():new ArrayList<>(store.folders());
        if(imported)for(BrowserStore.Entry e:entries)if(!e.folder.isEmpty()&&!folders.contains(e.folder))folders.add(e.folder);
        List<String> labels=new ArrayList<>();List<Runnable> actions=new ArrayList<>();
        if(!path.isEmpty()){
            int slash=path.lastIndexOf('/');String parent=slash<0?"":path.substring(0,slash);
            labels.add("‹ Übergeordneter Ordner");actions.add(()->showBookmarkFolder(parent,imported));
        }else if(!imported){
            labels.add("📁 Importierte Chrome-Favoriten");actions.add(()->showBookmarkFolder("",true));
        }else{
            labels.add("‹ Rocky-Favoriten");actions.add(()->showBookmarkFolder("",false));
            labels.add("Chrome-HTML-Datei importieren");actions.add(this::pickBookmarkImport);
        }
        for(String f:BookmarkFolders.children(path,folders)){
            labels.add("📁 "+f.substring(f.lastIndexOf('/')+1));actions.add(()->showBookmarkFolder(f,imported));
        }
        for(BrowserStore.Entry entry:entries)if(entry.folder.equals(path)){
            labels.add(BookmarkFolders.displayTitle(entry.title,entry.url));actions.add(()->{
                if(imported){navigate(entry.url);return;}
                new AlertDialog.Builder(this).setTitle(BookmarkFolders.displayTitle(entry.title,entry.url))
                    .setItems(new String[]{"Öffnen","In Ordner verschieben","Entfernen"},(d,i)->{
                        if(i==0)navigate(entry.url);
                        else if(i==1)chooseFolder("In Ordner verschieben",folder->{store.moveBookmark(entry.url,folder);showBookmarkFolder(folder,false);});
                        else new AlertDialog.Builder(this).setTitle("Lesezeichen entfernen?").setMessage(entry.label()).setNegativeButton("Abbrechen",null).setPositiveButton("Entfernen",(a,b)->{store.removeBookmark(entry.url);refresh();showBookmarkFolder(path,false);}).show();
                    }).setNegativeButton("Zurück",(d,i)->showBookmarkFolder(path,false)).show();
            });
        }
        String title=(imported?"Chrome-Import":"Rocky-Favoriten")+(path.isEmpty()?"":" / "+path);
        AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle(title).setNegativeButton("Schließen",null);
        if(labels.isEmpty())dialog.setMessage("Noch keine Einträge.");else dialog.setItems(labels.toArray(new String[0]),(d,i)->actions.get(i).run());
        if(!imported){dialog.setPositiveButton("Ordner anlegen",(d,i)->newBookmarkFolder(path));
            if(!path.isEmpty())dialog.setNeutralButton("Leeren Ordner löschen",(d,i)->new AlertDialog.Builder(this).setTitle("Leeren Ordner löschen?").setMessage(path).setNegativeButton("Abbrechen",(a,b)->showBookmarkFolder(path,false)).setPositiveButton("Löschen",(a,b)->{
                if(!store.deleteEmptyFolder(path)){toast("Nur leere Ordner lassen sich löschen.");showBookmarkFolder(path,false);}
                else{int slash=path.lastIndexOf('/');showBookmarkFolder(slash<0?"":path.substring(0,slash),false);}
            }).show());
        }
        dialog.show();
    }
    private void newBookmarkFolder(String parent){
        EditText name=new EditText(this);name.setSingleLine(true);name.setHint("Ordnername");name.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(64)});
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Neuer Favoritenordner").setView(name).setNegativeButton("Abbrechen",(a,b)->showBookmarkFolder(parent,false)).setPositiveButton("Anlegen",null).create();
        d.show();d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String n=name.getText().toString();if(!store.addFolder(parent,n)){name.setError("Name ungültig, vorhanden oder Ordnerlimit erreicht.");return;}
            d.dismiss();showBookmarkFolder(BookmarkFolders.join(parent,n),false);
        });
    }
    private void pickBookmarkImport(){
        if(bookmarkImportBusy){toast("Ein Import wird bereits gelesen.");return;}
        try{Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");startActivityForResult(intent,BOOKMARK_IMPORT_REQUEST);}
        catch(Exception e){toast("Dateiauswahl konnte nicht geöffnet werden.");}
    }
    private void readBookmarkImport(Uri uri){
        if(uri==null||!"content".equals(uri.getScheme())||bookmarkImportBusy)return;bookmarkImportBusy=true;
        try{bookmarkImportWorker.submit(()->{
            try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){
                if(in==null)throw new IllegalArgumentException();byte[] buf=new byte[8192];int n;
                while((n=in.read(buf))!=-1){if(out.size()+n>BookmarkFolders.MAX_BYTES)throw new IllegalArgumentException();out.write(buf,0,n);}
                List<BookmarkFolders.Link> links=BookmarkFolders.parse(out.toString("UTF-8"));
                runOnUiThread(()->{
                    bookmarkImportBusy=false;if(destroyed)return;
                    new AlertDialog.Builder(this).setTitle("Chrome-Favoriten importieren?").setMessage(links.size()+" gültige HTTP(S)-Lesezeichen. Ersetzt nur den bisherigen Chrome-Import. Rocky-Favoriten bleiben unverändert. Kein Google-Login oder Live-Sync.")
                        .setNegativeButton("Abbrechen",null).setPositiveButton("Importieren",(d,i)->{if(store.replaceImported(links)){toast("Chrome-Favoriten importiert.");showBookmarkFolder("",true);}else toast("Import zu groß; bisherige Favoriten bleiben erhalten.");}).show();
                });
            }catch(Exception|StackOverflowError e){runOnUiThread(()->{bookmarkImportBusy=false;if(!destroyed)toast("Kein gültiger Chrome-HTML-Export oder Importlimit erreicht.");});}
        });}catch(RejectedExecutionException e){bookmarkImportBusy=false;toast("Import nicht verfügbar.");}
    }
    private void developerMenu(){
        Tab t=active();if(t==null||t.web==null){toast("Öffne zuerst eine Webseite.");return;}
        new AlertDialog.Builder(this).setTitle("Developer Tools").setItems(new String[]{"Aktuelles DOM ansehen","HTML-Quelltext (neuer GET)","JavaScript-Konsole","Seiteninfo"},(d,i)->{
            if(t!=active()||!tabs.contains(t)||t.web==null)return;
            if(i==0)readDom(t);else if(i==1)confirmSource(t);else if(i==2)showText("Konsole (nur lokal)",String.join("\n\n",t.console),"Bis zu 100 lokale Tab-Meldungen seit Navigationsstart (inkl. Frames)",false);else showPageInfo(t);
        }).show();
    }
    private void showPageInfo(Tab t){
        if(t!=active()||t.web==null)return;
        final WebView w=t.web;final long epoch=t.epoch;
        final String base=t.url+"\n\nTitel: "+t.title+"\n\nModus: "+(t.desktop?"Desktop":"Mobil")+"\n\nUser-Agent: "+w.getSettings().getUserAgentString()+"\n\nNative WebView-Breite: "+Math.round(w.getWidth()/getResources().getDisplayMetrics().density)+" dp\nAnsichtsmaßstab: "+String.format(java.util.Locale.ROOT,"%.2f",w.getScaleX());
        final String hint="WebView · "+(BrowserPolicy.engineNavigationIsHttp(t.url)?"HTTP unverschlüsselt":"HTTPS");
        if(!t.finished){showText("Seiteninfo",base,hint,false);return;}
        w.evaluateJavascript("(function(){return {layout:document.documentElement.clientWidth,inner:window.innerWidth,screen:screen.width,scale:window.visualViewport?window.visualViewport.scale:null,wide:matchMedia('(min-width: 1024px)').matches};})()",raw->{
            if(!foreground||!live(t,w)||t!=active()||epoch!=t.epoch)return;
            String details="";
            try{
                JSONObject o=new JSONObject(raw);
                int layout=o.optInt("layout",-1),inner=o.optInt("inner",-1),screen=o.optInt("screen",-1);
                if(layout>=0&&inner>=0&&screen>=0)details="\n\nLayoutbreite: "+layout+" CSS-px\nFensterbreite: "+inner+" CSS-px\nBildschirmbreite: "+screen+" CSS-px\nDesktop-CSS (≥1024): "+(o.optBoolean("wide")?"JA":"NEIN");
                double scale=o.optDouble("scale",Double.NaN);
                if(Double.isFinite(scale)&&scale>0&&scale<100)details+="\nZoom: "+String.format(java.util.Locale.ROOT,"%.2f",scale);
            }catch(Exception ignored){}
            showText("Seiteninfo",base+details,hint,false);
        });
    }
    private void readDom(Tab t){
        if(!t.finished||BrowserPolicy.webUri(t.url)==null||domScript.isEmpty()){toast("Warte, bis die Seite vollständig geladen ist.");return;}
        final long epoch=t.epoch;final WebView w=t.web;final String url=t.url;
        w.evaluateJavascript(domScript,raw->{
            if(!foreground||!live(t,w)||t!=active()||epoch!=t.epoch||!url.equals(t.url))return;
            try{
                if(raw==null||raw.length()>8*BrowserPolicy.MAX_SOURCE_BYTES+16384)throw new IllegalArgumentException();
                Object outer=new JSONTokener(raw).nextValue();if(!(outer instanceof String))throw new IllegalArgumentException();
                JSONObject o=new JSONObject((String)outer);String html=o.getString("html");
                if(html.length()>BrowserPolicy.MAX_SOURCE_BYTES)throw new IllegalArgumentException();
                boolean cut=o.getBoolean("truncated");if(!html.isEmpty()&&Character.isHighSurrogate(html.charAt(html.length()-1))){html=html.substring(0,html.length()-1);cut=true;}
                showText("Aktuelles DOM",html,"Live-DOM, nicht ursprüngliche Serverantwort · sensible Formularfeldwerte ausgeblendet",cut);
            }catch(Exception e){toast("DOM konnte nicht gelesen werden.");}
        });
    }
    private void confirmSource(Tab t){
        if(!t.finished||BrowserPolicy.webUri(t.url)==null){toast("Warte, bis die Seite vollständig geladen ist.");return;}
        final String url=t.url;final long epoch=t.epoch;
        new AlertDialog.Builder(this).setTitle("HTML-Quelltext").setMessage("Ruft diese Adresse ausdrücklich erneut als GET ab. Keine WebView-Cookies werden kopiert. Die Serverantwort kann vom aktuell sichtbaren DOM abweichen.\n\n"+url)
            .setNegativeButton("Abbrechen",null).setPositiveButton("Abrufen",(d,w)->{
                if(t!=active()||epoch!=t.epoch)return;
                cancelSource();long request=sourceGeneration;updateStatus("Quelltext wird separat abgerufen …",false);
                try {sourceJob=sourceExecutor.submit(()->{
                    try{SourceFetcher.Result result=SourceFetcher.fetch(url);
                        runOnUiThread(()->{if(foreground&&!destroyed&&request==sourceGeneration&&t==active()&&epoch==t.epoch){refresh();showText("Server-Quelltext",result.text,result.detail+" · neuer GET, nicht Live-DOM",result.truncated);}});
                    }catch(Exception e){runOnUiThread(()->{if(foreground&&!destroyed&&request==sourceGeneration&&t==active()&&epoch==t.epoch){refresh();toast("Quelltextabruf fehlgeschlagen: "+e.getClass().getSimpleName());}});}
                });}catch(RejectedExecutionException busy){refresh();toast("Quelltextabruf beschäftigt. Bitte kurz warten.");}
            }).show();
    }
    private void showText(String title,String content,String detail,boolean truncated){
        // Native TextViews only; the captured HTML is never executed or loaded into another WebView.
        LinearLayout body=line(true);body.setPadding(dp(10),dp(6),dp(10),dp(6));
        TextView meta=label(detail+(truncated?" · gekürzter Auszug":""),13,MUTED);body.addView(meta);
        EditText search=new EditText(this);search.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);search.setSingleLine(true);search.setTextSize(14);search.setHint("Im Inhalt suchen");body.addView(search);
        TextView counter=label("",12,BLUE);body.addView(counter);
        ScrollView scroll=new ScrollView(this);TextView code=label("",12,TEXT);code.setTypeface(Typeface.MONOSPACE);code.setTextIsSelectable(true);
        code.setPadding(dp(5),dp(5),dp(5),dp(5));scroll.addView(code,new ScrollView.LayoutParams(-1,-2));
        int height=Math.max(dp(90),Math.min(dp(360),getResources().getDisplayMetrics().heightPixels/3));
        final int[] page={0},found={0};Runnable refreshPage=()->{code.setText(BrowserPolicy.page(content,page[0]));counter.setText("Seite "+(page[0]+1)+"/"+BrowserPolicy.pageCount(content)+" · "+content.length()+" Zeichen");scroll.scrollTo(0,0);};
        LinearLayout bar=line(false);
        addAction(bar,button("‹",()->{if(page[0]>0)page[0]--;refreshPage.run();}));
        addAction(bar,button("›",()->{if(page[0]+1<BrowserPolicy.pageCount(content))page[0]++;refreshPage.run();}));
        addAction(bar,button("Suchen",()->{String q=search.getText().toString();if(q.isEmpty())return;int i=content.indexOf(q,found[0]);if(i<0)i=content.indexOf(q);if(i<0){toast("Nicht gefunden.");return;}found[0]=i+q.length();page[0]=Math.min(i/BrowserPolicy.PAGE_CHARS,BrowserPolicy.pageCount(content)-1);refreshPage.run();}));
        addAction(bar,button("Seite kopieren",()->copy(BrowserPolicy.page(content,page[0]))));body.addView(horizontal(bar));body.addView(scroll,new LinearLayout.LayoutParams(-1,height));refreshPage.run();
        ScrollView outer=new ScrollView(this);outer.addView(body);
        scroll.setOnTouchListener((v,e)->{v.getParent().requestDisallowInterceptTouchEvent(true);return false;});
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(title).setView(outer).setPositiveButton("Schließen",null).create();
        dialog.show();dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }
    private String downloadIds(){return destinations.index();}
    private void startDownloadPoll(){if(root!=null){root.removeCallbacks(downloadPoll);if(foreground)root.post(downloadPoll);}}
    private void showDownloadFolderSettings(){
        DownloadDestinations.Folder folder=destinations.current();
        String state=folder.custom()?folder.label+(destinations.usable(folder)?"":" (Zugriff fehlt)"):"Downloads (Standard)";
        new AlertDialog.Builder(this).setTitle("Download-Zielordner").setMessage(state+"\n\nEigene lokale Ordner werden über die Android-Dateiauswahl freigegeben. Downloads laufen zunächst im Android-DownloadManager; Rocky überträgt die fertige Datei beim geöffneten Browser. Ist der Browser geschlossen, beim nächsten Öffnen. Bei Android 8/9 liegt der Standard im App-Downloadordner.")
            .setNegativeButton("Schließen",null).setPositiveButton("Ordner auswählen",(d,i)->{
                try{Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
                    startActivityForResult(intent,DOWNLOAD_FOLDER_REQUEST);
                }catch(Exception e){toast("Dateiauswahl nicht verfügbar.");}
            }).setNeutralButton("Standard Downloads",(d,i)->{toast(destinations.reset()?"Standardordner wiederhergestellt.":"Einstellung konnte nicht geändert werden.");}).show();
    }
    private static final class DownloadRow {
        long id,bytes,total;int status,reason;String title,mime;DownloadDestinations.Job job;
        boolean sourceReady(){return status==DownloadManager.STATUS_SUCCESSFUL;}
        boolean complete(){return job==null?sourceReady():job.state==DownloadDestinations.DONE;}
        String detail(android.content.Context context){
            String state=DownloadStatusPolicy.label(status,reason);
            if(job!=null){
                if(job.state==DownloadDestinations.DONE)state="Fertig · "+job.label;
                else if(job.state==DownloadDestinations.COPYING)state="Übergabe läuft · "+job.label;
                else if(job.state==DownloadDestinations.ERROR&&sourceReady())state="Übergabe fehlgeschlagen · "+job.label;
                else if(job.state==DownloadDestinations.ERROR)state+=" · "+job.label;
                else if(sourceReady())state="Übergabe ausstehend · "+job.label;
                else state+=" · "+job.label;
            }
            int pct=DownloadIndex.percent(bytes,total);
            String loaded=bytes>=0?android.text.format.Formatter.formatFileSize(context,bytes):"";
            String full=total>0?android.text.format.Formatter.formatFileSize(context,total):"";
            if(complete())return state+(full.isEmpty()?"":" · "+full);
            if(!loaded.isEmpty()&&!full.isEmpty())return state+"\n"+loaded+" / "+full+(pct>=0?" · "+pct+" %":"");
            if(!loaded.isEmpty())return state+"\n"+loaded+" geladen · Gesamtgröße unbekannt";
            return state;

        }
    }
    private List<DownloadRow> queryDownloads()throws java.io.IOException{
        List<Long> ids=DownloadIndex.read(downloadIds());List<DownloadRow> rows=new ArrayList<>();
        if(ids.isEmpty())return rows;long[] keys=new long[ids.size()];for(int i=0;i<keys.length;i++)keys[i]=ids.get(i);
        DownloadManager dm=(DownloadManager)getSystemService(DOWNLOAD_SERVICE);
        java.util.Map<Long,DownloadRow> byId=new java.util.HashMap<>();
        try(android.database.Cursor c=dm.query(new DownloadManager.Query().setFilterById(keys))){
            if(c==null)throw new java.io.IOException("Downloadstatus nicht verfügbar");
            while(c.moveToNext()){
                DownloadRow r=new DownloadRow();r.id=c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_ID));
                if(!ids.contains(r.id))continue;
                r.title=c.getString(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE));r.mime=c.getString(c.getColumnIndexOrThrow(DownloadManager.COLUMN_MEDIA_TYPE));
                r.status=c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));r.reason=c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));r.bytes=c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));r.total=c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                byId.put(r.id,r);
            }
        }catch(Exception e){throw new java.io.IOException("Downloadstatus konnte nicht gelesen werden.",e);}
        for(long id:ids){
            DownloadRow r=byId.get(id);
            if(r==null){r=new DownloadRow();r.id=id;r.title="Download nicht mehr verfügbar";r.total=-1;r.bytes=-1;}
            r.job=destinations.job(id);
            if(r.job!=null){r.title=r.job.name;r.mime=r.job.mime;if(r.job.state==DownloadDestinations.DONE){r.bytes=r.job.size;r.total=r.job.size;}}
            rows.add(r);
        }
        return rows;
    }
    private void openAndroidDownloads(){
        try{startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS));}
        catch(Exception e){toast("Android-Downloadansicht ist auf diesem Gerät nicht verfügbar.");}
    }
    private void showDownloads(){
        if(downloadDialog!=null&&downloadDialog.isShowing())return;
        LinearLayout body=line(true);body.setPadding(dp(12),dp(8),dp(12),dp(8));
        body.addView(label("Live-Status der Downloads dieses Browsers. Android verwaltet Übertragung und Wiederholungen; Ausblenden der Meldung ist kein Abbruch.",13,MUTED));
        EditText search=new EditText(this);search.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);search.setSingleLine(true);search.setHint("Dateiname suchen");body.addView(search);
        Spinner filter=new Spinner(this);ArrayAdapter<String> types=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Alle","Videos","Audio","Bilder","Sonstige"});filter.setAdapter(types);body.addView(filter);
        TextView timestamp=label("Status wird gelesen …",12,BLUE);body.addView(timestamp);
        ListView list=new ListView(this);body.addView(list,new LinearLayout.LayoutParams(-1,Math.max(dp(120),getResources().getDisplayMetrics().heightPixels/3)));
        List<DownloadRow> all=new ArrayList<>(),visible=new ArrayList<>();
        List<String> shown=new ArrayList<>();
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new ArrayList<String>());
        list.setAdapter(adapter);
        Runnable render=()->{
            visible.clear();List<String> labels=new ArrayList<>();
            for(DownloadRow row:all)if(DownloadIndex.matches(row.title,row.mime,filter.getSelectedItemPosition(),search.getText().toString())){
                visible.add(row);labels.add((row.title==null?"Download":row.title)+"\n"+row.detail(this));
            }
            if(shown.equals(labels))return;
            int first=list.getFirstVisiblePosition(),top=list.getChildCount()>0?list.getChildAt(0).getTop():0;
            shown.clear();shown.addAll(labels);adapter.setNotifyOnChange(false);adapter.clear();adapter.addAll(labels);adapter.notifyDataSetChanged();
            if(!labels.isEmpty())list.setSelectionFromTop(Math.max(0,Math.min(first,labels.size()-1)),top);
        };
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Downloads").setView(body).setNeutralButton("Zielordner",(d,w)->showDownloadFolderSettings()).setNegativeButton("Schließen",null).create();
        final boolean[] reading={false},again={false};
        Runnable reload=new Runnable(){@Override public void run(){
            if(!foreground||destroyed||downloadDialog!=dialog||!dialog.isShowing())return;
            if(reading[0]){again[0]=true;return;}reading[0]=true;
            try{downloadUiWorker.execute(()->{
                List<DownloadRow> result=null;
                try{result=queryDownloads();}catch(Exception ignored){}
                List<DownloadRow> current=result;
                runOnUiThread(()->{
                    reading[0]=false;
                    if(destroyed||!foreground||downloadDialog!=dialog||!dialog.isShowing())return;
                    if(current!=null){
                        all.clear();all.addAll(current);render.run();
                        timestamp.setText("Live · "+new java.text.SimpleDateFormat("HH:mm:ss",java.util.Locale.GERMAN).format(new java.util.Date()));
                    }else timestamp.setText("Status gerade nicht lesbar – vorherige Anzeige bleibt erhalten.");
                    if(again[0]){again[0]=false;run();}
                });
            });}catch(RejectedExecutionException e){reading[0]=false;}
        }};
        Runnable tick=new Runnable(){@Override public void run(){
            if(!foreground||destroyed||downloadDialog!=dialog||!dialog.isShowing())return;
            reload.run();downloadUiHandler.postDelayed(this,1500);
        }};
        LinearLayout controls=line(false);addAction(controls,button("Aktualisieren",reload));addAction(controls,button("Android-Downloads",this::openAndroidDownloads));
        Button restore=new Button(this);restore.setText("Laufende wieder anzeigen");restore.setAllCaps(false);restore.setTextColor(TEXT);restore.setBackground(box(PANEL,BLUE));restore.setMinHeight(dp(48));restore.setPadding(dp(13),0,dp(13),0);
        restore.setOnClickListener(v->{
            restore.setEnabled(false);
            try{downloadUiWorker.execute(()->{
                int recovered=-1;
                try{destinations.restorePending();recovered=destinations.restoreActive();}catch(Exception ignored){}
                int count=recovered;
                runOnUiThread(()->{
                    if(destroyed||downloadDialog!=dialog||!dialog.isShowing())return;
                    restore.setEnabled(true);toast(count<0?"Laufende Downloads konnten nicht gelesen werden.":count==0?"Keine weiteren aktiven Downloads gefunden.":count+" aktive Downloads wieder in der Liste.");
                    startDownloadPoll();reload.run();
                });
            });}catch(RejectedExecutionException e){restore.setEnabled(true);}
        });
        addAction(controls,restore);body.addView(horizontal(controls));
        search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){render.run();}public void afterTextChanged(android.text.Editable e){}});
        filter.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> v,View x,int i,long id){render.run();}public void onNothingSelected(AdapterView<?> v){}});
        list.setOnItemClickListener((v,row,i,id)->{
            if(i<0||i>=visible.size())return;DownloadRow selected=visible.get(i);
            List<String> options=new ArrayList<>();List<Runnable> actions=new ArrayList<>();
            options.add("Status und Wartegrund");actions.add(()->{
                new AlertDialog.Builder(this).setTitle(selected.title)
                    .setMessage(selected.detail(this)+"\n\n"+(selected.complete()?"Die Datei ist vollständig verfügbar.":selected.sourceReady()&&selected.job!=null?"Der Android-Download ist fertig; die Übergabe an den Zielordner wird getrennt verwaltet.":DownloadStatusPolicy.explanation(selected.status,selected.reason)))
                    .setPositiveButton("Schließen",(d,w)->reload.run()).setNeutralButton("Android-Downloads",(d,w)->openAndroidDownloads()).show();
            });
            boolean apk=DownloadOpenPolicy.isApk(selected.title,selected.mime);
            if(selected.complete()||(!apk&&selected.sourceReady())){
                options.add(apk?"APK installieren":selected.complete()?"Datei öffnen":"Zwischendatei öffnen");actions.add(()->openDownload(selected.id));
            }
            if(selected.job!=null&&selected.job.state==DownloadDestinations.ERROR&&selected.sourceReady()){
                options.add("Übergabe erneut versuchen");actions.add(()->{
                    DownloadDestinations.Folder original=new DownloadDestinations.Folder(selected.job.tree,selected.job.label);
                    DownloadDestinations.Folder target=destinations.usable(original)?original:destinations.current();
                    if(!target.custom()||!destinations.usable(target)){toast("Bitte zuerst einen gültigen Zielordner wählen.");return;}
                    new AlertDialog.Builder(this).setTitle("Erneut übertragen?").setMessage("Ziel: "+target.label+"\nVorhandene Dateien werden nicht überschrieben; die Zwischendatei bleibt bei Fehlern erhalten.").setNegativeButton("Abbrechen",null).setPositiveButton("Übertragen",(d,i2)->{
                        if(destinations.retry(selected.id,target)){startDownloadPoll();reload.run();}else toast("Übergabe konnte nicht neu vorgemerkt werden.");
                    }).show();
                });
            }
            if(DownloadStatusPolicy.active(selected.status)){
                options.add("Status jetzt aktualisieren");actions.add(reload);
                options.add("Android-Downloads öffnen");actions.add(this::openAndroidDownloads);
            }
            // Never make the only action for a paused transfer 'remove'; avoid losing track
            // of a still-active system download. Completed and terminal failed entries can be hidden.
            if(!DownloadStatusPolicy.active(selected.status)){
                options.add("Nur aus Liste entfernen");actions.add(()->new AlertDialog.Builder(this).setTitle("Listeneintrag entfernen?").setMessage("Die Datei bleibt erhalten. Ein eventuell noch laufender Download und seine Zielordner-Übergabe werden nicht abgebrochen.").setNegativeButton("Abbrechen",null).setPositiveButton("Entfernen",(d,w)->{
                    destinations.forgetFromList(selected.id);reload.run();
                }).show());
            }
            new AlertDialog.Builder(this).setTitle(selected.title).setItems(options.toArray(new String[0]),(d,j)->actions.get(j).run()).show();
        });
        downloadDialog=dialog;downloadDialogTick=tick;
        dialog.setOnDismissListener(d->{
            downloadUiHandler.removeCallbacks(tick);
            if(downloadDialog==dialog){downloadDialog=null;downloadDialogTick=null;}
        });
        dialog.show();startDownloadPoll();tick.run();
    }
    private void openDownload(long id){
        if(!DownloadIndex.read(downloadIds()).contains(id))return;
        try{
            DownloadRow row=null;for(DownloadRow candidate:queryDownloads())if(candidate.id==id){row=candidate;break;}
            if(row==null||(!row.complete()&&!row.sourceReady())){toast("Datei noch nicht verfügbar.");return;}
            boolean apk=DownloadOpenPolicy.isApk(row.title,row.mime);
            if(apk&&!row.complete()){toast("Bitte auf die vollständige Dateiübertragung warten.");return;}
            DownloadManager dm=(DownloadManager)getSystemService(DOWNLOAD_SERVICE);
            DownloadDestinations.Job job=row.job;
            Uri uri=job!=null&&job.state==DownloadDestinations.DONE?Uri.parse(job.document):dm.getUriForDownloadedFile(id);
            if(uri==null||!"content".equals(uri.getScheme())){toast("Datei nicht verfügbar.");return;}
            String mime=apk?DownloadOpenPolicy.APK_MIME:row.mime==null?"application/octet-stream":row.mime;
            if(apk){
                if(!getPackageManager().canRequestPackageInstalls()){
                    new AlertDialog.Builder(this).setTitle("APK installieren")
                        .setMessage("Android erlaubt Rocky noch nicht, App-Installationen anzufragen. Nur APKs aus vertrauenswürdigen Quellen installieren. Du kannst Rocky in den Systemeinstellungen ausdrücklich freigeben. Danach bitte die APK erneut antippen; es wird nichts automatisch installiert.")
                        .setNegativeButton("Abbrechen",null).setPositiveButton("Android-Einstellungen",(d,w)->{
                            try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));}
                            catch(Exception e){toast("Einstellung nicht verfügbar. Bitte APK im Dateimanager öffnen.");}
                        }).show();
                    return;
                }
                // The user explicitly tapped "APK installieren"; Android handles app choice and installation confirmation.
                launchDownloadedFile(uri,mime,true);
            }else launchDownloadedFile(uri,mime,false);
        }catch(Exception e){toast("Datei konnte nicht geöffnet werden.");}
    }
    private void launchDownloadedFile(Uri uri,String mime,boolean apk){
        try{
            Intent view=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            view.setClipData(ClipData.newRawUri("Download",uri));
            // Do not force a chooser: Android may offer and remember the user\u2019s preferred handler.
            startActivity(view);
        }catch(Exception e){toast(apk?"Paketinstaller nicht verfügbar. Bitte APK im Dateimanager öffnen.":"Datei konnte nicht geöffnet werden.");}
    }
    private void confirmDownload(String url,String disposition,String mime,long size){
        if(BrowserPolicy.webUri(url)==null){toast("Dieser Downloadtyp wird noch nicht unterstützt.");return;}
        String guessed=URLUtil.guessFileName(url,disposition,mime);
        DownloadDestinations.Folder folder=destinations.current();
        if(folder.custom()&&(!destinations.usable(folder)||!destinations.canQueue())){toast("Zielordner nicht verfügbar oder zu viele offene Übergaben. Bitte Einstellung prüfen.");return;}
        String originalName=BrowserPolicy.safeFilename(guessed);
        String detail=BrowserPolicy.isHttp(url)?"\nHTTP ist unverschlüsselt.":"";
        new AlertDialog.Builder(this).setTitle("Datei herunterladen?").setMessage(originalName+"\n"+url+detail+(size>=0?"\n"+size+" Bytes":"")+"\nZielordner: "+folder.label+(folder.custom()?" (Übergabe bei geöffnetem Browser)":"")+"\nKeine WebView-Login-Cookies werden weitergegeben.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Download",(d,w)->{
                try{
                    String name=destinations.availableName(folder,originalName);
                    DownloadManager.Request req=new DownloadManager.Request(Uri.parse(url)).setTitle(name).setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    if(mime!=null&&!mime.isEmpty())req.setMimeType(mime);
                    if(folder.custom()){
                        if(!destinations.usable(folder)||!destinations.canQueue()){toast("Zielordner nicht mehr verfügbar.");return;}
                        destinations.stage(req,name);
                    }else if(Build.VERSION.SDK_INT>=29)req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,name);else req.setDestinationInExternalFilesDir(this,Environment.DIRECTORY_DOWNLOADS,name);
                    long id=((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(req);
                    if(!destinations.remember(id,folder,name,mime)){
                        toast("Download gestartet, aber Zielregistrierung fehlgeschlagen. Datei bleibt im ursprünglichen Downloadordner.");return;
                    }
                    if(folder.custom()){startDownloadPoll();toast("Download gestartet. Zielordner-Übergabe folgt.");}
                    else toast(Build.VERSION.SDK_INT>=29?"Download gestartet.":"Download im App-Dateiordner gestartet.");
                }catch(Exception e){toast("Download konnte nicht gestartet werden.");}
            }).show();
    }
    private void copy(String text){((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Rocky Speed Browser",text));toast("Kopiert.");}
    private void toast(String text){if(!destroyed)Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
    @Override public void onBackPressed(){
        if(addressSuggestions!=null&&addressSuggestions.getVisibility()==View.VISIBLE){dismissAddressSuggestions();return;}
        if(customView!=null){hideCustom();return;}if(compactRow.getVisibility()!=View.VISIBLE){showToolbar();return;}if(findBar.getVisibility()==View.VISIBLE){closeFind();return;}Tab t=active();if(t!=null&&t.web!=null&&t.web.canGoBack()){historyPage(false);return;}
        saveSession();super.onBackPressed();
    }
    @Override protected void onPause(){dismissExternalWeb();++webContextGeneration;dismissAddressSuggestions();saveSession();foreground=false;if(downloadDialogTick!=null)downloadUiHandler.removeCallbacks(downloadDialogTick);if(pullHost!=null)pullHost.cancelGesture();if(root!=null)root.removeCallbacks(downloadPoll);cancelSource();Tab t=active();cancelReconnect(t);if(t!=null&&t.web!=null&&!PictureInPicturePolicy.keepPlayingOnPause(pipRequested,isInPictureInPictureMode(),customView!=null))t.web.onPause();persistNormalCookies();super.onPause();}
    @Override protected void onStop(){persistNormalCookies();super.onStop();if(pipSession){pipSession=false;pipRequested=false;Tab t=active();if(t!=null&&t.web!=null)t.web.onPause();hideCustom();}}
    @Override protected void onResume(){super.onResume();foreground=true;startDownloadPoll();if(downloadDialogTick!=null){downloadUiHandler.removeCallbacks(downloadDialogTick);downloadUiHandler.post(downloadDialogTick);}if(!isInPictureInPictureMode()){pipSession=false;pipRequested=false;}Tab t=active();if(t!=null&&t.web!=null)t.web.onResume();syncAutofill();}
    @Override public void onConfigurationChanged(Configuration c){dismissAddressSuggestions();super.onConfigurationChanged(c);if(pullHost!=null)pullHost.cancelGesture();root.requestApplyInsets();}
    @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(!focused)dismissAddressSuggestions();}
    @Override protected void onDestroy(){
        dismissExternalWeb();dismissAddressSuggestions();
        saveSession();persistNormalCookies();destroyed=true;downloadUiHandler.removeCallbacksAndMessages(null);if(downloadDialog!=null){downloadDialog.dismiss();downloadDialog=null;}downloadUiWorker.shutdownNow();dataGeneration++;if(dataDialog!=null){dataDialog.dismiss();dataDialog=null;}cancelSource();sourceExecutor.shutdownNow();bookmarkImportWorker.shutdownNow();cancelFile();hideCustom();
        for(Tab t:new ArrayList<>(tabs))dispose(t);tabs.clear();super.onDestroy();
    }
}
