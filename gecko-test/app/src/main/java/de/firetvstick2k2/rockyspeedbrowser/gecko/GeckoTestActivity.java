package de.firetvstick2k2.rockyspeedbrowser.gecko;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.mozilla.geckoview.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Independent general-purpose HTTPS browser test, not an embedded third-party
 * OAuth client. The genuine Gecko engine handles all site navigation and login.
 * No custom UA, JS injection, credential storage, cookie transfer or auth replay.
 */
public final class GeckoTestActivity extends Activity {
    private static final int BG=0xff020817, PANEL=0xff071a31, BLUE=0xff20bfff,
            FG=0xffeef6ff, MUTED=0xffa4bad0, WARN=0xffffc45d, PRIVATE=0xffd0a6ff;
    private static final int MAX_TABS=GeckoTabState.MAX_TABS;
    private static final String SETTINGS="gecko-browser-settings", TAB_STATE="tab-state-v1", RESTORE_TABS="restore-tabs", DESKTOP_DEFAULT="desktop-default";
    private static GeckoRuntime runtime;
    // One runtime-wide cache operation at a time; owned by the UI looper.
    private static boolean cacheClearing;
    private static long cacheClearEpoch;
    private static boolean siteDataClearing;
    private static long siteDataEpoch;
    private static String siteDataOutcome;
    private boolean waitingForSiteData;
    private final android.os.Handler siteDataUi=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable siteDataTick=this::refreshSiteDataWait;
    private final List<Tab> tabs=new ArrayList<>();
    private Tab active,lastNormal;
    private GeckoPullRefreshView web;
    private TextView pullHint;
    private boolean pullRefreshEnabled=true;
    private LinearLayout root,chrome,compactRow;
    private ScrollView home;
    private EditText address;
    private SearchEngine searchEngine=SearchEngine.GOOGLE;
    private android.content.SharedPreferences browserSettings;
    private boolean restoreTabsEnabled=true,desktopDefault;
    private String homepage=GeckoTabState.BLANK;
    private String lastTabState;
    private GeckoLists lists;
    private GeckoDownloads downloads;
    private AlertDialog downloadPrompt,downloadListDialog,bookmarkImportDialog,contextDialog,dataDialog,httpsUpgradeDialog;
    private Tab httpsUpgradeOwner;
    private AlertDialog connectionInfoDialog,localSearchDialog;
    private Tab connectionInfoOwner;
    private String connectionInfoText="";
    private boolean websiteWarningIcon;
    private AlertDialog tabOverviewDialog,parkDialog;
    private LinearLayout tabOverviewRows;
    private List<Tab> tabOverviewTabs=new ArrayList<>();
    private List<String> tabOverviewLabels=new ArrayList<>();
    private Tab contextOwner,imageOwner;
    private long imageEpoch;
    private boolean imageFetchBusy,imageDownloadPrompt;
    private GeckoResult<WebResponse> imageFetchResult;
    private java.io.InputStream imageProbeInput;
    private static final int SOURCE_EXPORT_REQUEST=734;
    private SourceView sourceView;
    private final java.util.concurrent.ExecutorService sourceWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
    private final android.os.Handler sourceUi=new android.os.Handler(android.os.Looper.getMainLooper());
    private static final class SourceView {
        final Tab owner;final String page;
        GeckoResult<WebResponse> pending;java.io.InputStream input;AlertDialog dialog;
        volatile boolean cancelled;boolean exportPicking,exportWriting;
        byte[] exportBytes;android.net.Uri exportUri;
        SourceView(Tab t){owner=t;page=t.uri;}
    }
    private final java.util.concurrent.ExecutorService imageProbeWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
    private static final int BOOKMARK_IMPORT_REQUEST=731,BOOKMARK_EXPORT_REQUEST=732;
    private Tab bookmarkExportOwner;
    private byte[] bookmarkExportBytes;
    private android.net.Uri bookmarkExportUri;
    private boolean bookmarkExportWriting;
    private static final int WEBSITE_FILE_REQUEST=733;
    private static boolean uploadCachePrepared;
    private final java.util.concurrent.ExecutorService uploadWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
    private FileUpload uploadRequest;
    private AlertDialog uploadDialog;
    private boolean uploadWorkerBusy;
    private static final class FileUpload {
        final Tab owner;final String page;final GeckoSession.PromptDelegate.FilePrompt prompt;
        final GeckoResult<GeckoSession.PromptDelegate.PromptResponse> result=new GeckoResult<>();
        volatile boolean cancelled;boolean picking,reviewing,copying;android.net.Uri selected;
        FileUpload(Tab owner,GeckoSession.PromptDelegate.FilePrompt prompt){this.owner=owner;this.page=owner.uri;this.prompt=prompt;}
    }
    private final java.util.concurrent.ExecutorService bookmarkImportWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
    private boolean bookmarkImportBusy;
    private Tab bookmarkImportOwner;
    private Tab downloadPromptOwner;
    private ListView downloadListView;
    private EditText downloadSearch;
    private Spinner downloadFilter;
    private ArrayAdapter<String> downloadAdapter;
    private List<GeckoDownloads.Job> displayedDownloads=new ArrayList<>();
    private List<String> displayedDownloadLabels=new ArrayList<>();
    // UI-only sampling; no download state, streams or persistence are changed.
    private final java.util.IdentityHashMap<GeckoDownloads.Job,GeckoDownloadRate> downloadRates=new java.util.IdentityHashMap<>();
    private final android.os.Handler downloadUi=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable downloadTick=this::refreshDownloads;
    private ScrollView suggestions;
    private LinearLayout suggestionRows;
    private boolean changingAddress;
    private TextView status,findCount,privateHomeNote;
    private LinearLayout findBar;
    private EditText findText;
    private Tab findOwner;
    private long findEpoch;
    private String lastFindQuery="";
    private boolean findBusy;
    private Button count,homeButton,newButton,menuButton,restoreToolbar;
    private boolean narrowToolbar,toolbarHidden;
    private final GeckoFullscreenState<Tab> fullscreen=new GeckoFullscreenState<>();
    private LinearLayout fullscreenControls;
    private TextView fullscreenOrigin,fullscreenPrivacy;
    private final Runnable hideFullscreenOrigin=()->{
        if(fullscreen.owner()!=null&&fullscreenOrigin!=null)fullscreenOrigin.setVisibility(View.INVISIBLE);
    };
    private int previousSystemUi,previousBarsBehavior;
    private boolean changedBarsBehavior;
    private ProgressBar progress;
    private boolean destroyed,foreground;
    private AlertDialog popupDialog;
    private Tab popupOwner;
    private static final class Tab {
        final GeckoSession session;
        final List<GeckoUploadFiles.Staged> stagedUploads=new ArrayList<>();
        final Tab opener;
        final boolean privateMode;
        String uri="about:blank", title="Neuer Tab", securityOrigin="", error="";
        String rememberedUri=GeckoTabState.BLANK, pendingRestore;
        String attemptedHttpsUpgrade;
        boolean back,forward,loading,secure;
        GeckoConnectionStatus connectionStatus=GeckoConnectionStatus.NOT_REPORTED;
        void clearConnection(){secure=false;securityOrigin="";connectionStatus=GeckoConnectionStatus.NOT_REPORTED;}
        int progress,scrollY;
        Tab(Tab parent,boolean desktop){this(parent,desktop,parent!=null&&parent.privateMode);}
        Tab(Tab parent,boolean desktop,boolean privateMode) {
            opener=parent;
            // Opener children always inherit their parent's privacy context.
            this.privateMode=parent!=null?parent.privateMode:privateMode;
            session=new GeckoSession(new GeckoSessionSettings.Builder()
                    .usePrivateMode(this.privateMode)
                    .suspendMediaWhenInactive(true)
                    .userAgentMode(desktop?GeckoSessionSettings.USER_AGENT_MODE_DESKTOP:GeckoSessionSettings.USER_AGENT_MODE_MOBILE)
                    .viewportMode(desktop?GeckoSessionSettings.VIEWPORT_MODE_DESKTOP:GeckoSessionSettings.VIEWPORT_MODE_MOBILE).build());
        }
    }

    @Override public void onCreate(Bundle ignored) {
        super.onCreate(ignored);
        Intent incoming=getIntent();
        String external=externalLink(incoming);
        // Never retain an incoming URL or replay its extras on activity recreation.
        clearIncomingIntent();
        lists=new GeckoLists(this);downloads=GeckoDownloads.get(this);
        if(!uploadCachePrepared){uploadCachePrepared=true;uploadWorker.execute(()->GeckoUploadFiles.eraseAbandoned(uploadCache()));}
        browserSettings=getSharedPreferences(SETTINGS,MODE_PRIVATE);
        searchEngine=SearchEngine.fromId(readString("search-engine","GOOGLE"));
        restoreTabsEnabled=readBoolean(RESTORE_TABS,true);
        pullRefreshEnabled=readBoolean("pull-refresh",true);
        desktopDefault=readBoolean(DESKTOP_DEFAULT,false);
        homepage=GeckoHomePolicy.forTab(readString("homepage",""),false);
        lastTabState=readString(TAB_STATE,null);
        if(!restoreTabsEnabled){
            browserSettings.edit().remove(TAB_STATE).apply();lastTabState=null;
        }
        buildUi();
        try {
            if(runtime==null) {
                GeckoRuntimeSettings settings=new GeckoRuntimeSettings.Builder()
                        .configFilePath(writeMediaProfile())
                        .javaScriptEnabled(true)
                        .remoteDebuggingEnabled(false)
                        .debugLogging(false).consoleOutput(false)
                        .aboutConfigEnabled(false)
                        .loginAutofillEnabled(false).creditCardSecurityCodeEnabled(false)
                        .crashPullNeverShowAgain(true)
                        .allowInsecureConnections(GeckoRuntimeSettings.HTTPS_ONLY)
                        .fissionEnabled(true).isolatedProcessEnabled(true)
                        .contentBlocking(new ContentBlocking.Settings.Builder()
                                .safeBrowsing(ContentBlocking.SafeBrowsing.DEFAULT).build())
                        .build();
                runtime=GeckoRuntime.create(getApplicationContext(),settings);
                runtime.notifyTelemetryPrefChanged(false);
            }
            if(siteDataClearing||siteDataOutcome!=null){
                // A rotation/new activity must not reopen an old website during or just after purge.
                beginSiteDataWait();return;
            }
            boolean restored=restoreSavedTabs(external==null);
            if(external!=null)openExternal(incoming,external);
            else if(!restored)newTab();
            if(external==null&&isWebIntent(incoming))toast("Nur gültige HTTPS-Weblinks werden geöffnet.");
        } catch (java.io.IOException | RuntimeException | LinkageError e) {
            status.setTextColor(WARN);
            status.setText("Gecko konnte nicht gestartet werden. Test-App schließen.");
        }
    }
    // Immutable, app-private startup preferences; never read user/site supplied config.
    // AtomicFile keeps an interrupted write from leaving a partial configuration.
    private String writeMediaProfile() throws java.io.IOException {
        java.io.File file=new java.io.File(getNoBackupFilesDir(),"gecko-media-profile.yaml");
        android.util.AtomicFile atomic=new android.util.AtomicFile(file);
        byte[] expected=GeckoMediaProfile.startupYaml().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        java.io.FileOutputStream out=atomic.startWrite();
        try{out.write(expected);atomic.finishWrite(out);}
        catch(java.io.IOException|RuntimeException e){atomic.failWrite(out);throw e;}
        if(!java.util.Arrays.equals(expected,atomic.readFully()))throw new java.io.IOException("Media profile write failed");
        return file.getAbsolutePath();
    }
    private String readString(String key,String fallback){
        try{return browserSettings.getString(key,fallback);}catch(ClassCastException e){return fallback;}
    }
    private boolean readBoolean(String key,boolean fallback){
        try{return browserSettings.getBoolean(key,fallback);}catch(ClassCastException e){return fallback;}
    }
    private boolean restoreSavedTabs(boolean activateSaved){
        if(!restoreTabsEnabled)return false;
        GeckoTabState.Snapshot state=GeckoTabState.decode(lastTabState);
        if(state.pages.isEmpty())return false;
        for(GeckoTabState.Page page:state.pages){
            Tab t=new Tab(null,page.desktop);t.uri=page.uri;t.rememberedUri=page.uri;
            t.pendingRestore=page.uri;configure(t);tabs.add(t);
        }
        // Only the selected tab is opened and loaded; the others have no active
        // engine session until the user actually selects them.
        if(!activateSaved&&tabs.size()<MAX_TABS)return true;
        select(tabs.get(state.selected));
        return active!=null;
    }
    private void saveTabs(){
        if(destroyed||browserSettings==null||!restoreTabsEnabled)return;
        List<GeckoTabState.LivePage> pages=new ArrayList<>();
        for(Tab t:tabs){
            // Private URIs are never copied to remembered metadata, and the
            // capture filter independently excludes private and popup tabs.
            pages.add(new GeckoTabState.LivePage(t.privateMode?GeckoTabState.BLANK:t.rememberedUri,
                    desktop(t),t.privateMode,t.opener!=null));
        }
        GeckoTabState.Snapshot captured=GeckoTabState.capture(pages,tabs.indexOf(lastNormal));
        String encoded=GeckoTabState.encode(captured.pages,captured.selected);
        if(!java.util.Objects.equals(lastTabState,encoded)){
            lastTabState=encoded;browserSettings.edit().putString(TAB_STATE,encoded).apply();
        }
    }
    private void setRemembered(Tab t,String uri){
        if(t.privateMode||t.opener!=null)return;
        String next=GeckoTabState.safeUri(uri);
        if(!next.equals(t.rememberedUri)){t.rememberedUri=next;saveTabs();}
    }
    private void clearRememberedForChange(Tab t,String next){
        if(!java.util.Objects.equals(t.rememberedUri,next))setRemembered(t,GeckoTabState.BLANK);
    }
    private void rememberConfirmed(Tab t){
        if(!live(t)||t.privateMode||t.opener!=null||t.pendingRestore!=null)return;
        boolean trusted=t.secure&&!t.loading&&t.error.isEmpty()
                &&NavigationPolicy.origin(t.uri).equals(t.securityOrigin);
        setRemembered(t,trusted?t.uri:GeckoTabState.BLANK);
    }
    private void restoreTabsSettings(){
        boolean on=restoreTabsEnabled;
        new AlertDialog.Builder(this).setTitle("Letzte Tabs merken")
            .setMessage(on?"Beim Ausschalten wird die gespeicherte Tab-Liste gelöscht. Aktuelle Tabs, Lesezeichen und Website-Daten bleiben geöffnet bzw. erhalten.":"Beim nächsten Start wird nur der zuletzt aktive normale Tab geladen. Andere Tabs erst bei Auswahl. Bestätigte, gefilterte HTTPS-Adressen werden lokal gespeichert; Anmeldefenster, Query/Fragment, Formulardaten und Gecko-Sitzungsdaten werden nicht wiederhergestellt.")
            .setNegativeButton("Abbrechen",null).setPositiveButton(on?"Ausschalten":"Einschalten",(d,i)->{
                restoreTabsEnabled=!on;
                android.content.SharedPreferences.Editor edit=browserSettings.edit().putBoolean(RESTORE_TABS,restoreTabsEnabled);
                if(!restoreTabsEnabled){edit.remove(TAB_STATE);lastTabState=null;}
                edit.apply();
                if(restoreTabsEnabled)saveTabs();
                toast(restoreTabsEnabled?"Letzte Tabs merken: EIN":"Letzte Tabs merken: AUS");
            }).show();
    }
    private int dp(int px){return Math.round(px*getResources().getDisplayMetrics().density);}
    private GradientDrawable buttonBg(){
        GradientDrawable d=new GradientDrawable();d.setColor(PANEL);d.setCornerRadius(dp(8));d.setStroke(dp(1),BLUE);return d;
    }
    private Button button(String text,String description,Runnable run){
        Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(15);
        b.setMinHeight(dp(48));b.setMinimumWidth(dp(46));b.setPadding(dp(6),0,dp(6),0);
        b.setTextColor(FG);b.setBackground(buttonBg());b.setContentDescription(description);
        b.setOnClickListener(v->run.run());return b;
    }
    private void addButton(LinearLayout row,Button b){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(48));lp.setMargins(0,0,dp(4),0);row.addView(b,lp);
    }
    private Button compactButton(String glyph,String description,Runnable run){
        Button b=button(glyph,description,run);b.setTextSize(21);b.setTextColor(BLUE);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);
        b.setPadding(0,0,0,0);b.setGravity(Gravity.CENTER);b.setSingleLine(true);b.setIncludeFontPadding(false);
        b.setAutoSizeTextTypeUniformWithConfiguration(14,21,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        b.setTooltipText(description);return b;
    }
    private void addCompact(Button b,boolean last){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(48),dp(48));if(!last)lp.rightMargin=dp(3);compactRow.addView(b,lp);
    }
    private void reflowToolbar(int width){
        if(width<=0||address==null||compactRow==null)return;
        boolean narrow=width-chrome.getPaddingLeft()-chrome.getPaddingRight()<dp(290);
        if(narrow==narrowToolbar)return;
        boolean focused=address.hasFocus();String draft=focused?address.getText().toString():null;
        ((android.view.ViewGroup)address.getParent()).removeView(address);narrowToolbar=narrow;
        for(Button button:new Button[]{homeButton,newButton,count,menuButton}){
            LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)button.getLayoutParams();
            lp.width=narrow?0:dp(48);lp.weight=narrow?1:0;button.setLayoutParams(lp);
        }
        if(narrow){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.bottomMargin=dp(3);chrome.addView(address,0,lp);
        }else{
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1);lp.rightMargin=dp(3);compactRow.addView(address,1,lp);
        }
        address.setVisibility(toolbarHidden&&narrow?View.GONE:View.VISIBLE);
        if(focused&&!toolbarHidden){address.requestFocus();setAddressText(draft);address.setSelection(address.length());}
    }
    private LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);r.setGravity(Gravity.CENTER_VERTICAL);return r;}
    private void buildUi(){
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(BG);
        root.setSaveFromParentEnabled(false);root.setFocusableInTouchMode(true);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            if(android.os.Build.VERSION.SDK_INT>=30){
                android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                v.setPadding(bars.left,bars.top,bars.right,bars.bottom);
            } else v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        chrome=new LinearLayout(this);chrome.setOrientation(LinearLayout.VERTICAL);chrome.setPadding(dp(8),dp(5),dp(8),dp(4));
        // Same order as the established Rocky Speed Browser; reflow on extra-narrow screens.
        compactRow=row();homeButton=compactButton("⌂","Startseite",()->navigate(GeckoHomePolicy.forTab(homepage,isPrivateActive())));addCompact(homeButton,false);
        address=new EditText(this);address.setSingleLine(true);address.setSaveEnabled(false);
        address.setSelectAllOnFocus(true);address.setContentDescription("Adresse oder Suche");
        address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        address.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        address.setTextColor(FG);address.setHintTextColor(MUTED);address.setHint("Adresse oder Suche");
        address.setTextSize(16);address.setPadding(dp(8),0,dp(8),0);address.setBackground(buttonBg());
        address.setCompoundDrawablePadding(dp(4));
        address.setOnFocusChangeListener((v,focused)->{
            if(active==null)return;
            if(focused){setAddressText("about:blank".equals(active.uri)?"":active.uri);address.selectAll();}
            else {dismissSuggestions();setAddressText(NavigationPolicy.visibleAddress(active.uri));}
        });
        address.setOnEditorActionListener((v,action,event)->{
            if(action==EditorInfo.IME_ACTION_GO||(event!=null&&event.getKeyCode()==android.view.KeyEvent.KEYCODE_ENTER&&event.getAction()==android.view.KeyEvent.ACTION_DOWN)){submit();return true;}return false;
        });
        LinearLayout.LayoutParams addressParams=new LinearLayout.LayoutParams(0,dp(48),1);addressParams.rightMargin=dp(3);
        compactRow.addView(address,addressParams);
        newButton=compactButton("+","Neuer Tab",this::newTab);addCompact(newButton,false);
        count=compactButton("0","Tabs",this::showTabs);addCompact(count,false);
        menuButton=compactButton("☰","Browser-Menü",()->{});menuButton.setOnClickListener(v->showMenu(menuButton));
        menuButton.setOnLongClickListener(v->{if(active==null||NavigationPolicy.https(active.uri)==null&&active.error.isEmpty())return false;showConnectionInfo();return true;});addCompact(menuButton,true);
        chrome.addView(compactRow,new LinearLayout.LayoutParams(-1,dp(48)));
        suggestions=new ScrollView(this);suggestions.setBackground(buttonBg());suggestionRows=new LinearLayout(this);suggestionRows.setOrientation(LinearLayout.VERTICAL);
        suggestions.addView(suggestionRows,new ScrollView.LayoutParams(-1,-2));chrome.addView(suggestions,new LinearLayout.LayoutParams(-1,0));suggestions.setVisibility(View.GONE);
        address.addTextChangedListener(new android.text.TextWatcher(){
            @Override public void beforeTextChanged(CharSequence value,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence value,int start,int before,int count){}
            @Override public void afterTextChanged(android.text.Editable value){if(!changingAddress)renderSuggestions(value.toString());}
        });
        chrome.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol)chrome.post(()->reflowToolbar(chrome.getWidth()));});
        buildFindBar();
        status=new TextView(this);status.setTextSize(12);status.setTextColor(MUTED);status.setPadding(dp(4),dp(2),dp(4),dp(2));
        status.setOnClickListener(v->showConnectionInfo());
        status.setMaxLines(3);chrome.addView(status);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);
        chrome.addView(progress,new LinearLayout.LayoutParams(-1,dp(4)));root.addView(chrome);
        web=new GeckoPullRefreshView(this,this::canPullRefresh,this::showPullHint,this::reloadFromPull);web.setAutofillEnabled(false);
        web.setSaveEnabled(false);web.setSaveFromParentEnabled(false);
        FrameLayout content=new FrameLayout(this);
        content.addView(web,new FrameLayout.LayoutParams(-1,-1));
        pullHint=homeText("↻  Loslassen zum Aktualisieren",14,FG,true);pullHint.setPadding(dp(12),dp(8),dp(12),dp(8));
        pullHint.setBackgroundColor(PANEL);pullHint.setVisibility(View.GONE);
        FrameLayout.LayoutParams pullParams=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);pullParams.topMargin=dp(8);
        content.addView(pullHint,pullParams);
        home=buildHome();home.setVisibility(View.GONE);content.addView(home,new FrameLayout.LayoutParams(-1,-1));
        restoreToolbar=compactButton("⌃","Browserleiste einblenden",this::showToolbar);
        FrameLayout.LayoutParams restoreParams=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.BOTTOM|Gravity.END);
        restoreParams.setMargins(dp(6),dp(6),dp(8),dp(8));content.addView(restoreToolbar,restoreParams);restoreToolbar.setVisibility(View.GONE);
        // Native controls stay above the website in fullscreen.
        fullscreenControls=row();fullscreenControls.setPadding(dp(6),dp(4),dp(6),0);
        fullscreenOrigin=new TextView(this);fullscreenOrigin.setTextSize(13);fullscreenOrigin.setTextColor(FG);
        fullscreenOrigin.setSingleLine(true);fullscreenOrigin.setEllipsize(TextUtils.TruncateAt.END);
        fullscreenOrigin.setPadding(dp(8),dp(5),dp(8),dp(5));fullscreenOrigin.setBackgroundColor(PANEL);
        fullscreenControls.addView(fullscreenOrigin,new LinearLayout.LayoutParams(0,-2,1));
        fullscreenPrivacy=new TextView(this);fullscreenPrivacy.setText("PRIVAT");fullscreenPrivacy.setTextColor(PRIVATE);
        fullscreenPrivacy.setTextSize(12);fullscreenPrivacy.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        fullscreenPrivacy.setPadding(dp(6),dp(4),dp(6),dp(4));fullscreenPrivacy.setBackgroundColor(PANEL);
        fullscreenControls.addView(fullscreenPrivacy,new LinearLayout.LayoutParams(-2,-2));
        fullscreenPrivacy.setVisibility(View.GONE);
        Button leave=compactButton("×","Vollbild beenden",()->exitFullscreen(fullscreen.owner(),true));
        // Borderless trusted exit, still a full 48dp touch target.
        leave.setBackgroundColor(Color.TRANSPARENT);leave.setTextColor(Color.WHITE);
        leave.setShadowLayer(dp(3),0,dp(1),Color.BLACK);
        LinearLayout.LayoutParams leaveParams=new LinearLayout.LayoutParams(dp(48),dp(48));leaveParams.leftMargin=dp(8);
        fullscreenControls.addView(leave,leaveParams);
        content.addView(fullscreenControls,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));fullscreenControls.setVisibility(View.GONE);
        root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);root.requestFocus();root.requestApplyInsets();
    }
    private TextView homeText(String label,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(label);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    private void addHomeControl(LinearLayout page,View v,int height){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,height);lp.topMargin=dp(8);page.addView(v,lp);
    }
    private ScrollView buildHome(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        scroll.setSaveEnabled(false);scroll.setSaveFromParentEnabled(false);
        LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);page.setPadding(dp(20),dp(12),dp(20),dp(20));scroll.addView(page,new ScrollView.LayoutParams(-1,-2));
        ImageView mascot=new ImageView(this);mascot.setImageResource(R.drawable.gecko_mascot);
        mascot.setScaleType(ImageView.ScaleType.FIT_CENTER);mascot.setContentDescription("Rocky Gecko – blaues Roboter-Maskottchen");
        page.addView(mascot,new LinearLayout.LayoutParams(dp(210),dp(210)));
        page.addView(homeText("ROCKY GECKO",26,BLUE,true));
        page.addView(homeText("Web · Streaming · Development",15,MUTED,false));
        page.addView(homeText("Unabhängige Gecko-Engine · TEST",13,WARN,false));
        privateHomeNote=homeText("PRIVATER TAB\nKein Rocky-Verlauf, keine Tab-Speicherung.\nPrivate Tabs vollständig schließen, um die Sitzung zu beenden.\nNicht anonym im Internet.",14,PRIVATE,true);
        privateHomeNote.setPadding(0,dp(16),0,0);privateHomeNote.setVisibility(View.GONE);
        page.addView(privateHomeNote);
        return scroll;
    }
    private void showSearchProviders(){
        SearchEngine[] engines=SearchEngine.values();
        String[] labels=new String[engines.length];for(int i=0;i<engines.length;i++)labels[i]=engines[i].label;
        new AlertDialog.Builder(this).setTitle("Suchmaschine").setSingleChoiceItems(labels,searchEngine.ordinal(),(dialog,index)->{
            searchEngine=engines[index];
            getSharedPreferences("gecko-browser-settings",MODE_PRIVATE).edit().putString("search-engine",searchEngine.name()).apply();
            dialog.dismiss();
        }).setNegativeButton("Schließen",null).show();
    }
    private void setAddressText(String value){
        changingAddress=true;try{address.setText(value);}finally{changingAddress=false;}
    }
    private void dismissSuggestions(){
        if(suggestions!=null){suggestions.setVisibility(View.GONE);suggestionRows.removeAllViews();}
    }
    private void renderSuggestions(String value){
        dismissSuggestions();
        if(isPrivateActive()||lists==null||suggestions==null||!address.hasFocus()||toolbarHidden||!lists.historyEnabled())return;
        List<String> matches=lists.suggest(value);if(matches.isEmpty())return;
        for(String url:matches){
            Button b=button(GeckoListPolicy.hostLabel(url),"Webseite aus Verlauf öffnen",()->{
                dismissSuggestions();root.requestFocus();navigate(url);
                ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
            });
            b.setSingleLine(true);b.setEllipsize(TextUtils.TruncateAt.END);suggestionRows.addView(b,new LinearLayout.LayoutParams(-1,dp(48)));
        }
        int height=Math.max(dp(48),Math.min(dp(48*matches.size()),root.getHeight()/3));
        suggestions.getLayoutParams().height=height;suggestions.setVisibility(View.VISIBLE);suggestions.requestLayout();
    }
    private void focusAddress(){
        if(siteDataClearing||waitingForSiteData)return;
        showToolbar();address.requestFocus();
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(address,InputMethodManager.SHOW_IMPLICIT);
    }
    private void showToolbar(){
        toolbarHidden=false;compactRow.setVisibility(View.VISIBLE);address.setVisibility(View.VISIBLE);restoreToolbar.setVisibility(View.GONE);
        chrome.setPadding(dp(8),dp(5),dp(8),dp(4));
    }
    private void hideToolbar(){
        if(active==null||NavigationPolicy.https(active.uri)==null)return;
        closeFind();
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
        if(address.hasFocus())root.requestFocus();
        dismissSuggestions();toolbarHidden=true;compactRow.setVisibility(View.GONE);if(narrowToolbar)address.setVisibility(View.GONE);
        restoreToolbar.setVisibility(View.VISIBLE);
        chrome.setPadding(dp(8),0,dp(8),0);
        toast("Leiste über ⌃ oder Android-Zurück einblenden.");
    }
    private boolean fullscreenEligible(Tab t){
        return live(t)&&active==t&&foreground&&t.session.isOpen()
            &&web.getSession()==t.session&&t.secure&&t.error.isEmpty()
            &&NavigationPolicy.https(t.uri)!=null&&NavigationPolicy.origin(t.uri).equals(t.securityOrigin)
            &&popupDialog==null&&downloadPrompt==null&&downloadListDialog==null&&contextDialog==null&&!imageFetchBusy&&uploadRequest==null&&sourceView==null;
    }
    private void requestEngineExit(Tab t){
        if(t!=null&&t.session.isOpen())try{t.session.exitFullScreen();}catch(RuntimeException ignored){}
    }
    private void onEngineFullscreen(Tab t,boolean entered){
        if(!entered){exitFullscreen(t,false);return;}
        if(!fullscreenEligible(t)){exitFullscreen(t,true);return;}
        if(fullscreen.owner()==t)return;
        if(!fullscreen.begin(t,active,true)){requestEngineExit(t);return;}
        web.cancelPull();closeFind();dismissSuggestions();
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
        if(address.hasFocus())root.requestFocus();
        fullscreenOrigin.removeCallbacks(hideFullscreenOrigin);
        fullscreenOrigin.setText("Vollbild · "+NavigationPolicy.displayHost(t.uri));
        fullscreenOrigin.setVisibility(View.VISIBLE);
        fullscreenPrivacy.setVisibility(t.privateMode?View.VISIBLE:View.GONE);
        chrome.setVisibility(View.GONE);restoreToolbar.setVisibility(View.GONE);
        fullscreenControls.setVisibility(View.VISIBLE);
        applyFullscreenSystemBars(true);
        // Brief trusted origin, persistent privacy badge and exit affordance.
        fullscreenOrigin.postDelayed(hideFullscreenOrigin,3000);
    }
    private void exitFullscreen(Tab t,boolean tellEngine){
        if(t==null)return;
        if(fullscreen.end(t)){
            fullscreenOrigin.removeCallbacks(hideFullscreenOrigin);
            fullscreenControls.setVisibility(View.GONE);fullscreenOrigin.setText("");
            fullscreenPrivacy.setVisibility(View.GONE);
            chrome.setVisibility(View.VISIBLE);
            restoreToolbar.setVisibility(toolbarHidden?View.VISIBLE:View.GONE);
            applyFullscreenSystemBars(false);
        }
        if(tellEngine)requestEngineExit(t);
    }
    @SuppressWarnings("deprecation")
    private void applyFullscreenSystemBars(boolean enabled){
        View decor=getWindow().getDecorView();
        if(android.os.Build.VERSION.SDK_INT>=30){
            android.view.WindowInsetsController controller=getWindow().getInsetsController();
            if(controller!=null){
                int bars=WindowInsets.Type.statusBars()|WindowInsets.Type.navigationBars();
                if(enabled){
                    previousBarsBehavior=controller.getSystemBarsBehavior();changedBarsBehavior=true;
                    controller.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    controller.hide(bars);
                }else if(changedBarsBehavior){
                    controller.show(bars);controller.setSystemBarsBehavior(previousBarsBehavior);changedBarsBehavior=false;
                }
            }
        }else{
            if(enabled){
                previousSystemUi=decor.getSystemUiVisibility();
                decor.setSystemUiVisibility(previousSystemUi|View.SYSTEM_UI_FLAG_FULLSCREEN
                    |View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            }else decor.setSystemUiVisibility(previousSystemUi);
        }
        root.requestApplyInsets();
    }
    private boolean canPullRefresh(){
        Tab t=active;
        return pullRefreshEnabled&&foreground&&t!=null&&live(t)&&t.session.isOpen()
            &&web!=null&&web.getSession()==t.session&&fullscreen.owner()==null
            &&t.scrollY<=0&&!t.loading&&t.error.isEmpty()&&t.secure
            &&NavigationPolicy.https(t.uri)!=null&&NavigationPolicy.origin(t.uri).equals(t.securityOrigin)
            &&findOwner==null&&popupDialog==null&&downloadPrompt==null&&downloadListDialog==null
            &&!bookmarkImportBusy&&bookmarkImportDialog==null&&contextDialog==null&&dataDialog==null&&httpsUpgradeDialog==null&&!imageFetchBusy&&uploadRequest==null&&!address.hasFocus();
    }
    private void showPullHint(boolean visible){
        if(pullHint!=null)pullHint.setVisibility(visible?View.VISIBLE:View.GONE);
    }
    private void reloadFromPull(){
        if(!canPullRefresh())return;
        web.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
        reloadPage();
    }
    private void reloadPage(){
        Tab t=active;if(t==null||!t.session.isOpen())return;
        cancelSourceView();cancelWebsiteUpload();closeFind();
        if(t.loading){t.session.stop();t.loading=false;t.error="Angehalten";setRemembered(t,GeckoTabState.BLANK);refresh(false);}
        else {t.error="";t.clearConnection();t.session.reload();refresh(false);}
    }
    private void historyPage(boolean forward){
        Tab t=active;if(t==null||!t.session.isOpen())return;
        if(forward&&t.forward){closeFind();t.session.goForward();}else if(!forward&&t.back){closeFind();t.session.goBack();}
    }
    private boolean isHome(Tab t){return t!=null&&t.opener==null&&"about:blank".equals(t.uri)&&!t.loading&&t.error.isEmpty();}
    private void showContent(Tab t){
        boolean start=isHome(t);
        if(home!=null){if(start&&toolbarHidden)showToolbar();home.setVisibility(start?View.VISIBLE:View.GONE);web.setVisibility(start?View.INVISIBLE:View.VISIBLE);}
    }
    private boolean isPrivateActive(){return active!=null&&active.privateMode;}
    private boolean live(Tab t){return !destroyed&&tabs.contains(t);}
    private boolean hasPrivateTabs(){for(Tab t:tabs)if(t.privateMode)return true;return false;}
    private void protectPrivateScreens(){
        // Protect recent-task snapshots and screenshots while any private tab
        // remains, even if a normal tab is temporarily in front.
        int flag=android.view.WindowManager.LayoutParams.FLAG_SECURE;
        if(hasPrivateTabs())getWindow().addFlags(flag);else getWindow().clearFlags(flag);
    }
    private void toast(String msg){if(!destroyed)Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
    private void submit(){
        if(active==null)return;
        if(!address.hasFocus()){focusAddress();return;}
        String raw=address.getText().toString();
        String uri=NavigationPolicy.addressInput(raw,searchEngine);
        if(uri==null){toast("Gültige HTTPS-Adresse oder Suchbegriff eingeben.");return;}
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
        dismissSuggestions();root.requestFocus();active.attemptedHttpsUpgrade=null;
        if(NavigationPolicy.httpsAlternative(raw.trim())!=null)toast("HTTP-Adresse wird als HTTPS geöffnet.");
        navigate(uri);
    }
    private void navigate(String uri){
        Tab t=active;
        if(t==null||siteDataClearing||!t.session.isOpen()||!NavigationPolicy.allowed(uri))return;
        cancelSourceView();cancelWebsiteUpload();dismissHttpsUpgrade();
        if(fullscreen.owner()==t)exitFullscreen(t,true);
        closeFind();
        if(address.hasFocus())root.requestFocus();
        clearRememberedForChange(t,uri);
        t.error="";t.loading=true;t.clearConnection();t.progress=0;
        // No mutation or special-case handling of a Google OAuth URI.
        t.session.loadUri(uri);refresh(false);
    }
    // A Gecko-created popup reserves a slot even while the engine is opening it.
    private int residentTabs(){
        int n=downloads.retiredSessionCount();for(Tab tab:tabs)if(tab.pendingRestore==null||tab.session.isOpen())n++;
        return n;
    }
    private boolean canCreateTab(){return GeckoTabState.canCreate(tabs.size(),residentTabs());}
    private void tabLimitNotice(){
        toast(tabs.size()>=MAX_TABS?"Maximal "+MAX_TABS+" Tabplätze. Bitte einen Tab schließen.":"Acht aktive Gecko-Sitzungen. Einen inaktiven normalen Tab durch langes Drücken in der Tabübersicht parken oder schließen.");
    }
    private void newTab(){boolean privacy=isPrivateActive();newTab(GeckoHomePolicy.forTab(homepage,privacy),privacy);}
    private void newTab(String initialUri){newTab(initialUri,false);}
    private void newTab(String initialUri,boolean privateMode){
        if(runtime==null||destroyed||siteDataClearing||!NavigationPolicy.allowed(initialUri))return;
        if(!canCreateTab()){tabLimitNotice();return;}
        Tab previous=active;
        boolean desktop=privateMode&&isPrivateActive()?desktop(active):desktopDefault;
        Tab t=new Tab(null,desktop,privateMode);configure(t);tabs.add(t);protectPrivateScreens();
        try{t.session.open(runtime);select(t);navigate(initialUri);}
        catch(RuntimeException e){
            if(web.getSession()==t.session)web.releaseSession();
            tabs.remove(t);if(t.session.isOpen())t.session.close();
            if(active==t)active=null;protectPrivateScreens();toast("Tab konnte nicht geöffnet werden.");
            if(live(previous))select(previous);else if(!tabs.isEmpty())select(tabs.get(0));
        }
    }
    private void openPrivateTab(){
        if(!canCreateTab()){tabLimitNotice();return;}
        newTab("about:blank",true);
        if(isPrivateActive())toast("Privat · Screenshots gesperrt, solange private Tabs geöffnet sind.");
    }
    private void confirmClosePrivateTabs(){
        if(!hasPrivateTabs())return;
        new AlertDialog.Builder(this).setTitle("Private Tabs schließen?")
            .setMessage("Alle privaten Tabs und ihre temporären Sitzungen werden geschlossen. Normale Tabs und ihre Daten bleiben erhalten.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Schließen",(d,i)->closePrivateTabs()).show();
    }
    private void closePrivateTabs(){
        boolean selected=isPrivateActive();
        if(selected){if(fullscreen.owner()==active)exitFullscreen(active,true);closeFind();if(web.getSession()!=null)web.releaseSession();active=null;}
        if(popupDialog!=null&&popupOwner!=null&&popupOwner.privateMode)popupDialog.dismiss();
        for(Tab t:new ArrayList<>(tabs))if(t.privateMode){tabs.remove(t);if(t.session.isOpen())t.session.close();}
        if(selected){
            if(live(lastNormal))select(lastNormal);
            else if(!tabs.isEmpty())select(tabs.get(0));
            else newTab("about:blank",false);
        }
        protectPrivateScreens();refresh(true);saveTabs();
    }
    private static boolean isWebIntent(Intent incoming){return incoming!=null&&Intent.ACTION_VIEW.equals(incoming.getAction());}
    private static String externalLink(Intent incoming){
        return isWebIntent(incoming)?NavigationPolicy.externalLink(incoming.getAction(),incoming.getDataString()):null;
    }
    private void clearIncomingIntent(){setIntent(new Intent(this,GeckoTestActivity.class).setAction(Intent.ACTION_MAIN));}
    private void openExternal(Intent incoming,String uri){
        if(runtime==null||destroyed)return;
        if(siteDataClearing||waitingForSiteData){toast("Browserdaten werden noch gelöscht. Bitte Link danach erneut öffnen.");return;}
        if(!canCreateTab()){tabLimitNotice();return;}
        if(!uri.equals(incoming.getDataString()))toast("HTTP-Link wird ausschließlich als HTTPS geöffnet.");
        if(downloadListDialog!=null)downloadListDialog.dismiss();
        dismissTabOverview();dismissConnectionInfo();dismissLocalSearch();cancelSourceView();cancelWebsiteUpload();
        // Always open a normal, independent tab. Existing pages, including login
        // popups, are not overwritten. New tabs inherit the explicit desktop default.
        if(isPrivateActive())toast("Externer Link öffnet einen normalen Tab.");
        newTab(uri,false);
    }
    @Override protected void onNewIntent(Intent incoming){
        super.onNewIntent(incoming);clearIncomingIntent();
        if(!isWebIntent(incoming))return;
        String uri=externalLink(incoming);
        if(uri==null){toast("Nur gültige HTTPS-Weblinks werden geöffnet.");return;}
        openExternal(incoming,uri);
    }
    private void select(Tab t){
        if(!live(t))return;
        String pending=t.pendingRestore;
        if(pending!=null&&!t.session.isOpen()){
            if(!GeckoTabState.canActivate(residentTabs(),true)){toast("Acht Gecko-Sitzungen geöffnet. Bitte einen anderen Tab parken oder schließen.");return;}
            try{t.session.open(runtime);}
            catch(RuntimeException e){
                if(t.session.isOpen())t.session.close();
                toast("Gespeicherter Tab konnte nicht geöffnet werden.");
                if(active==null)refresh(false); // keep dormant metadata; retry or close explicitly
                return;
            }
        }
        if(active!=t){cancelSourceView();cancelWebsiteUpload();dismissLocalSearch();dismissConnectionInfo();dismissHttpsUpgrade();dismissDataDialog();cancelImageWork();dismissContextMenu();web.cancelPull();exitFullscreen(fullscreen.owner(),true);closeFind();if(downloadPrompt!=null)downloadPrompt.dismiss();}
        if(popupDialog!=null&&popupOwner!=t)popupDialog.dismiss();
        if(active!=t&&active!=null&&active.session.isOpen())active.session.setActive(false);
        active=t;
        if(t.privateMode&&downloadListDialog!=null)downloadListDialog.dismiss();
        protectPrivateScreens();
        if(!t.privateMode){
            Tab normal=t;while(normal.opener!=null)normal=normal.opener;
            if(live(normal))lastNormal=normal;
        }
        if(web.getSession()!=null&&web.getSession()!=t.session)web.releaseSession();
        attachSelected(t);dismissSuggestions();if(address.hasFocus())root.requestFocus();showToolbar();refresh(true);
        if(pending!=null){t.pendingRestore=null;navigate(pending);}
        saveTabs();
    }
    private void attachSelected(Tab t){
        // Do not repeatedly attach/deactivate an invisible Gecko surface from background page callbacks.
        if(!foreground||!live(t)||active!=t||!t.session.isOpen())return;
        if(web.getSession()!=t.session)web.setSession(t.session);
        t.session.setActive(true);
    }
    private void close(Tab t){
        if(!live(t))return;
        if(downloads.ownsSession(t.session)){toast("Dieser Tab gehört zu einem laufenden Download. Bitte warten oder den Download abbrechen.");return;}
        if(connectionInfoOwner==t)dismissConnectionInfo();
        if(active==t)dismissLocalSearch();
        if(uploadRequest!=null&&uploadRequest.owner==t)cancelWebsiteUpload();
        if(fullscreen.owner()==t)exitFullscreen(t,true);
        if(findOwner==t)closeFind();
        if(contextOwner==t)dismissContextMenu();
        if(httpsUpgradeOwner==t)dismissHttpsUpgrade();
        if(imageOwner==t)cancelImageWork();if(sourceView!=null&&sourceView.owner==t)cancelSourceView();
        if(downloadPrompt!=null&&downloadPromptOwner==t)downloadPrompt.dismiss();
        if(popupDialog!=null&&popupOwner==t)popupDialog.dismiss();
        int idx=tabs.indexOf(t);boolean selected=t==active;
        if(web.getSession()==t.session)web.releaseSession();
        tabs.remove(t);if(t.session.isOpen())t.session.close();eraseTabUploads(t);
        if(lastNormal==t)lastNormal=null;
        if(selected){
            active=null;
            if(tabs.isEmpty()){if(!destroyed)newTab("about:blank",false);}
            else select(tabs.contains(t.opener)?t.opener:tabs.get(Math.min(idx,tabs.size()-1)));
        }else refresh(false);
        protectPrivateScreens();saveTabs();
    }
    private void refresh(boolean updateAddress){
        if(destroyed||status==null)return;
        if(web!=null&&!canPullRefresh())web.cancelPull();
        count.setText(Integer.toString(tabs.size()));
        refreshTabOverview();
        Tab t=active;if(t==null)return;
        count.setTextColor(t.privateMode?PRIVATE:BLUE);
        if(privateHomeNote!=null)privateHomeNote.setVisibility(t.privateMode?View.VISIBLE:View.GONE);
        // A navigation callback must not overwrite an address the user is typing.
        if(updateAddress&&!address.hasFocus())setAddressText(NavigationPolicy.visibleAddress(t.uri));
        showContent(t);
        count.setContentDescription(tabs.size()+" offene Tabs – auswählen oder schließen");
        progress.setProgress(t.progress);progress.setVisibility(t.loading?View.VISIBLE:View.GONE);
        String host=NavigationPolicy.displayHost(t.uri);
        boolean verified=t.secure&&!t.loading&&NavigationPolicy.origin(t.uri).equals(t.securityOrigin);
        String msg=!t.error.isEmpty()?t.error:t.loading?"Lädt …":verified?"TLS bestätigt":NavigationPolicy.https(t.uri)!=null?t.connectionStatus.unverifiedLabel():"Bereit";
        boolean urgent=t.connectionStatus.requiresVisibleWarning(t.error);
        boolean warning=!t.error.isEmpty()||(!t.loading&&!verified&&NavigationPolicy.https(t.uri)!=null)||urgent;
        updateWebsiteWarning(warning);
        // Ordinary messages move to Website-Meldungen. Keep genuine blocks and
        // unambiguous security warnings prominent, plus the private-mode badge.
        status.setText(urgent?(t.privateMode?"PRIVAT · ":"")+host+" · "+(!t.error.isEmpty()?msg:t.connectionStatus.unverifiedLabel()):t.privateMode?"PRIVAT":"");
        status.setTextColor(urgent?WARN:PRIVATE);
        status.setVisibility(urgent||t.privateMode?View.VISIBLE:View.GONE);
        address.setContentDescription((t.privateMode?"Privater Tab – ":"")+(warning?"Adresse oder Suche – Website-Meldungen beachten":verified?"Adresse oder Suche – TLS bestätigt":"Adresse oder Suche"));
        refreshConnectionInfo();
    }
    private android.graphics.drawable.Drawable websiteWarningDrawable(){
        android.graphics.drawable.Drawable icon=getDrawable(android.R.drawable.ic_dialog_alert);
        if(icon!=null){icon=icon.mutate();icon.setTint(WARN);icon.setBounds(0,0,dp(18),dp(18));}
        return icon;
    }
    private CharSequence websiteMessagesTitle(boolean warning){
        if(!warning)return "Website-Meldungen";
        android.text.SpannableString label=new android.text.SpannableString("⚠ Website-Meldungen");
        android.graphics.drawable.Drawable icon=websiteWarningDrawable();
        Object marker=icon==null?new android.text.style.ForegroundColorSpan(WARN):
                new android.text.style.ImageSpan(icon,android.text.style.DynamicDrawableSpan.ALIGN_BASELINE);
        label.setSpan(marker,0,1,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return label;
    }
    private void updateWebsiteWarning(boolean warning){
        if(websiteWarningIcon==warning)return;
        websiteWarningIcon=warning;
        address.setCompoundDrawablesRelative(null,null,warning?websiteWarningDrawable():null,null);
        menuButton.setContentDescription(warning?"Browser-Menü – Website-Meldungen vorhanden":"Browser-Menü");
        menuButton.setTextColor(warning?WARN:FG);
        restoreToolbar.setTextColor(warning?WARN:FG);
        restoreToolbar.setContentDescription(warning?"Browserleiste einblenden – Website-Meldungen vorhanden":"Browserleiste einblenden");
    }
    private void dismissConnectionInfo(){if(connectionInfoDialog!=null)connectionInfoDialog.dismiss();}
    private String connectionDetails(Tab t){
        boolean verified=t.secure&&!t.loading&&NavigationPolicy.origin(t.uri).equals(t.securityOrigin)&&t.error.isEmpty();
        String details=t.loading&&!t.connectionStatus.requiresVisibleWarning(t.error)?"Seite lädt. Der Verbindungsstatus wird noch ausgewertet.":verified
                ?"Gecko bestätigt die sichere Verbindung zur angezeigten Herkunft."
                :t.connectionStatus.unverifiedDetails();
        String error=t.error.isEmpty()?"":"\n\nLadezustand: "+t.error;
        return NavigationPolicy.displayHost(t.uri)+"\n\n"+details+error
                +(verified?"":"\n\nKeine bestätigte TLS-Verbindung. Gib auf dieser Seite keine sensiblen Daten ein, solange die Prüfung nicht eindeutig ist.")
                +"\n\nHTTPS-only, Zertifikatsprüfung und Safe Browsing bleiben aktiv.";
    }
    private void showConnectionInfo(){
        Tab t=active;
        if(!foreground||!live(t)||!t.session.isOpen()||NavigationPolicy.https(t.uri)==null&&t.error.isEmpty())return;
        if(connectionInfoDialog!=null&&connectionInfoDialog.isShowing()){refreshConnectionInfo();return;}
        String details=connectionDetails(t);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Website-Meldungen").setMessage(details)
                .setPositiveButton("Schließen",null).create();
        connectionInfoDialog=dialog;connectionInfoOwner=t;connectionInfoText=details;
        if(hasPrivateTabs()&&dialog.getWindow()!=null)dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        dialog.setOnDismissListener(d->{if(connectionInfoDialog==dialog){connectionInfoDialog=null;connectionInfoOwner=null;connectionInfoText="";}});
        dialog.show();
    }
    private void refreshConnectionInfo(){
        AlertDialog dialog=connectionInfoDialog;Tab t=connectionInfoOwner;
        if(dialog==null)return;
        if(!foreground||!live(t)||active!=t||NavigationPolicy.https(t.uri)==null&&t.error.isEmpty()){dialog.dismiss();return;}
        String details=connectionDetails(t);
        if(!details.equals(connectionInfoText)){connectionInfoText=details;dialog.setMessage(details);}
    }
    private void buildFindBar(){
        findBar=new LinearLayout(this);findBar.setOrientation(LinearLayout.VERTICAL);findBar.setPadding(0,dp(3),0,0);
        LinearLayout row=row();findText=new EditText(this);findText.setSingleLine(true);findText.setSaveEnabled(false);
        findText.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        findText.setTextSize(15);findText.setTextColor(FG);findText.setHintTextColor(MUTED);findText.setHint("Auf Seite finden");
        findText.setInputType(InputType.TYPE_CLASS_TEXT);findText.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        findText.setPadding(dp(8),0,dp(8),0);findText.setBackground(buttonBg());
        findText.setContentDescription("Suchbegriff auf dieser Seite");
        row.addView(findText,new LinearLayout.LayoutParams(0,dp(48),1));
        findText.setOnEditorActionListener((v,action,event)->{
            if(action==EditorInfo.IME_ACTION_SEARCH||(event!=null&&event.getKeyCode()==android.view.KeyEvent.KEYCODE_ENTER&&event.getAction()==android.view.KeyEvent.ACTION_DOWN)){runFind(false);return true;}return false;
        });
        String[] glyphs={"⌕","‹","›","×"},descs={"Seitensuche starten","Vorheriger Treffer","Nächster Treffer","Seitensuche schließen"};
        Runnable[] actions={()->runFind(false),()->runFind(true),()->runFind(false),this::closeFind};
        for(int i=0;i<glyphs.length;i++){
            Button b=compactButton(glyphs[i],descs[i],actions[i]);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(42),dp(48));lp.leftMargin=dp(3);row.addView(b,lp);
        }
        findBar.addView(row,new LinearLayout.LayoutParams(-1,-2));
        findCount=new TextView(this);findCount.setTextSize(12);findCount.setTextColor(BLUE);findCount.setGravity(Gravity.END);findCount.setPadding(0,0,dp(4),0);
        findBar.addView(findCount,new LinearLayout.LayoutParams(-1,-2));chrome.addView(findBar,new LinearLayout.LayoutParams(-1,-2));
        findBar.setSaveFromParentEnabled(false);findBar.setVisibility(View.GONE);
    }
    private void showFind(){
        Tab t=active;if(t==null||!live(t)||!t.session.isOpen()||t.loading||NavigationPolicy.https(t.uri)==null)return;
        if(findOwner!=t){closeFind();findOwner=t;findEpoch++;lastFindQuery="";findBusy=false;findText.setText("");findCount.setText("");}
        showToolbar();dismissSuggestions();findBar.setVisibility(View.VISIBLE);findText.requestFocus();
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(findText,InputMethodManager.SHOW_IMPLICIT);
        try{t.session.getFinder().setDisplayFlags(GeckoSession.FINDER_DISPLAY_HIGHLIGHT_ALL);}catch(RuntimeException ignored){}
    }
    private void closeFind(){
        Tab old=findOwner;findOwner=null;findEpoch++;lastFindQuery="";findBusy=false;
        if(findBar==null)return;
        if(findText.hasFocus()){
            ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(findText.getWindowToken(),0);root.requestFocus();
        }
        findText.setText("");findCount.setText("");findBar.setVisibility(View.GONE);
        if(old!=null&&old.session.isOpen())try{old.session.getFinder().clear();}catch(RuntimeException ignored){}
    }
    private void runFind(boolean backwards){
        Tab t=findOwner;if(t==null||active!=t||!live(t)||!foreground||!t.session.isOpen()||findBusy)return;
        String query=PageToolsPolicy.findQuery(findText.getText().toString());
        if(query==null){findCount.setText("Suchbegriff eingeben.");return;}
        long epoch=++findEpoch;String location=t.uri;
        findBusy=true;findCount.setText("Sucht …");
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(findText.getWindowToken(),0);
        String previous=lastFindQuery;
        try{
            t.session.getFinder().find(query.equals(previous)?null:query,backwards?GeckoSession.FINDER_FIND_BACKWARDS:GeckoSession.FINDER_FIND_FORWARD)
                .accept(result->runOnUiThread(()->{
                    if(!findStillCurrent(t,epoch,location))return;
                    findBusy=false;lastFindQuery=query;
                    if(!query.equals(PageToolsPolicy.findQuery(findText.getText().toString()))){findCount.setText("Neuen Suchbegriff starten.");return;}
                    findCount.setText(result==null?"Suche nicht verfügbar":PageToolsPolicy.findLabel(result.found,result.current,result.total));
                }),error->runOnUiThread(()->{
                    if(findStillCurrent(t,epoch,location)){findBusy=false;lastFindQuery="";findCount.setText("Suche nicht verfügbar.");}
                }));
        }catch(RuntimeException e){findBusy=false;lastFindQuery="";findCount.setText("Suche nicht verfügbar.");}
    }
    private boolean findStillCurrent(Tab t,long epoch,String location){
        return live(t)&&foreground&&active==t&&findOwner==t&&findEpoch==epoch&&location.equals(t.uri);
    }
    private boolean desktop(Tab t){
        return t.session.getSettings().getUserAgentMode()==GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
            &&t.session.getSettings().getViewportMode()==GeckoSessionSettings.VIEWPORT_MODE_DESKTOP;
    }
    private void toggleDesktop(){
        Tab t=active;if(t==null||!live(t)||!t.session.isOpen()||t.loading)return;
        boolean blank=isHome(t);
        if(!blank&&NavigationPolicy.https(t.uri)==null)return;
        boolean enable=!desktop(t);String uri=t.uri;
        if(blank){applyDesktop(t,enable,false);return;}
        new AlertDialog.Builder(this).setTitle(enable?"Desktop-Modus einschalten?":"Mobile Ansicht wiederherstellen?")
            .setMessage("Die Seite wird neu geladen. Nicht während der Eingabe eines Formulars oder einer Anmeldung wechseln.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Neu laden",(d,i)->{
                if(!live(t)||active!=t||!foreground||t.loading||!uri.equals(t.uri))return;
                applyDesktop(t,enable,true);
            }).show();
    }
    private void applyDesktop(Tab t,boolean enable,boolean reload){
        closeFind();GeckoSessionSettings settings=t.session.getSettings();
        int oldUa=settings.getUserAgentMode(),oldViewport=settings.getViewportMode();
        try{
            // Gecko's documented browser display modes, not a custom UA identity.
            settings.setUserAgentMode(enable?GeckoSessionSettings.USER_AGENT_MODE_DESKTOP:GeckoSessionSettings.USER_AGENT_MODE_MOBILE);
            settings.setViewportMode(enable?GeckoSessionSettings.VIEWPORT_MODE_DESKTOP:GeckoSessionSettings.VIEWPORT_MODE_MOBILE);
            if(reload){t.clearConnection();t.error="";t.session.reload();}
        }catch(RuntimeException e){
            try{settings.setUserAgentMode(oldUa);settings.setViewportMode(oldViewport);}catch(RuntimeException ignored){}
            toast("Ansichtswechsel nicht möglich.");return;
        }
        if(!t.privateMode){
            desktopDefault=enable;
            browserSettings.edit().putBoolean(DESKTOP_DEFAULT,enable).apply();
        }
        saveTabs();refresh(false);
    }
    private void dismissContextMenu(){if(contextDialog!=null)contextDialog.dismiss();}
    private boolean contextValid(Tab t,String page,String base,boolean imageOnly){
        return live(t)&&active==t&&foreground&&t.session.isOpen()&&web.getSession()==t.session
            &&fullscreen.owner()==null&&(imageOnly?GeckoImageSavePolicy.pageReady(t.loading,t.error):!t.loading&&t.error.isEmpty())&&java.util.Objects.equals(page,t.uri)
            &&GeckoContextPolicy.sourceAllowed(page,t.securityOrigin,base,t.secure)
            &&popupDialog==null&&downloadPrompt==null&&downloadListDialog==null&&bookmarkImportDialog==null&&!bookmarkImportBusy;
    }
    private void contextTarget(Tab owner,String name,String uri,boolean bookmark,List<String> labels,List<Runnable> actions){
        if(uri==null)return;
        labels.add(name+" öffnen");actions.add(()->navigate(uri));
        if(canCreateTab()){
            labels.add(name+" in neuem Tab öffnen");actions.add(()->newTab(uri,owner.privateMode));
        }
        String copy=GeckoContextPolicy.copyable(uri,owner.privateMode);
        if(copy!=null){
            labels.add(name+"-Adresse kopieren");actions.add(()->{
                try{
                    android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText(name,copy));toast("Adresse kopiert.");
                }catch(RuntimeException e){toast("Adresse konnte nicht kopiert werden.");}
            });
            if(bookmark){
                labels.add("Link als Lesezeichen speichern");actions.add(()->{
                    GeckoLists.Entry prior=lists.find(copy);editBookmark(copy,prior,prior==null?"":prior.folder,false);
                });
            }
        }
    }
    private void showContextMenu(Tab owner,GeckoSession.ContentDelegate.ContextElement element){
        if(element==null||contextDialog!=null||imageFetchBusy)return;
        String image=GeckoContextPolicy.image(element.srcUri,element.type==GeckoSession.ContentDelegate.ContextElement.TYPE_IMAGE);
        boolean imageOnly=!owner.error.isEmpty();
        if(!contextValid(owner,owner.uri,element.baseUri,imageOnly)||imageOnly&&image==null)return;
        String link=imageOnly?null:GeckoContextPolicy.openable(element.linkUri);
        if(link==null&&image==null)return;
        web.cancelPull();closeFind();dismissSuggestions();
        List<String> labels=new ArrayList<>();List<Runnable> actions=new ArrayList<>();
        contextTarget(owner,"Link",link,true,labels,actions);
        contextTarget(owner,"Bild",image,false,labels,actions);
        String page=owner.uri,base=element.baseUri;
        String imageTarget=GeckoImageSavePolicy.target(image,owner.privateMode);
        if(image!=null&&!owner.privateMode&&GeckoDownloads.supported()){
            labels.add("Bild speichern");actions.add(()->{
                if(imageTarget==null){toast("Diese Bildadresse ist nicht direkt speicherbar.");return;}
                beginImageSave(owner,page,base,imageTarget);
            });
        }
        labels.add("Website-Meldungen");actions.add(this::showConnectionInfo);
        String title=link!=null&&image!=null?"Link und Bild":link!=null?"Link":"Bild";
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(owner.privateMode?"PRIVAT · "+title:title)
            .setItems(labels.toArray(new String[0]),(d,i)->{
                if(contextDialog!=d||i<0||i>=actions.size()||!contextValid(owner,page,base,imageOnly))return;
                d.dismiss();actions.get(i).run();
            }).setNegativeButton("Schließen",null).create();
        contextDialog=dialog;contextOwner=owner;
        dialog.setOnDismissListener(d->{if(contextDialog==dialog){contextDialog=null;contextOwner=null;}});
        dialog.show();
    }
    private void cancelImageWork(){
        imageEpoch++;imageFetchBusy=false;
        GeckoResult<WebResponse> pending=imageFetchResult;imageFetchResult=null;
        if(pending!=null)try{pending.cancel();}catch(RuntimeException ignored){}
        java.io.InputStream probe=imageProbeInput;imageProbeInput=null;
        if(probe!=null&&downloads!=null)downloads.discard(probe);
        if(imageDownloadPrompt&&downloadPrompt!=null)downloadPrompt.dismiss();
        imageOwner=null;
    }
    private boolean imageCurrent(Tab owner,String page,String base,long ticket){
        return ticket==imageEpoch&&imageOwner==owner&&!owner.privateMode&&live(owner)&&active==owner&&foreground
            &&owner.session.isOpen()&&web.getSession()==owner.session&&fullscreen.owner()==null&&GeckoImageSavePolicy.pageReady(owner.loading,owner.error)
            &&java.util.Objects.equals(page,owner.uri)&&GeckoContextPolicy.sourceAllowed(page,owner.securityOrigin,base,owner.secure);
    }
    private void imageFailure(Tab owner,String page,String base,long ticket,String message){
        if(ticket!=imageEpoch||imageOwner!=owner)return;
        boolean visible=imageCurrent(owner,page,base,ticket);
        cancelImageWork();if(visible)toast(message);
    }
    private void beginImageSave(Tab owner,String page,String base,String uri){
        if(!contextValid(owner,page,base,true)||imageFetchBusy||owner.privateMode||
            GeckoImageSavePolicy.target(uri,false)==null||!GeckoDownloads.supported()||!downloads.canStart()){
            toast("Bild kann momentan nicht gespeichert werden.");return;
        }
        final long ticket=++imageEpoch;imageOwner=owner;imageFetchBusy=true;
        toast("Bild wird vorbereitet …");
        try{
            WebRequest request=new WebRequest.Builder(uri).method("GET")
                .cacheMode(WebRequest.CACHE_MODE_NO_STORE)
                .header("Accept","image/avif,image/webp,image/png,image/jpeg,image/gif,image/bmp,image/tiff,image/x-icon")
                .build();
            // The one explicit image GET never carries cookies, authorization or referrer,
            // follows no redirects and is not placed into the browsing cache.
            imageFetchResult=new GeckoWebExecutor(runtime).fetch(request,
                GeckoWebExecutor.FETCH_FLAGS_ANONYMOUS|GeckoWebExecutor.FETCH_FLAGS_NO_REDIRECTS);
            imageFetchResult.accept(response->{
                if(!imageCurrent(owner,page,base,ticket)||downloadPrompt!=null||contextDialog!=null){
                    if(response!=null)downloads.discard(response.body);
                    if(ticket==imageEpoch)cancelImageWork();
                    return;
                }
                imageFetchResult=null;
                if(response==null||response.body==null){
                    imageFailure(owner,page,base,ticket,"Bild ist nicht direkt verfügbar.");return;
                }
                String mime=GeckoImageSavePolicy.mime(GeckoDownloadPolicy.header(response.headers,"Content-Type"));
                long length=GeckoDownloadPolicy.contentLength(response.headers);
                if(!GeckoImageSavePolicy.accepts(uri,response.uri,response.isSecure,response.statusCode,response.redirected,length,mime)){
                    downloads.discard(response.body);
                    imageFailure(owner,page,base,ticket,"Nur direkt verfügbare sichere Bilddateien bis 32 MiB werden gespeichert.");return;
                }
                String name=GeckoImageSavePolicy.name(uri,GeckoDownloadPolicy.header(response.headers,"Content-Disposition"),mime);
                imageProbeInput=response.body;
                try{
                    response.setReadTimeoutMillis(10_000);
                    imageProbeWorker.execute(()->{
                        try{
                            java.io.InputStream input=GeckoImageSavePolicy.probe(response.body,mime);
                            runOnUiThread(()->{
                                if(!imageCurrent(owner,page,base,ticket)||downloadPrompt!=null||contextDialog!=null||downloadListDialog!=null){
                                    downloads.discard(input);if(ticket==imageEpoch)cancelImageWork();return;
                                }
                                imageProbeInput=null;imageFetchBusy=false;
                                if(!downloads.canStart()){downloads.discard(input);cancelImageWork();toast("Download-Grenze erreicht.");return;}
                                confirmDownload(owner,response,input,name,mime,length,GeckoImageSavePolicy.LIMIT,ticket,page,base);
                            });
                        }catch(Exception e){
                            downloads.discard(response.body);
                            runOnUiThread(()->imageFailure(owner,page,base,ticket,"Keine gültige Bilddatei oder Bild nicht verfügbar."));
                        }
                    });
                }catch(RuntimeException e){
                    imageFailure(owner,page,base,ticket,"Bild konnte nicht vorbereitet werden.");
                }
            },failure->imageFailure(owner,page,base,ticket,"Bild nicht direkt verfügbar (z. B. Anmeldung oder Weiterleitung erforderlich)."));
        }catch(RuntimeException e){imageFailure(owner,page,base,ticket,"Bild konnte nicht angefordert werden.");}
    }
    private boolean sourceEligible(Tab t){
        return menuOwnerCurrent(t)&&t.session.isOpen()&&web.getSession()==t.session
            &&!t.privateMode&&!t.loading&&t.error.isEmpty()&&t.secure
            &&NavigationPolicy.origin(t.uri).equals(t.securityOrigin)&&GeckoPublicSource.target(t.uri)
            &&fullscreen.owner()==null&&!siteDataClearing&&!waitingForSiteData&&!cacheClearing
            &&uploadRequest==null&&!imageFetchBusy&&downloadPrompt==null&&downloadListDialog==null
            &&popupDialog==null&&bookmarkImportDialog==null&&!bookmarkImportBusy&&bookmarkExportOwner==null;
    }
    private boolean sourceCurrent(SourceView r){
        return sourceView==r&&!r.cancelled&&sourceEligible(r.owner)&&r.page.equals(r.owner.uri);
    }
    private void cancelSourceView(){
        SourceView r=sourceView;sourceView=null;
        if(r==null)return;
        r.cancelled=true;
        if(r.pending!=null)try{r.pending.cancel();}catch(RuntimeException ignored){}
        r.pending=null;
        if(r.input!=null&&downloads!=null)downloads.discard(r.input);
        r.input=null;r.exportBytes=null;r.exportUri=null;
        if(r.dialog!=null){AlertDialog d=r.dialog;r.dialog=null;d.dismiss();}
    }
    private void sourceDialog(SourceView r,AlertDialog d){
        r.dialog=d;
        d.setOnDismissListener(ignored->{if(sourceView==r&&r.dialog==d)cancelSourceView();});
        d.show();
    }
    private void confirmSourceView(Tab t){
        if(!sourceEligible(t)||sourceView!=null)return;
        final SourceView r=new SourceView(t);sourceView=r;
        sourceDialog(r,new AlertDialog.Builder(this).setTitle("Öffentlichen HTML-Quelltext abrufen?")
            .setMessage(r.page+"\n\nRocky fragt diese Adresse einmal neu ohne Cookies, Anmeldung, Referrer und Weiterleitungen ab. Nur öffentliche HTML-Antworten; nicht die bereits geladene Seite oder das DOM. Keine privaten oder persönlichen Seiten verwenden.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Abrufen",(d,i)->{
                if(!sourceCurrent(r)){cancelSourceView();return;}
                r.dialog=null;d.dismiss();fetchPublicSource(r);
            }).create());
    }
    private void sourceError(SourceView r,String message){
        if(sourceView!=r)return;
        boolean visible=sourceCurrent(r);cancelSourceView();if(visible)toast(message);
    }
    private void fetchPublicSource(SourceView r){
        if(!sourceCurrent(r)){cancelSourceView();return;}
        sourceDialog(r,new AlertDialog.Builder(this).setTitle("HTML wird abgerufen …")
            .setMessage("Einmalige anonyme HTTPS-Abfrage.").setNegativeButton("Abbrechen",null).create());
        sourceUi.postDelayed(()->{if(sourceView==r&&(r.pending!=null||r.input!=null))sourceError(r,"Zeitlimit beim HTML-Abruf.");},20000);
        try{
            WebRequest request=new WebRequest.Builder(r.page).method("GET").cacheMode(WebRequest.CACHE_MODE_NO_STORE)
                .header("Accept","text/html, application/xhtml+xml").build();
            r.pending=new GeckoWebExecutor(runtime).fetch(request,
                GeckoWebExecutor.FETCH_FLAGS_ANONYMOUS|GeckoWebExecutor.FETCH_FLAGS_NO_REDIRECTS);
            r.pending.accept(response->{
                r.pending=null;
                if(!sourceCurrent(r)){if(response!=null)downloads.discard(response.body);if(sourceView==r)cancelSourceView();return;}
                String type=response==null?null:GeckoDownloadPolicy.header(response.headers,"Content-Type");
                if(response==null||response.body==null||!GeckoPublicSource.accepts(r.page,response.uri,response.isSecure,response.statusCode,response.redirected,type)){
                    if(response!=null)downloads.discard(response.body);
                    sourceError(r,"Keine direkt verfügbare sichere öffentliche HTML-Antwort.");return;
                }
                r.input=response.body;
                try{
                    response.setReadTimeoutMillis(8000);
                    sourceWorker.execute(()->{
                        try(java.io.InputStream in=response.body){
                            GeckoPublicSource.Result result=GeckoPublicSource.read(in,type,()->r.cancelled);
                            runOnUiThread(()->{
                                r.input=null;
                                if(!sourceCurrent(r)){if(sourceView==r)cancelSourceView();return;}
                                AlertDialog old=r.dialog;r.dialog=null;if(old!=null)old.dismiss();
                                renderPublicSource(r,result);
                            });
                        }catch(Exception e){runOnUiThread(()->sourceError(r,"HTML konnte nicht vollständig gelesen werden."));}
                    });
                }catch(RuntimeException e){sourceError(r,"HTML-Abruf nicht verfügbar.");}
            },failure->sourceError(r,"HTML-Abruf fehlgeschlagen (keine Weiterleitungen oder Anmeldung)."));
        }catch(RuntimeException e){sourceError(r,"HTML konnte nicht angefordert werden.");}
    }
    private void renderPublicSource(SourceView r,GeckoPublicSource.Result result){
        if(!sourceCurrent(r)){cancelSourceView();return;}
        LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(16),dp(8),dp(16),dp(8));
        TextView detail=new TextView(this);detail.setTextColor(MUTED);wrap.addView(detail);
        EditText search=dialogInput("","Im Quelltext suchen");
        search.setSingleLine(true);search.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(128)});
        wrap.addView(search);
        LinearLayout controls=new LinearLayout(this);controls.setOrientation(LinearLayout.HORIZONTAL);wrap.addView(controls);
        ScrollView scroll=new ScrollView(this);TextView body=new TextView(this);
        body.setTypeface(Typeface.MONOSPACE);body.setTextSize(13);body.setTextColor(FG);
        body.setAutoLinkMask(0);body.setLinksClickable(false);body.setTextIsSelectable(false);
        scroll.addView(body);wrap.addView(scroll,new LinearLayout.LayoutParams(-1,dp(300)));
        int[] offset={0};String[] previous={""};int[] last={-1};
        Runnable draw=()->{
            int from=offset[0],to=Math.min(from+GeckoPublicSource.PAGE,result.text.length());
            detail.setText((result.truncated?"Auszug (max. 256 KiB)":"HTML-Text")+" · "+(from+1)+"–"+to+" / "+result.text.length()+" Zeichen");
            body.setText(result.text.substring(from,to));scroll.scrollTo(0,0);
        };
        controls.addView(button("‹","Vorheriger Textabschnitt",()->{offset[0]=Math.max(0,offset[0]-GeckoPublicSource.PAGE);draw.run();}),new LinearLayout.LayoutParams(0,dp(48),1));
        controls.addView(button("›","Nächster Textabschnitt",()->{if(offset[0]+GeckoPublicSource.PAGE<result.text.length())offset[0]+=GeckoPublicSource.PAGE;draw.run();}),new LinearLayout.LayoutParams(0,dp(48),1));
        controls.addView(button("Suchen","Nächster Texttreffer",()->{
            String q=search.getText().toString();if(q.isEmpty())return;
            int start=q.equals(previous[0])?last[0]+1:0;int found=GeckoPublicSource.find(result.text,q,start);
            if(found<0&&start>0)found=GeckoPublicSource.find(result.text,q,0);
            previous[0]=q;last[0]=found;
            if(found<0){toast("Kein Treffer im geladenen HTML.");return;}
            offset[0]=Math.max(0,found-80);draw.run();
            android.text.SpannableString highlighted=new android.text.SpannableString(body.getText());
            int at=found-offset[0],end=Math.min(highlighted.length(),at+q.length());
            highlighted.setSpan(new android.text.style.BackgroundColorSpan(0xff796016),at,end,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            body.setText(highlighted);
        }),new LinearLayout.LayoutParams(0,dp(48),2));
        draw.run();
        AlertDialog window=new AlertDialog.Builder(this).setTitle("HTML-Quelltext · anonyme Antwort").setView(wrap)
            .setNeutralButton("Als TXT speichern",null).setNegativeButton("Schließen",null).create();
        sourceDialog(r,window);
        if(window.getWindow()!=null)window.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        window.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->confirmSourceExport(r,result));
    }
    private void confirmSourceExport(SourceView r,GeckoPublicSource.Result result){
        if(!sourceCurrent(r)||r.exportPicking||r.exportWriting)return;
        // Transfer the existing result only; never refetch the page.
        AlertDialog old=r.dialog;r.dialog=null;if(old!=null)old.dismiss();
        sourceDialog(r,new AlertDialog.Builder(this).setTitle("Quelltext als TXT speichern?")
            .setMessage((result.truncated?"Der bereits angezeigte begrenzte HTML-Auszug":"Der bereits abgerufene HTML-Text")+" wird als UTF-8-Textdatei gespeichert. Auch öffentliche Antworten können persönliche Inhalte enthalten. Wähle einen vertrauenswürdigen, möglichst lokalen Speicherort. Der ausgewählte Speicheranbieter kann die Datei verarbeiten. Keine neue Webseitenabfrage.")
            .setNegativeButton("Abbrechen",(d,i)->{
                if(!sourceCurrent(r)){cancelSourceView();return;}
                r.dialog=null;d.dismiss();renderPublicSource(r,result);
            }).setPositiveButton("Datei auswählen",(d,i)->{
                if(!sourceCurrent(r)){cancelSourceView();return;}
                r.dialog=null;d.dismiss();
                try{
                    r.exportBytes=GeckoPublicSource.exportBytes(result);r.exportPicking=true;
                    Intent save=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain")
                        .putExtra(Intent.EXTRA_TITLE,GeckoPublicSource.exportName(result))
                        .putExtra(Intent.EXTRA_LOCAL_ONLY,true).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                    startActivityForResult(save,SOURCE_EXPORT_REQUEST);
                }catch(Exception e){sourceError(r,"TXT-Dateiauswahl nicht verfügbar.");}
            }).create());
    }
    private void processSourceExport(){
        SourceView r=sourceView;
        if(r==null||r.exportPicking||r.exportWriting||r.exportUri==null||!foreground)return;
        if(!sourceCurrent(r)||r.exportBytes==null){cancelSourceView();return;}
        android.net.Uri uri=r.exportUri;byte[] content=r.exportBytes;
        r.exportBytes=null;r.exportUri=null;r.exportWriting=true;
        sourceDialog(r,new AlertDialog.Builder(this).setTitle("TXT wird gespeichert …")
            .setMessage("Nur der ausgewählte Speicherort wird beschrieben. Bei Abbruch kann eine unvollständige Datei zurückbleiben.")
            .setNegativeButton("Abbrechen",(d,i)->cancelSourceView()).setCancelable(false).create());
        try{sourceWorker.execute(()->{
            boolean saved=false;
            try{
                if(r.cancelled)throw new java.io.InterruptedIOException("Cancelled");
                try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                    if(out==null)throw new java.io.IOException("No output");
                    GeckoPublicSource.writeExport(out,content,()->r.cancelled);
                }
                saved=!r.cancelled;
            }catch(Exception ignored){}
            final boolean complete=saved;
            runOnUiThread(()->{
                if(sourceView!=r)return;
                boolean visible=sourceCurrent(r);cancelSourceView();
                if(visible)toast(complete?"Quelltext als TXT gespeichert.":"TXT konnte nicht gespeichert werden; Datei kann unvollständig sein.");
            });
        });}catch(java.util.concurrent.RejectedExecutionException e){sourceError(r,"TXT-Export nicht verfügbar.");}
    }
    private void sharePage(){
        if(isPrivateActive())return;
        Tab t=active;String uri=t==null?null:PageToolsPolicy.shareable(t.uri,t.secure&&!t.loading&&NavigationPolicy.origin(t.uri).equals(t.securityOrigin));
        if(uri==null){toast("Nur unbedenklich gefilterte bestätigte HTTPS-Adressen können geteilt werden.");return;}
        android.content.Intent send=new android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT,uri);
        try{startActivity(android.content.Intent.createChooser(send,"Adresse teilen"));}catch(RuntimeException e){toast("Teilen nicht verfügbar.");}
    }
    private void recordVisit(Tab t){
        if(live(t)&&!t.privateMode&&active==t&&foreground&&!t.loading&&t.error.isEmpty()&&t.secure
                &&NavigationPolicy.origin(t.uri).equals(t.securityOrigin))lists.record(t.uri);
    }
    private void dismissHttpsUpgrade(){if(httpsUpgradeDialog!=null)httpsUpgradeDialog.dismiss();}
    private boolean httpsOwnerCurrent(Tab owner){
        return !destroyed&&foreground&&active==owner&&live(owner)&&owner.session.isOpen();
    }
    /** Only an actual denied top-level HTTP navigation can offer its HTTPS alternative.
     * No extraction of redirect parameters, auto retry, external intent or cleartext request. */
    private boolean offerHttpsUpgrade(Tab owner,String raw,boolean newWindow,boolean userGestureOrRedirect){
        String candidate=NavigationPolicy.httpsAlternative(raw);
        if(httpsUpgradeDialog!=null&&httpsUpgradeOwner==owner)return candidate!=null;
        boolean busy=httpsUpgradeDialog!=null||dataDialog!=null||popupDialog!=null||contextDialog!=null
                ||downloadPrompt!=null||downloadListDialog!=null||bookmarkImportBusy||fullscreen.owner()!=null;
        if(!NavigationPolicy.canOfferHttps(candidate,owner.attemptedHttpsUpgrade,httpsOwnerCurrent(owner),userGestureOrRedirect,busy))return false;
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Alter HTTP-Link")
            .setMessage("Ziel: "+NavigationPolicy.displayHost(candidate)+"\n\nDer Link ist unverschlüsselt. Möchtest du dieselbe Adresse stattdessen sicher mit HTTPS öffnen? Wenn HTTPS dort nicht verfügbar ist, bleibt HTTP blockiert.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("HTTPS öffnen",(d,i)->{
                if(httpsUpgradeDialog!=d||httpsUpgradeOwner!=owner||!httpsOwnerCurrent(owner))return;
                if(newWindow){
                    if(!canCreateTab()){tabLimitNotice();return;}
                    newTab(candidate,owner.privateMode);
                    if(active!=owner&&active!=null)active.attemptedHttpsUpgrade=candidate;
                }else{owner.attemptedHttpsUpgrade=candidate;navigate(candidate);}
            }).create();
        httpsUpgradeDialog=dialog;httpsUpgradeOwner=owner;web.cancelPull();
        dialog.setOnDismissListener(d->{if(httpsUpgradeDialog==dialog){httpsUpgradeDialog=null;httpsUpgradeOwner=null;}});
        dialog.show();return true;
    }
    private void configure(Tab t){
        t.session.setScrollDelegate(new GeckoSession.ScrollDelegate(){
            @Override public void onScrollChanged(GeckoSession session,int scrollX,int scrollY){
                if(live(t)){t.scrollY=scrollY;if(active==t&&scrollY>0)web.cancelPull();}
            }
        });
        t.session.setNavigationDelegate(new GeckoSession.NavigationDelegate(){
            @Override public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession s,LoadRequest request){
                if(sourceView!=null&&sourceView.owner==t)cancelSourceView();
                boolean blankPopup=request.target==TARGET_WINDOW_NEW&&(request.uri==null||request.uri.isEmpty());
                if(!live(t)||(!blankPopup&&!NavigationPolicy.allowed(request.uri))){
                    if(live(t)){
                        if(request.hasUserGesture&&!request.isRedirect)t.attemptedHttpsUpgrade=null;
                        boolean offered=offerHttpsUpgrade(t,request.uri,request.target==TARGET_WINDOW_NEW,request.hasUserGesture||request.isRedirect);
                        t.error=offered?"HTTP blockiert – sichere Alternative möglich":"Navigation blockiert: nur HTTPS";
                        t.clearConnection();t.loading=false;if(fullscreen.owner()==t)exitFullscreen(t,true);
                        setRemembered(t,GeckoTabState.BLANK);if(active==t)refresh(false);
                    }
                    return GeckoResult.deny();
                }
                if(request.hasUserGesture&&!request.isRedirect)t.attemptedHttpsUpgrade=null;
                // Normal redirect and window.opener semantics are left to Gecko.
                return GeckoResult.allow();
            }
            @Override public void onLocationChange(GeckoSession s,String uri,
                    List<GeckoSession.PermissionDelegate.ContentPermission> perms,Boolean hasUserGesture){
                if(!live(t))return;
                if(uploadRequest!=null&&uploadRequest.owner==t&&!java.util.Objects.equals(uploadRequest.page,uri))cancelWebsiteUpload();
                if(fullscreen.owner()==t&&!NavigationPolicy.origin(t.uri).equals(NavigationPolicy.origin(uri)))exitFullscreen(t,true);
                if(active==t&&!java.util.Objects.equals(t.uri,uri)){cancelSourceView();cancelImageWork();dismissContextMenu();web.cancelPull();}
                if(findOwner==t&&!java.util.Objects.equals(t.uri,uri))closeFind();
                if(uri==null||!NavigationPolicy.allowed(uri)){t.uri="about:blank";t.clearConnection();t.error="Nicht unterstützte Seite";s.stop();setRemembered(t,GeckoTabState.BLANK);}
                else {
                    if(!NavigationPolicy.origin(uri).equals(NavigationPolicy.origin(t.uri))){t.clearConnection();}
                    t.uri=uri;
                    if(!t.loading&&t.secure)rememberConfirmed(t);else clearRememberedForChange(t,uri);
                }
                if(active==t){attachSelected(t);refresh(true);}else refreshTabOverview();
            }
            @Override public void onCanGoBack(GeckoSession s,boolean b){if(live(t)){t.back=b;if(active==t)refresh(false);}}
            @Override public void onCanGoForward(GeckoSession s,boolean b){if(live(t)){t.forward=b;if(active==t)refresh(false);}}
            @Override public GeckoResult<GeckoSession> onNewSession(GeckoSession s,String uri){
                if(!live(t)||active!=t||!foreground)return GeckoResult.fromValue(null);
                if(!canCreateTab()){tabLimitNotice();return GeckoResult.fromValue(null);}
                if(uri!=null&&!uri.isEmpty()&&!NavigationPolicy.allowed(uri)){
                    // A Gecko new-window request still requires explicit native user approval.
                    offerHttpsUpgrade(t,uri,true,true);
                    return GeckoResult.fromValue(null);
                }
                // Gecko opens and loads this fresh session itself. Preserve opener and
                // POST/redirect semantics; never call open() or loadUri() from here.
                Tab child=new Tab(t,desktop(t));configure(child);tabs.add(child);select(child);
                web.post(()->attachSelected(child));
                return GeckoResult.fromValue(child.session);
            }
            @Override public GeckoResult<String> onLoadError(GeckoSession s,String uri,WebRequestError error){
                if(live(t)){
                    if(uploadRequest!=null&&uploadRequest.owner==t)cancelWebsiteUpload();
                    if(NavigationPolicy.allowed(uri))t.uri=uri;
                    if(contextOwner==t)dismissContextMenu();if(imageOwner==t)cancelImageWork();if(sourceView!=null&&sourceView.owner==t)cancelSourceView();
                    t.clearConnection();t.loading=false;setRemembered(t,GeckoTabState.BLANK);
                    boolean blockedSecurity=error.category==WebRequestError.ERROR_CATEGORY_SECURITY||
                             error.category==WebRequestError.ERROR_CATEGORY_SAFEBROWSING;
                    if(blockedSecurity){if(httpsUpgradeOwner==t)dismissHttpsUpgrade();t.error="Sicherheitsfehler – Seite blockiert";}
                    else if((httpsUpgradeOwner==t&&httpsUpgradeDialog!=null)||offerHttpsUpgrade(t,uri,false,true))t.error="HTTP blockiert – sichere Alternative möglich";
                    else if(error.code==WebRequestError.ERROR_HTTPS_ONLY)t.error="HTTPS nicht verfügbar – HTTP blockiert";
                    else if(error.code==WebRequestError.ERROR_UNKNOWN)t.error="Unbekannter Ladefehler ("+error.code+")";
                    else t.error="Seite nicht geladen ("+error.code+")";
                    if(fullscreen.owner()==t)exitFullscreen(t,true);
                    if(active==t)refresh(true);
                }
                // No custom error-document exception APIs, no insecure retry.
                return GeckoResult.fromValue(null);
            }
        });
        t.session.setProgressDelegate(new GeckoSession.ProgressDelegate(){
            @Override public void onPageStart(GeckoSession s,String uri){
                if(!live(t))return;
                if(uploadRequest!=null&&uploadRequest.owner==t)cancelWebsiteUpload();
                if(connectionInfoOwner==t)dismissConnectionInfo();
                if(contextOwner==t)dismissContextMenu();if(imageOwner==t)cancelImageWork();if(sourceView!=null&&sourceView.owner==t)cancelSourceView();
                if(fullscreen.owner()==t)exitFullscreen(t,true);
                if(findOwner==t)closeFind();
                if(!NavigationPolicy.allowed(uri)){s.stop();t.clearConnection();t.loading=false;t.error="Navigation blockiert: nur HTTPS";setRemembered(t,GeckoTabState.BLANK);if(active==t)refresh(false);return;}
                if(httpsUpgradeOwner==t)dismissHttpsUpgrade();
                clearRememberedForChange(t,uri);
                t.uri=uri;t.clearConnection();t.loading=true;t.error="";t.progress=0;t.scrollY=0;
                if(active==t){attachSelected(t);refresh(true);}
            }
            @Override public void onProgressChange(GeckoSession s,int p){if(live(t)){t.progress=p;if(active==t)refresh(false);}}
            @Override public void onPageStop(GeckoSession s,boolean success){
                if(live(t)){t.loading=false;if(!success&&t.error.isEmpty())t.error="Seite nicht vollständig geladen";if(!t.error.isEmpty()&&fullscreen.owner()==t)exitFullscreen(t,true);rememberConfirmed(t);if(active==t){if(success)recordVisit(t);attachSelected(t);refresh(false);}}
            }
            @Override public void onSecurityChange(GeckoSession s,SecurityInformation security){
                if(!live(t))return;
                String current=NavigationPolicy.origin(t.uri), origin=NavigationPolicy.origin(security.origin);
                t.connectionStatus=GeckoConnectionStatus.fromReport(current,origin,security.isSecure,security.isException,
                        security.mixedModeActive==SecurityInformation.CONTENT_LOADED||security.mixedModePassive==SecurityInformation.CONTENT_LOADED);
                t.secure=t.connectionStatus==GeckoConnectionStatus.VERIFIED;
                t.securityOrigin=t.secure?origin:"";if(!t.secure&&uploadRequest!=null&&uploadRequest.owner==t)cancelWebsiteUpload();if(!t.secure&&contextOwner==t)dismissContextMenu();if(!t.secure&&imageOwner==t)cancelImageWork();if(!t.secure&&sourceView!=null&&sourceView.owner==t)cancelSourceView();if(!t.secure&&fullscreen.owner()==t)exitFullscreen(t,true);
                if(!t.loading)rememberConfirmed(t);if(active==t){recordVisit(t);refresh(false);}
            }
        });
        t.session.setContentDelegate(new GeckoSession.ContentDelegate(){
            @Override public void onContextMenu(GeckoSession session,int x,int y,ContextElement element){showContextMenu(t,element);}
            @Override public void onFullScreen(GeckoSession session,boolean entered){onEngineFullscreen(t,entered);}
            @Override public void onExternalResponse(GeckoSession session,WebResponse response){requestDownload(t,response);}
            @Override public void onTitleChange(GeckoSession s,String title){
                if(live(t)){t.title=title==null?"Tab":title.substring(0,Math.min(title.length(),100));if(active==t)refresh(false);}
            }
            @Override public void onCloseRequest(GeckoSession s){if(live(t)&&t.opener!=null)web.post(()->{if(live(t))close(t);});}
            @Override public void onFocusRequest(GeckoSession s){if(live(t)&&foreground&&t.opener==active)select(t);}
            @Override public void onCrash(GeckoSession s){downloads.failSession(s,"Gecko-Sitzung abgestürzt");if(live(t)){if(uploadRequest!=null&&uploadRequest.owner==t)cancelWebsiteUpload();if(contextOwner==t)dismissContextMenu();if(imageOwner==t)cancelImageWork();if(sourceView!=null&&sourceView.owner==t)cancelSourceView();t.loading=false;t.clearConnection();t.error="Gecko-Tab abgestürzt; bitte schließen";exitFullscreen(t,false);setRemembered(t,GeckoTabState.BLANK);if(active==t)refresh(false);}}
            @Override public void onKill(GeckoSession s){downloads.failSession(s,"Gecko-Sitzung beendet");if(live(t)){if(uploadRequest!=null&&uploadRequest.owner==t)cancelWebsiteUpload();if(contextOwner==t)dismissContextMenu();if(imageOwner==t)cancelImageWork();if(sourceView!=null&&sourceView.owner==t)cancelSourceView();t.loading=false;t.clearConnection();t.error="Gecko-Tab beendet; bitte schließen";exitFullscreen(t,false);setRemembered(t,GeckoTabState.BLANK);if(active==t)refresh(false);}}
        });
        t.session.setPermissionDelegate(new GeckoSession.PermissionDelegate(){
            @Override public void onAndroidPermissionsRequest(GeckoSession s,String[] permissions,Callback callback){callback.reject();}
            @Override public GeckoResult<Integer> onContentPermissionRequest(GeckoSession s,ContentPermission permission){
                return GeckoResult.fromValue(ContentPermission.VALUE_DENY);
            }
            @Override public void onMediaPermissionRequest(GeckoSession s,String uri,MediaSource[] video,MediaSource[] audio,MediaCallback callback){callback.reject();}
        });
        t.session.setPromptDelegate(new GeckoSession.PromptDelegate(){
            @Override public GeckoResult<PromptResponse> onFilePrompt(GeckoSession s,FilePrompt prompt){
                return requestWebsiteFile(t,prompt);
            }
            @Override public GeckoResult<PromptResponse> onPopupPrompt(GeckoSession s,PopupPrompt prompt){
                if(!live(t)||active!=t||!foreground||popupDialog!=null||contextDialog!=null)
                    return GeckoResult.fromValue(prompt.confirm(AllowOrDeny.DENY));
                if(!canCreateTab()){tabLimitNotice();return GeckoResult.fromValue(prompt.confirm(AllowOrDeny.DENY));}
                if(prompt.targetUri!=null&&!prompt.targetUri.isEmpty()&&!NavigationPolicy.allowed(prompt.targetUri)){
                    offerHttpsUpgrade(t,prompt.targetUri,true,true);
                    return GeckoResult.fromValue(prompt.confirm(AllowOrDeny.DENY));
                }
                if(httpsUpgradeDialog!=null)return GeckoResult.fromValue(prompt.confirm(AllowOrDeny.DENY));
                if(fullscreen.owner()==t)exitFullscreen(t,true);
                GeckoResult<PromptResponse> result=new GeckoResult<>();
                final boolean[] done={false};
                java.util.function.Consumer<AllowOrDeny> finish=decision->{
                    if(done[0])return;done[0]=true;
                    if(!prompt.isComplete())result.complete(prompt.confirm(decision==AllowOrDeny.ALLOW&&live(t)&&active==t&&foreground&&canCreateTab()?AllowOrDeny.ALLOW:AllowOrDeny.DENY));
                    else result.complete(null);
                };
                AlertDialog dialog=new AlertDialog.Builder(GeckoTestActivity.this)
                        .setTitle("Neues Browserfenster?")
                        .setMessage(NavigationPolicy.displayHost(t.uri)+" möchte einen weiteren Tab öffnen. Nur bestätigen, wenn du dies erwartest.")
                        .setNegativeButton("Blockieren",(d,i)->finish.accept(AllowOrDeny.DENY))
                        .setPositiveButton("Öffnen",(d,i)->finish.accept(AllowOrDeny.ALLOW)).create();
                popupDialog=dialog;popupOwner=t;
                dialog.setOnDismissListener(d->{finish.accept(AllowOrDeny.DENY);if(popupDialog==dialog){popupDialog=null;popupOwner=null;}});
                prompt.setDelegate(new PromptInstanceDelegate(){@Override public void onPromptDismiss(BasePrompt p){dialog.dismiss();}});
                dialog.show();return result;
            }
        });
    }
    private void showTabs(){
        if(destroyed||!foreground||tabs.isEmpty())return;
        if(tabOverviewDialog!=null&&tabOverviewDialog.isShowing()){refreshTabOverview();return;}
        LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);list.setPadding(dp(12),dp(4),dp(12),dp(4));
        ScrollView scroll=new ScrollView(this);scroll.addView(list);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Tabs").setView(scroll).setNeutralButton("Alle Tabs schließen",(d,i)->confirmCloseAllTabs()).setNegativeButton("Schließen",null).create();
        tabOverviewDialog=dialog;tabOverviewRows=list;
        tabOverviewTabs=new ArrayList<>();tabOverviewLabels=new ArrayList<>();
        dialog.setOnDismissListener(d->{
            if(tabOverviewDialog==dialog){
                tabOverviewDialog=null;tabOverviewRows=null;
                tabOverviewTabs.clear();tabOverviewLabels.clear();
            }
        });
        // Dialog windows need their own screenshot protection in private mode.
        if(hasPrivateTabs()&&dialog.getWindow()!=null)dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        refreshTabOverview();
        dialog.show();
    }
    private void refreshTabOverview(){
        AlertDialog dialog=tabOverviewDialog;
        LinearLayout list=tabOverviewRows;
        if(destroyed||dialog==null||list==null)return;
        dialog.setTitle("Tabs · "+residentTabs()+"/"+GeckoTabState.MAX_RESIDENT+" Sitzungen");
        // Never remove protection from an already displayed dialog. The next
        // overview will inherit the current privacy state.
        if(hasPrivateTabs()&&dialog.getWindow()!=null)dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        List<Tab> current=new ArrayList<>(tabs);
        List<String> labels=new ArrayList<>();
        int index=0;
        for(Tab t:current){
            java.net.URI u=NavigationPolicy.https(t.uri);String label=u==null?(isHome(t)?"Startseite":"Lokale Seite"):u.getHost();
            labels.add((t==active?"● ":"")+(++index)+". "+(t.privateMode?isPrivateActive()?"PRIVAT · "+label:"Privater Tab":label+(t.pendingRestore!=null&&!t.session.isOpen()?" · geparkt":"")));
        }
        // Progress callbacks must not rebuild unchanged rows or steal scrolling.
        if(current.equals(tabOverviewTabs)&&labels.equals(tabOverviewLabels))return;
        tabOverviewTabs=current;tabOverviewLabels=labels;
        ScrollView scroll=list.getParent() instanceof ScrollView?(ScrollView)list.getParent():null;
        int scrollY=scroll==null?0:scroll.getScrollY();
        list.removeAllViews();
        if(!isPrivateActive())list.addView(homeText("Inaktiven normalen Tab lange drücken zum Parken. Maximal "+MAX_TABS+" Plätze.",12,MUTED,false));
        for(int i=0;i<current.size();i++){
            Tab t=current.get(i);
            LinearLayout row=row();Button open=button(labels.get(i),"Tab auswählen",()->{
                if(tabOverviewDialog!=dialog||!foreground||!live(t))return;
                if(t.pendingRestore!=null&&!t.session.isOpen()&&!GeckoTabState.canActivate(residentTabs(),true)){
                    toast("Acht Gecko-Sitzungen geöffnet. Bitte einen anderen Tab parken oder schließen.");return;
                }
                dialog.dismiss();select(t);
            });
            if(!t.privateMode)open.setOnLongClickListener(v->{
                if(tabOverviewDialog==dialog&&foreground&&live(t))confirmParkTab(t,dialog);
                return true;
            });
            if(t.privateMode)open.setTextColor(PRIVATE);
            open.setEllipsize(TextUtils.TruncateAt.END);open.setSingleLine(true);row.addView(open,new LinearLayout.LayoutParams(0,dp(52),1));
            addButton(row,button("×","Tab schließen",()->{
                if(tabOverviewDialog!=dialog||!foreground||!live(t))return;
                // Keep the overview itself open; close() retains the normal
                // session-selection, private-mode and last-tab rules.
                close(t);refreshTabOverview();
            }));
            list.addView(row,new LinearLayout.LayoutParams(-1,-2));
        }
        if(scroll!=null&&scrollY>0)scroll.post(()->{if(tabOverviewDialog==dialog)scroll.scrollTo(0,scrollY);});
    }
    private boolean parkEligible(Tab t,AlertDialog overview){
        if(!foreground||!live(t)||active==null||active.privateMode||tabOverviewDialog!=overview)return false;
        boolean hasChild=false;for(Tab other:tabs)if(other.opener==t){hasChild=true;break;}
        boolean verified=t.secure&&!t.loading&&t.error.isEmpty()
            &&NavigationPolicy.origin(t.uri).equals(t.securityOrigin);
        return GeckoTabState.canPark(t.uri,t!=active&&!t.privateMode&&t.opener==null&&!hasChild,
            t.session.isOpen()&&t.pendingRestore==null,verified||isHome(t),
            t.loading||!t.error.isEmpty()||!t.stagedUploads.isEmpty()||cacheOperationBusy());
    }
    private void confirmParkTab(Tab t,AlertDialog overview){
        if(!parkEligible(t,overview)){toast("Nur ruhende normale Tabs mit sicherer wiederherstellbarer Adresse können geparkt werden.");return;}
        if(parkDialog!=null)return;
        String page=t.uri;
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Tab parken?")
            .setMessage(NavigationPolicy.displayHost(page)+"\n\nDer Tab bleibt in der Liste, seine laufende Gecko-Sitzung wird geschlossen. Beim Antippen lädt nur die aktuelle Adresse neu. Seitenverlauf, Formulare, Scrollposition und laufende Anmeldungen können verloren gehen. Nicht parken, wenn du noch etwas auf dieser Seite eingibst.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Parken",(dialog,i)->{
                if(parkDialog!=dialog||!parkEligible(t,overview)||!page.equals(t.uri))return;
                parkTab(t,page);
            }).create();
        parkDialog=d;d.setOnDismissListener(ignored->{if(parkDialog==d)parkDialog=null;});
        d.show();
    }
    private void parkTab(Tab t,String page){
        int index=tabs.indexOf(t);if(index<0)return;
        // A new unopened session object, never reuse or serialize a live session.
        Tab parked=new Tab(null,desktop(t));parked.uri=page;parked.rememberedUri=page;parked.pendingRestore=page;
        try{configure(parked);}catch(RuntimeException e){toast("Tab konnte nicht vorbereitet werden.");return;}
        try{t.session.close();}
        catch(RuntimeException e){
            if(t.session.isOpen()){toast("Tab konnte nicht geparkt werden.");return;}
            // If the engine did close despite reporting a failure, retain the
            // confirmed address as a dormant tab rather than losing the entry.
        }
        if(t.session.isOpen()){toast("Tab konnte nicht geparkt werden.");return;}
        tabs.set(index,parked);if(lastNormal==t)lastNormal=parked;
        refresh(false);saveTabs();toast("Tab geparkt.");
    }
    private void dismissTabOverview(){if(parkDialog!=null)parkDialog.dismiss();if(tabOverviewDialog!=null)tabOverviewDialog.dismiss();}
    private void confirmCloseAllTabs(){
        if(downloads.activeCount()>0){toast("Bitte laufende Downloads beenden oder warten.");return;}
        new AlertDialog.Builder(this).setTitle("Alle Tabs schließen?").setMessage("Alle geöffneten Tabs werden geschlossen. Normale Website-Daten bleiben erhalten; private Sitzungen werden beendet.")
             .setNegativeButton("Abbrechen",null).setPositiveButton("Schließen",(d,i)->{
                if(downloads.activeCount()>0){toast("Bitte laufende Downloads beenden oder warten.");return;}
                cancelSourceView();cancelWebsiteUpload();dismissHttpsUpgrade();exitFullscreen(fullscreen.owner(),true);closeFind();if(downloadPrompt!=null)downloadPrompt.dismiss();if(popupDialog!=null)popupDialog.dismiss();
                if(web.getSession()!=null)web.releaseSession();
                for(Tab t:new ArrayList<>(tabs)) {tabs.remove(t);if(t.session.isOpen())t.session.close();eraseTabUploads(t);}
                active=null;lastNormal=null;saveTabs();newTab("about:blank",false);protectPrivateScreens();
            }).show();
    }
    private boolean menuOwnerCurrent(Tab owner){
        return foreground&&live(owner)&&active==owner;
    }
    private void menuAction(android.view.Menu menu,Tab owner,CharSequence title,boolean enabled,Runnable run){
        menu.add(title).setEnabled(enabled).setOnMenuItemClickListener(item->{
            if(menuOwnerCurrent(owner))run.run();
            return true;
        });
    }
    private void requestDownload(Tab owner,WebResponse response){
        if(sourceView!=null&&sourceView.owner==owner)cancelSourceView();
        if(response==null||response.body==null)return;
        if(contextOwner==owner)dismissContextMenu();
        if(owner.privateMode){
            downloads.discard(response.body);
            if(live(owner)&&active==owner)toast("Dateidownloads sind im privaten Testmodus deaktiviert.");
            return;
        }
        if(!live(owner)||active!=owner||!foreground||downloadPrompt!=null||uploadRequest!=null){
            downloads.discard(response.body);return;
        }
        if(imageFetchBusy)cancelImageWork();
        if(!GeckoDownloadPolicy.accepts(response.uri,response.isSecure,response.statusCode)){
            downloads.discard(response.body);toast("Download blockiert: keine vollständige sichere HTTPS-Antwort.");return;
        }
        if(!GeckoDownloads.supported()){
            downloads.discard(response.body);toast("Gecko-Testdownloads benötigen derzeit Android 10 oder neuer.");return;
        }
        long length=GeckoDownloadPolicy.contentLength(response.headers);
        if(!downloads.canStart()||length>GeckoDownloadPolicy.HARD_LIMIT){
            downloads.discard(response.body);toast("Download-Grenze erreicht. Maximal zwei gleichzeitig und 4 GB je Datei.");return;
        }
        String type=GeckoDownloadPolicy.header(response.headers,"Content-Type");
        String name=GeckoDownloadPolicy.fileName(response.uri,GeckoDownloadPolicy.header(response.headers,"Content-Disposition"),type);
        String mime=GeckoDownloadPolicy.mime(type,name);
        confirmDownload(owner,response,response.body,name,mime,length,GeckoDownloadPolicy.HARD_LIMIT,-1,null,null);
    }
    private void confirmDownload(Tab owner,WebResponse response,java.io.InputStream input,String name,String mime,long length,long limit,
                                 long imageTicket,String page,String base){
        boolean image=imageTicket>=0;
        if(downloadPrompt!=null||!live(owner)||active!=owner||!foreground||(image&&!imageCurrent(owner,page,base,imageTicket))){
            downloads.discard(input);if(image&&imageTicket==imageEpoch)cancelImageWork();return;
        }
        if(fullscreen.owner()==owner)exitFullscreen(owner,true);
        final boolean[] handed={false};
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(image?"Bild speichern?":"Download speichern?")
            .setMessage(name)
            .setNegativeButton("Abbrechen",null).setPositiveButton("Speichern",(d,i)->{
                if(!live(owner)||active!=owner||!foreground||(image&&!imageCurrent(owner,page,base,imageTicket)))return;
                try{
                    response.setReadTimeoutMillis(120_000); // finite stall allowance, not a second request
                    handed[0]=downloads.start(name,mime,length,input,limit,image?null:owner.session);
                }catch(RuntimeException ignored){}
                if(handed[0]){toast("Download gestartet · kann im Hintergrund weiterlaufen.");root.post(()->{if(!destroyed&&foreground)showDownloads();});}
                else toast("Download konnte nicht gestartet werden.");
            }).create();
        downloadPrompt=dialog;downloadPromptOwner=owner;imageDownloadPrompt=image;
        dialog.setOnDismissListener(d->{
            if(!handed[0])downloads.discard(input);
            if(downloadPrompt==dialog){
                downloadPrompt=null;downloadPromptOwner=null;imageDownloadPrompt=false;
                if(image&&imageTicket==imageEpoch){imageOwner=null;imageEpoch++;}
            }
        });
        dialog.show();
    }
    private void showDownloads(){
        if(destroyed||isPrivateActive())return;
        if(!GeckoDownloads.supported()){
            new AlertDialog.Builder(this).setTitle("Downloads").setMessage("Native Gecko-Downloads sind in diesem Test ab Android 10 verfügbar. Speicherwahl für ältere Android-Versionen folgt.").setPositiveButton("OK",null).show();return;
        }
        if(downloadListDialog!=null&&downloadListDialog.isShowing()){refreshDownloads();return;}
        downloadListView=new ListView(this);downloadAdapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new ArrayList<>());
        downloadListView.setAdapter(downloadAdapter);
        downloadListView.setOnItemClickListener((parent,view,position,id)->{
            if(position>=0&&position<displayedDownloads.size())showDownloadActions(displayedDownloads.get(position));
        });
        LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(LinearLayout.VERTICAL);wrap.setPadding(dp(8),dp(4),dp(8),0);
        wrap.addView(homeText("Android-Ordner Downloads · maximal 2 gleichzeitig",13,MUTED,false));
        wrap.addView(homeText("Bestätigte Downloads laufen mit Android-Dienst weiter",13,MUTED,false));
        wrap.addView(button("Liste leeren","Nur fertige und beendete Download-Einträge entfernen",this::confirmClearDownloads),new LinearLayout.LayoutParams(-1,dp(48)));
        if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            wrap.addView(button("Download-Benachrichtigungen erlauben","Optionale Download-Benachrichtigungen",()->{
                if(!foreground||isPrivateActive())return;
                if(downloadListDialog!=null)downloadListDialog.dismiss();
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},735);
            }),new LinearLayout.LayoutParams(-1,dp(48)));
        }
        android.app.NotificationManager nm=getSystemService(android.app.NotificationManager.class);
        if(nm!=null&&(!nm.areNotificationsEnabled()||GeckoDownloadService.notificationsBlocked(nm))){
            wrap.addView(button("Benachrichtigungseinstellungen","Android-Einstellungen für Download-Fortschritt",()->{
                if(!foreground||isPrivateActive())return;
                try{startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()));}
                catch(RuntimeException e){toast("Bitte in Android App-Info → Benachrichtigungen erlauben.");}
            }),new LinearLayout.LayoutParams(-1,dp(48)));
        }
        downloadSearch=dialogInput("","Dateiname suchen");downloadSearch.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(160)});downloadSearch.setTextColor(FG);downloadSearch.setHintTextColor(MUTED);
        wrap.addView(downloadSearch,new LinearLayout.LayoutParams(-1,dp(48)));
        downloadFilter=new Spinner(this);ArrayAdapter<String> filters=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,GeckoLocalSearch.DOWNLOAD_FILTERS);
        filters.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);downloadFilter.setAdapter(filters);
        wrap.addView(downloadFilter,new LinearLayout.LayoutParams(-1,dp(48)));
        downloadSearch.addTextChangedListener(localSearchWatcher(this::refreshDownloads));
        downloadFilter.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            @Override public void onItemSelected(AdapterView<?> parent,View view,int position,long id){refreshDownloads();}
            @Override public void onNothingSelected(AdapterView<?> parent){}
        });
        wrap.addView(downloadListView,new LinearLayout.LayoutParams(-1,Math.min(dp(420),Math.max(dp(180),root.getHeight()/2))));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Downloads").setView(wrap)
            .setNegativeButton("Schließen",null).create();
        downloadListDialog=dialog;downloadRates.clear();displayedDownloadLabels=new ArrayList<>();displayedDownloads=new ArrayList<>();
        dialog.setOnDismissListener(d->{
            downloadUi.removeCallbacks(downloadTick);
            if(downloadListDialog==dialog){downloadRates.clear();downloadListDialog=null;downloadListView=null;downloadAdapter=null;downloadSearch=null;downloadFilter=null;displayedDownloads=new ArrayList<>();displayedDownloadLabels=new ArrayList<>();}
        });
        dialog.show();if(dialog.getWindow()!=null)dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);refreshDownloads();
    }
    private void confirmClearDownloads(){
        if(!foreground||isPrivateActive()||downloadListDialog==null)return;
        new AlertDialog.Builder(this).setTitle("Download-Liste leeren?")
            .setMessage("Fertige, abgebrochene und fehlgeschlagene Einträge werden entfernt. Gespeicherte Dateien und laufende Downloads bleiben erhalten.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Liste leeren",(dialog,i)->{
                if(!foreground||isPrivateActive())return;
                int removed=downloads.clearFinished();refreshDownloads();toast(removed+" Einträge entfernt · Dateien bleiben erhalten.");
            }).show();
    }
    private void refreshDownloads(){
        downloadUi.removeCallbacks(downloadTick);
        if(destroyed||!foreground||downloadListDialog==null||!downloadListDialog.isShowing()||downloadAdapter==null||downloadListView==null)return;
        if(isPrivateActive()){downloadListDialog.dismiss();return;}
        String query=downloadSearch==null?"":downloadSearch.getText().toString();
        int filter=downloadFilter==null?0:downloadFilter.getSelectedItemPosition();
        List<GeckoDownloads.Job> all=downloads.snapshot(),now=new ArrayList<>();List<String> labels=new ArrayList<>();
        long time=android.os.SystemClock.elapsedRealtime();
        downloadRates.keySet().removeIf(job->!all.contains(job)||job.state.get()!=GeckoDownloads.State.RUNNING);
        for(GeckoDownloads.Job job:all){
            GeckoDownloads.State state=job.state.get();
            String extra="";
            if(state==GeckoDownloads.State.RUNNING){
                GeckoDownloadRate sample=downloadRates.get(job);
                if(sample==null){sample=new GeckoDownloadRate();downloadRates.put(job,sample);}
                extra=sample.observe(time,job.bytes,job.total);
            }
            if(GeckoLocalSearch.downloadMatches(query,filter,job.name,job.mime,job.state.get().name())){
                now.add(job);String label=job.label();
                if(job.state.get()==GeckoDownloads.State.RUNNING&&!extra.isEmpty())label+="\n"+extra;
                labels.add(label);
            }
        }
        if(labels.isEmpty())labels.add(all.isEmpty()?"Noch keine Downloads.":"Keine passenden Downloads.");
        if(!labels.equals(displayedDownloadLabels)){
            int first=downloadListView.getFirstVisiblePosition();View top=downloadListView.getChildAt(0);int offset=top==null?0:top.getTop();
            downloadAdapter.setNotifyOnChange(false);downloadAdapter.clear();downloadAdapter.addAll(labels);downloadAdapter.notifyDataSetChanged();
            downloadListView.setSelectionFromTop(Math.min(first,Math.max(0,labels.size()-1)),offset);
            displayedDownloadLabels=labels;
        }
        displayedDownloads=now;downloadUi.postDelayed(downloadTick,1000);
    }
    private void showDownloadActions(GeckoDownloads.Job job){
        if(isPrivateActive()||!foreground||!downloads.snapshot().contains(job))return;
        GeckoDownloads.State state=job.state.get();
        if(state==GeckoDownloads.State.RUNNING){
            new AlertDialog.Builder(this).setTitle(job.name).setMessage(job.label()+"\n\nAbbrechen beendet den Download und verwirft nur dessen unvollständige Kopie. Kein manuelles Fortsetzen in dieser Testversion.")
                .setNegativeButton("Weiterladen",null).setPositiveButton("Abbrechen",(d,i)->{downloads.cancel(job);refreshDownloads();}).show();
        }else if(state==GeckoDownloads.State.SAVING){
            toast("Datei wird gerade fertig gespeichert.");
        }else if(state==GeckoDownloads.State.COMPLETE){
            new AlertDialog.Builder(this).setTitle(job.name).setItems(new String[]{GeckoDownloadPolicy.isApk(job.name,job.mime)?"APK installieren":"Öffnen","Aus Liste entfernen (Datei behalten)"},(d,i)->{
                if(i==0)openDownload(job);else {downloads.remove(job);refreshDownloads();}
            }).setNegativeButton("Schließen",null).show();
        }else{
            if(job.lifetime.outstanding()){toast("Der Download wird gerade aufgeräumt.");return;}
            new AlertDialog.Builder(this).setTitle(job.name).setMessage(job.label()+"\nDatei bei Bedarf erneut über die Webseite herunterladen.")
                .setNegativeButton("Schließen",null).setPositiveButton("Aus Liste entfernen",(d,i)->{downloads.remove(job);refreshDownloads();}).show();
        }
    }
    private void openDownload(GeckoDownloads.Job job){
        if(!foreground||isPrivateActive()||!downloads.listedComplete(job)){toast("Datei nicht verfügbar.");return;}
        boolean apk=GeckoDownloadPolicy.isApk(job.name,job.mime);
        try{
            if(apk){
                if(!downloads.apkReady(job)){
                    toast("APK nicht vollständig verfügbar. Prüfe den Ordner Downloads.");return;
                }
                if(!getPackageManager().canRequestPackageInstalls()){
                    new AlertDialog.Builder(this).setTitle("APK installieren")
                        .setMessage("Android erlaubt Rocky Gecko noch nicht, App-Installationen anzufragen. Installiere nur APKs aus vertrauenswürdigen Quellen. Du kannst Gecko in den Android-Einstellungen freigeben. Danach bitte die APK erneut antippen; es wird nichts automatisch installiert.")
                        .setNegativeButton("Abbrechen",null).setPositiveButton("Android-Einstellungen",(d,i)->{
                            if(!foreground||isPrivateActive()||!downloads.listedComplete(job))return;
                            try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                android.net.Uri.parse("package:"+getPackageName())));}
                            catch(RuntimeException e){toast("Einstellung nicht verfügbar. Bitte APK im Dateimanager öffnen.");}
                        }).show();
                    return;
                }
            }
            // One explicit user tap, one read-only grant for this exact completed file.
            // Android's package installer owns all package verification and confirmation.
            Intent open=new Intent(Intent.ACTION_VIEW).setDataAndType(job.uri,apk?GeckoDownloadPolicy.APK_MIME:job.mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            open.setClipData(android.content.ClipData.newRawUri("Download",job.uri));
            startActivity(open);
        }catch(RuntimeException e){
            toast(apk?"Paketinstaller nicht verfügbar. Bitte APK im Dateimanager öffnen.":"Datei nicht verfügbar oder keine passende App. Prüfe den Ordner Downloads.");
        }
    }
    private void showMenu(View anchor){
        dismissSuggestions();Tab t=active;
        if(!menuOwnerCurrent(t))return;
        boolean opened=t.session.isOpen(),privateMode=t.privateMode;
        PopupMenu m=new PopupMenu(this,anchor);
        android.view.Menu main=m.getMenu();
        if(!privateMode){
            menuAction(main,t,"Lesezeichen",true,()->showBookmarks(""));
            menuAction(main,t,"Verlauf",true,this::showHistory);
            menuAction(main,t,"Downloads",true,this::showDownloads);
        }
        if(privateMode)menuAction(main,t,"Normaler Tab",true,()->newTab("about:blank",false));
        else menuAction(main,t,"Privates Fenster",true,this::openPrivateTab);
        if(hasPrivateTabs())menuAction(main,t,"Private Tabs schließen",true,this::confirmClosePrivateTabs);

        boolean notices=opened&&(NavigationPolicy.https(t.uri)!=null||!t.error.isEmpty());
        // Warnings stay quickly accessible; normal connection details live in
        // Seitenaktionen and are also available by long-press on the menu button.
        if(notices&&websiteWarningIcon)menuAction(main,t,websiteMessagesTitle(true),true,this::showConnectionInfo);
        android.view.SubMenu pageActions=main.addSubMenu("Seitenaktionen");
        menuAction(pageActions,t,"Adresse eingeben / suchen",true,this::focusAddress);
        menuAction(pageActions,t,"Zurück",opened&&t.back,()->historyPage(false));
        menuAction(pageActions,t,"Vorwärts",opened&&t.forward,()->historyPage(true));
        boolean wasLoading=t.loading;
        menuAction(pageActions,t,opened&&wasLoading?"Stopp":"Neu laden",opened,()->{
            if(t.loading==wasLoading)reloadPage();else toast("Ladezustand geändert. Bitte Menü erneut öffnen.");
        });
        String bookmark=opened&&!privateMode?GeckoListPolicy.bookmarkUri(t.uri):null;
        boolean saved=bookmark!=null&&lists.find(bookmark)!=null;
        if(!privateMode)menuAction(pageActions,t,saved?"★ Lesezeichen bearbeiten":"☆ Lesezeichen speichern",opened&&bookmark!=null&&!t.loading&&t.secure,this::bookmarkPage);
        if(opened&&GeckoDownloads.supported()&&GeckoImageSavePolicy.directImage(t.uri,privateMode)
                &&contextValid(t,t.uri,t.uri,true)){
            String imagePage=t.uri;
            menuAction(pageActions,t,"Bild speichern",true,()->beginImageSave(t,imagePage,imagePage,imagePage));
        }
        boolean page=opened&&!t.loading&&t.error.isEmpty()&&NavigationPolicy.https(t.uri)!=null;
        menuAction(pageActions,t,"Desktop-Modus: "+(opened&&desktop(t)?"EIN":"AUS"),page||(opened&&isHome(t)),this::toggleDesktop);
        menuAction(pageActions,t,"Seitensuche",page,this::showFind);
        if(!privateMode)menuAction(pageActions,t,"HTML-Quelltext (öffentlich)",sourceEligible(t),()->confirmSourceView(t));
        if(!privateMode)menuAction(pageActions,t,"Adresse teilen",page&&PageToolsPolicy.shareable(t.uri,t.secure)!=null,this::sharePage);
        menuAction(pageActions,t,"Webseitenansicht: Leiste ausblenden",opened&&NavigationPolicy.https(t.uri)!=null,this::hideToolbar);
        menuAction(pageActions,t,websiteMessagesTitle(notices&&websiteWarningIcon),notices,this::showConnectionInfo);
        // Keep About reachable in private mode, without exposing normal settings.
        if(privateMode)menuAction(main,t,"Über Rocky Gecko",true,this::showAbout);
        else menuAction(main,t,"Einstellungen",true,this::showSettings);
        m.show();
    }
    private void showSettings(){
        Tab owner=active;if(!menuOwnerCurrent(owner)||owner.privateMode)return;
        List<String> labels=new ArrayList<>();List<Runnable> actions=new ArrayList<>();
        labels.add("Startseite: "+(GeckoTabState.BLANK.equals(homepage)?"Rocky":NavigationPolicy.displayHost(homepage)));actions.add(()->showHomepageSettings(owner));
        labels.add("Suchmaschine: "+searchEngine.label);actions.add(this::showSearchProviders);
        labels.add("Verlauf speichern: "+(lists.historyEnabled()?"EIN":"AUS"));actions.add(this::historySettings);
        labels.add("Letzte Tabs merken: "+(restoreTabsEnabled?"EIN":"AUS"));actions.add(this::restoreTabsSettings);
        labels.add("Runterziehen zum Aktualisieren: "+(pullRefreshEnabled?"EIN":"AUS"));actions.add(()->{
            pullRefreshEnabled=!pullRefreshEnabled;browserSettings.edit().putBoolean("pull-refresh",pullRefreshEnabled).apply();
            web.cancelPull();toast("Runterziehen: "+(pullRefreshEnabled?"EIN":"AUS"));
        });
        labels.add("Browserdaten");actions.add(this::showBrowserData);
        labels.add("Google Passwortmanager");actions.add(()->{
            if(owner.session.isOpen())navigate("https://passwords.google.com/");
            else toast("Bitte zuerst einen Browser-Tab öffnen.");
        });
        labels.add("Über Rocky Gecko");actions.add(this::showAbout);
        new AlertDialog.Builder(this).setTitle("Browser-Einstellungen")
            .setItems(labels.toArray(new String[0]),(dialog,i)->{
                if(menuOwnerCurrent(owner)&&!owner.privateMode&&i>=0&&i<actions.size())actions.get(i).run();
            }).setNegativeButton("Schließen",null).show();
    }
    private void showHomepageSettings(Tab owner){
        if(!menuOwnerCurrent(owner)||owner.privateMode)return;
        LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(LinearLayout.VERTICAL);wrap.setPadding(dp(16),dp(8),dp(16),dp(8));
        TextView tip=homeText("Eigene HTTPS-Startseite beim normalen Start ohne wiederhergestellte Tabs, Home-Taste und neue normale + Tabs. Private Tabs starten immer lokal. Leeres Feld verwendet die Rocky-Startseite.",14,MUTED,false);
        tip.setGravity(Gravity.START);wrap.addView(tip);
        EditText input=dialogInput(GeckoTabState.BLANK.equals(homepage)?"":homepage,"https://www.example.org");
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(2048)});
        wrap.addView(input,new LinearLayout.LayoutParams(-1,dp(52)));
        String candidate=owner.secure&&!owner.loading&&owner.error.isEmpty()&&NavigationPolicy.origin(owner.uri).equals(owner.securityOrigin)?GeckoHomePolicy.parse(owner.uri):null;
        if(candidate!=null&&!GeckoTabState.BLANK.equals(candidate))wrap.addView(button("Aktuelle Seite übernehmen","Aktuelle bestätigte Adresse übernehmen",()->{
            if(menuOwnerCurrent(owner)&&!owner.privateMode)input.setText(candidate);
        }));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Startseite").setView(wrap)
            .setNegativeButton("Abbrechen",null).setNeutralButton("Rocky-Startseite",(d,i)->{if(menuOwnerCurrent(owner)&&!owner.privateMode)setHomepage(GeckoTabState.BLANK);})
            .setPositiveButton("Speichern",null).create();
        dialog.show();dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(!menuOwnerCurrent(owner)||owner.privateMode){dialog.dismiss();return;}
            String next=GeckoHomePolicy.parse(input.getText().toString());
            if(next==null){input.setError("Gültige HTTPS-Adresse ohne Anmelde-/Suchparameter eingeben.");return;}
            setHomepage(next);dialog.dismiss();
        });
    }
    private void setHomepage(String uri){
        homepage=GeckoHomePolicy.forTab(uri,false);
        browserSettings.edit().putString("homepage",homepage).apply();
        toast("Startseite gespeichert. Gilt ab dem nächsten Home-Aufruf oder neuen Tab.");
    }
    private EditText dialogInput(String value,String hint){
        EditText e=new EditText(this);e.setSingleLine(true);e.setText(value);e.setHint(hint);e.setSelectAllOnFocus(true);
        e.setSaveEnabled(false);e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        e.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);return e;
    }
    private void bookmarkPage(){
        if(isPrivateActive())return;
        Tab t=active;String uri=t==null?null:GeckoListPolicy.bookmarkUri(t.uri);
        if(uri==null||t.loading||!t.secure||!NavigationPolicy.origin(t.uri).equals(t.securityOrigin)){
            toast("Nur bestätigte HTTPS-Adressen ohne Anmeldeparameter können gespeichert werden.");return;
        }
        GeckoLists.Entry prior=lists.find(uri);editBookmark(uri,prior,prior==null?"":prior.folder,false);
    }
    private void editBookmark(String uri,GeckoLists.Entry prior,String folder,boolean returnToList){
        if(GeckoListPolicy.bookmarkUri(uri)==null)return;
        List<String> folders=lists.folders();folders.sort(String.CASE_INSENSITIVE_ORDER);folders.add(0,"");
        final String[] selected={folders.contains(folder)?folder:""};
        String name=GeckoBookmarkLabel.display(prior==null?(active!=null&&uri.equals(active.uri)?active.title:null):prior.title,uri);
        EditText title=dialogInput(name,"Name");
        LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(LinearLayout.VERTICAL);wrap.setPadding(dp(16),dp(4),dp(16),dp(6));
        wrap.addView(title,new LinearLayout.LayoutParams(-1,-2));
        Button folderButton=button("Ordner: "+(selected[0].isEmpty()?"Lesezeichen":selected[0]),"Zielordner auswählen",()->{});
        folderButton.setOnClickListener(v->{
            String[] labels=new String[folders.size()];for(int i=0;i<folders.size();i++)labels[i]=folders.get(i).isEmpty()?"Lesezeichen (Hauptordner)":folders.get(i);
            new AlertDialog.Builder(this).setTitle("Ordner auswählen").setItems(labels,(d,i)->{
                selected[0]=folders.get(i);folderButton.setText("Ordner: "+labels[i]);
            }).setNegativeButton("Abbrechen",null).show();
        });
        wrap.addView(folderButton,new LinearLayout.LayoutParams(-1,-2));
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(prior==null?"Lesezeichen speichern":"Lesezeichen bearbeiten").setView(wrap)
            .setNegativeButton("Abbrechen",(d,i)->{if(returnToList)showBookmarks(folder);}).setPositiveButton("Speichern",null);
        if(prior!=null)builder.setNeutralButton("Entfernen",(d,i)->{
            new AlertDialog.Builder(this).setTitle("Lesezeichen entfernen?").setNegativeButton("Abbrechen",(d2,i2)->{if(returnToList)showBookmarks(folder);})
                .setPositiveButton("Entfernen",(d2,i2)->{lists.remove(uri);toast("Lesezeichen entfernt.");if(returnToList)showBookmarks(folder);}).show();
        });
        AlertDialog dialog=builder.create();dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(!lists.save(uri,title.getText().toString(),selected[0])){title.setError("Liste voll oder ungültiger Ordner.");return;}
            dialog.dismiss();toast("Lesezeichen gespeichert.");if(returnToList)showBookmarks(selected[0]);
        });
    }
    private void addFolderDialog(String folder){
        EditText input=dialogInput("","Ordnername");LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(16),dp(4),dp(16),dp(4));wrap.addView(input,new LinearLayout.LayoutParams(-1,-2));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Neuer Ordner").setView(wrap)
            .setNegativeButton("Abbrechen",(d,i)->showBookmarks(folder)).setPositiveButton("Anlegen",null).create();
        dialog.show();dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(!lists.addFolder(folder,input.getText().toString())){input.setError("Name ungültig, vorhanden oder Ordnergrenze erreicht.");return;}
            dialog.dismiss();showBookmarks(folder);
        });
    }
    private LinearLayout bookmarkChip(String name,boolean folder,Runnable open){
        LinearLayout chip=row();chip.setPadding(dp(10),0,dp(10),0);chip.setBackground(buttonBg());
        chip.setMinimumHeight(dp(folder?56:48));chip.setFocusable(true);chip.setClickable(true);
        chip.setContentDescription((folder?"Ordner öffnen: ":"Lesezeichen öffnen: ")+name);
        ImageView icon=new ImageView(this);icon.setImageResource(folder?R.drawable.gecko_bookmark_folder:R.drawable.gecko_bookmark_link);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams iconParams=new LinearLayout.LayoutParams(dp(folder?25:20),dp(folder?25:20));iconParams.rightMargin=dp(8);chip.addView(icon,iconParams);
        TextView label=new TextView(this);label.setText(name);label.setTextColor(FG);label.setTextSize(folder?17:15);
        label.setGravity(Gravity.CENTER_VERTICAL);label.setSingleLine(true);label.setEllipsize(TextUtils.TruncateAt.END);
        if(folder){label.setTypeface(Typeface.DEFAULT,Typeface.BOLD);chip.addView(label,new LinearLayout.LayoutParams(0,-1,1));
            TextView arrow=homeText("›",24,BLUE,false);chip.addView(arrow,new LinearLayout.LayoutParams(dp(20),-1));}
        else {label.setMaxWidth(Math.max(dp(72),Math.min(dp(280),root.getWidth()-dp(180))));
            chip.addView(label,new LinearLayout.LayoutParams(-2,-1));}
        chip.setOnClickListener(v->open.run());return chip;
    }
    private void showBookmarks(String folder){
        if(isPrivateActive()||!foreground)return;
        Tab owner=active;if(!menuOwnerCurrent(owner))return;
        if(!lists.folderExists(folder))folder="";final String current=folder;
        LinearLayout rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);rows.setPadding(dp(12),dp(4),dp(12),dp(10));
        ScrollView scroll=new ScrollView(this);scroll.addView(rows);scroll.setFillViewport(false);
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(current.isEmpty()?"Lesezeichen":GeckoListPolicy.leaf(current))
            .setView(scroll).setNeutralButton("Ordner anlegen",(d,i)->addFolderDialog(current))
            .setNegativeButton("Schließen",null);
        if(current.isEmpty())builder.setPositiveButton("Import / Export",(d,i)->{if(menuOwnerCurrent(owner)&&!owner.privateMode)showBookmarkTransfer(owner);});
        else if(lists.canDeleteFolder(current))builder.setPositiveButton("Löschen",(d,i)->{
            new AlertDialog.Builder(this).setTitle("Leeren Ordner löschen?")
                .setNegativeButton("Abbrechen",(d2,i2)->showBookmarks(current))
                .setPositiveButton("Löschen",(d2,i2)->{lists.deleteFolder(current);showBookmarks(GeckoListPolicy.parent(current));}).show();
        });
        AlertDialog dialog=builder.create();
        if(current.isEmpty())rows.addView(button("Lesezeichen suchen","Alle Lesezeichen durchsuchen",()->{if(menuOwnerCurrent(owner)&&!owner.privateMode){dialog.dismiss();showBookmarkSearch(owner);}}));
        if(!current.isEmpty()){
            TextView parent=homeText("‹  Übergeordneter Ordner",15,BLUE,false);parent.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
            parent.setPadding(dp(8),0,dp(8),0);parent.setFocusable(true);parent.setOnClickListener(v->{dialog.dismiss();showBookmarks(GeckoListPolicy.parent(current));});
            rows.addView(parent,new LinearLayout.LayoutParams(-1,dp(48)));
        }
        List<String> children=GeckoListPolicy.children(current,lists.folders());
        for(String child:children){
            LinearLayout chip=bookmarkChip(GeckoListPolicy.leaf(child),true,()->{dialog.dismiss();showBookmarks(child);});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(56));lp.bottomMargin=dp(8);rows.addView(chip,lp);
        }
        List<GeckoLists.Entry> entries=lists.at(current);
        if(entries.isEmpty()&&children.isEmpty()){
            TextView empty=homeText("Noch keine Lesezeichen",14,MUTED,false);
            rows.addView(empty,new LinearLayout.LayoutParams(-1,dp(48)));
        }
        if(!entries.isEmpty()&&!children.isEmpty()){
            TextView section=homeText("Lesezeichen",13,MUTED,false);section.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            section.setPadding(dp(6),0,0,0);rows.addView(section,new LinearLayout.LayoutParams(-1,dp(32)));
        }
        for(GeckoLists.Entry e:entries){
            String name=GeckoBookmarkLabel.display(e.title,e.url);
            LinearLayout line=row();
            FrameLayout holder=new FrameLayout(this);
            LinearLayout chip=bookmarkChip(name,false,()->{dialog.dismiss();navigate(e.url);});
            holder.addView(chip,new FrameLayout.LayoutParams(-2,dp(48),Gravity.START|Gravity.CENTER_VERTICAL));
            line.addView(holder,new LinearLayout.LayoutParams(0,dp(48),1));
            Button more=compactButton("⋮","Lesezeichen bearbeiten: "+name,()->{dialog.dismiss();editBookmark(e.url,e,current,true);});
            more.setBackgroundColor(Color.TRANSPARENT);line.addView(more,new LinearLayout.LayoutParams(dp(48),dp(48)));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(50));lp.topMargin=dp(3);rows.addView(line,lp);
        }
        dialog.show();
        if(dialog.getWindow()!=null){GradientDrawable bg=new GradientDrawable();bg.setColor(PANEL);bg.setCornerRadius(dp(12));dialog.getWindow().setBackgroundDrawable(bg);}
        for(int which:new int[]{AlertDialog.BUTTON_NEUTRAL,AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_POSITIVE}){
            Button action=dialog.getButton(which);if(action!=null)action.setTextColor(BLUE);
        }
    }
    private void dismissLocalSearch(){if(localSearchDialog!=null)localSearchDialog.dismiss();}
    private void showLocalSearch(AlertDialog dialog){
        dismissLocalSearch();localSearchDialog=dialog;
        if(hasPrivateTabs()&&dialog.getWindow()!=null)dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        dialog.setOnDismissListener(d->{if(localSearchDialog==dialog)localSearchDialog=null;});
        dialog.show();if(dialog.getWindow()!=null)dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
    }
    private android.text.TextWatcher localSearchWatcher(Runnable update){
        return new android.text.TextWatcher(){
            @Override public void beforeTextChanged(CharSequence value,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence value,int start,int before,int count){}
            @Override public void afterTextChanged(android.text.Editable value){update.run();}
        };
    }
    private void showBookmarkSearch(Tab owner){
        if(!menuOwnerCurrent(owner)||owner.privateMode)return;
        LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(LinearLayout.VERTICAL);wrap.setPadding(dp(12),dp(4),dp(12),dp(8));
        EditText query=dialogInput("","Name, Webseite oder Ordner suchen");query.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(160)});wrap.addView(query,new LinearLayout.LayoutParams(-1,dp(50)));
        ListView list=new ListView(this);wrap.addView(list,new LinearLayout.LayoutParams(-1,Math.min(dp(420),Math.max(dp(180),root.getHeight()/2))));
        List<GeckoLists.Entry> visible=new ArrayList<>();ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new ArrayList<>());list.setAdapter(adapter);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Lesezeichen suchen").setView(wrap)
            .setNeutralButton("Ordner",(d,i)->{if(menuOwnerCurrent(owner)&&!owner.privateMode)showBookmarks("");}).setNegativeButton("Schließen",null).create();
        Runnable refresh=()->{
            visible.clear();List<String> labels=new ArrayList<>();String q=query.getText().toString();
            for(GeckoLists.Entry e:lists.allBookmarks())if(GeckoLocalSearch.matches(q,e.title,GeckoListPolicy.hostLabel(e.url),e.folder)){
                visible.add(e);labels.add(GeckoBookmarkLabel.display(e.title,e.url)+(e.folder.isEmpty()?"":" · "+e.folder));
            }
            if(labels.isEmpty())labels.add("Keine passenden Lesezeichen.");adapter.clear();adapter.addAll(labels);
        };
        query.addTextChangedListener(localSearchWatcher(refresh));
        list.setOnItemClickListener((parent,view,position,id)->{
            if(!menuOwnerCurrent(owner)||owner.privateMode||position<0||position>=visible.size())return;
            GeckoLists.Entry e=visible.get(position);if(lists.find(e.url)==null)return;dialog.dismiss();navigate(e.url);
        });
        showLocalSearch(dialog);refresh.run();
    }
    private void showBookmarkTransfer(Tab owner){
        if(!menuOwnerCurrent(owner)||owner.privateMode)return;
        new AlertDialog.Builder(this).setTitle("Lesezeichen – Import / Export")
            .setItems(new String[]{"HTML-Import","HTML-Export"},(d,i)->{
                if(!menuOwnerCurrent(owner)||owner.privateMode)return;
                if(i==0)pickBookmarkImport();else confirmBookmarkExport(owner);
            }).setNegativeButton("Schließen",null).show();
    }
    private void confirmBookmarkExport(Tab owner){
        if(!menuOwnerCurrent(owner)||owner.privateMode||bookmarkImportBusy||bookmarkExportOwner!=null)return;
        new AlertDialog.Builder(this).setTitle("Lesezeichen als HTML exportieren?")
            .setMessage("Exportiert deine normalen Lesezeichen und Ordner als browserkompatible HTML-Datei. Sie kann private Lesezeichennamen oder Adressen enthalten. Wähle einen vertrauenswürdigen, möglichst lokalen Speicherort. Verlauf, Cookies und Zugangsdaten sind nicht Bestandteil des Exports.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Datei auswählen",(d,i)->{
                if(!menuOwnerCurrent(owner)||owner.privateMode||bookmarkExportOwner!=null||bookmarkImportBusy)return;
                try{
                    bookmarkExportBytes=lists.exportBookmarks();bookmarkExportOwner=owner;
                    Intent save=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/html")
                        .putExtra(Intent.EXTRA_TITLE,"Rocky-Gecko-Lesezeichen.html").putExtra(Intent.EXTRA_LOCAL_ONLY,true).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                    startActivityForResult(save,BOOKMARK_EXPORT_REQUEST);
                }catch(Exception e){clearBookmarkExport();toast("Export nicht möglich: Dateiauswahl oder Größenlimit.");}
            }).show();
    }
    private void clearBookmarkExport(){bookmarkExportOwner=null;bookmarkExportBytes=null;bookmarkExportUri=null;bookmarkExportWriting=false;}
    private void processBookmarkExport(){
        if(bookmarkExportUri==null||bookmarkExportWriting||!foreground)return;
        Tab owner=bookmarkExportOwner;byte[] data=bookmarkExportBytes;android.net.Uri uri=bookmarkExportUri;
        if(!menuOwnerCurrent(owner)||owner.privateMode||data==null){clearBookmarkExport();return;}
        bookmarkExportWriting=true;
        try{bookmarkImportWorker.submit(()->{
            try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                if(out==null)throw new java.io.IOException("No output");out.write(data);out.flush();
            }catch(Exception e){runOnUiThread(()->finishBookmarkExport(owner,false));return;}
            runOnUiThread(()->finishBookmarkExport(owner,true));
        });}catch(java.util.concurrent.RejectedExecutionException e){clearBookmarkExport();toast("Export nicht verfügbar.");}
    }
    private void finishBookmarkExport(Tab owner,boolean success){
        if(bookmarkExportOwner!=owner)return;clearBookmarkExport();
        if(!destroyed&&foreground&&!isPrivateActive())toast(success?"Lesezeichen exportiert.":"Export fehlgeschlagen; Datei kann unvollständig sein.");
    }
    private java.io.File uploadCache(){return new java.io.File(getCacheDir(),"rocky-gecko-upload-v1");}
    private long uploadAvailable(){
        long used=0;for(Tab t:tabs)for(GeckoUploadFiles.Staged f:t.stagedUploads)used+=f.bytes;
        return Math.max(0,GeckoUploadFiles.TOTAL_LIMIT-used);
    }
    private int uploadCount(){int n=0;for(Tab t:tabs)n+=t.stagedUploads.size();return n;}
    private void eraseTabUploads(Tab t){for(GeckoUploadFiles.Staged f:t.stagedUploads)GeckoUploadFiles.erase(f);t.stagedUploads.clear();}
    private boolean uploadOwnerCurrent(FileUpload r){
        Tab t=r.owner;
        return uploadRequest==r&&!r.cancelled&&!r.prompt.isComplete()&&menuOwnerCurrent(t)&&!t.privateMode
            &&t.session.isOpen()&&!t.loading&&t.error.isEmpty()&&t.secure&&!siteDataClearing
            &&java.util.Objects.equals(r.page,t.uri)&&NavigationPolicy.https(t.uri)!=null
            &&NavigationPolicy.origin(t.uri).equals(t.securityOrigin);
    }
    private void cancelWebsiteUpload(){
        FileUpload r=uploadRequest;uploadRequest=null;
        if(r!=null){r.cancelled=true;if(!r.prompt.isComplete())r.result.complete(r.prompt.dismiss());else r.result.complete(null);}
        AlertDialog d=uploadDialog;uploadDialog=null;if(d!=null)d.dismiss();
    }
    private GeckoResult<GeckoSession.PromptDelegate.PromptResponse> requestWebsiteFile(Tab owner,GeckoSession.PromptDelegate.FilePrompt prompt){
        boolean busy=sourceView!=null||uploadRequest!=null||uploadWorkerBusy||popupDialog!=null||downloadPrompt!=null||downloadListDialog!=null||contextDialog!=null
            ||bookmarkImportBusy||bookmarkExportOwner!=null||httpsUpgradeDialog!=null||dataDialog!=null||imageFetchBusy||siteDataClearing||fullscreen.owner()!=null;
        boolean tls=owner.secure&&NavigationPolicy.https(owner.uri)!=null&&NavigationPolicy.origin(owner.uri).equals(owner.securityOrigin);
        if(!GeckoUploadFiles.canOffer(menuOwnerCurrent(owner),!owner.privateMode,tls,!owner.loading&&owner.error.isEmpty(),
                prompt.type==GeckoSession.PromptDelegate.FilePrompt.Type.SINGLE,busy)
                ||!GeckoUploadFiles.fits(-1,uploadAvailable(),uploadCount()))return GeckoResult.fromValue(prompt.dismiss());
        FileUpload r=new FileUpload(owner,prompt);uploadRequest=r;
        prompt.setDelegate(new GeckoSession.PromptDelegate.PromptInstanceDelegate(){
            @Override public void onPromptDismiss(GeckoSession.PromptDelegate.BasePrompt p){if(uploadRequest==r)cancelWebsiteUpload();}
        });
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Datei für Webseite auswählen?")
            .setMessage("Geöffnete Website: "+NavigationPolicy.displayHost(owner.uri)+"\n\nWähle genau eine Datei bis 32 MiB. Nach der Auswahl kann die Website oder ein eingebettetes Formular diese Datei verwenden und an ihren Server senden. Rocky öffnet weder Kamera noch Ordner automatisch.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Datei auswählen",(d,i)->{
                if(!uploadOwnerCurrent(r)){cancelWebsiteUpload();return;}
                try{
                    String[] types=GeckoUploadFiles.mimeTypes(prompt.mimeTypes);
                    Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType(types.length==1?types[0]:"*/*").putExtra(Intent.EXTRA_LOCAL_ONLY,true).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    if(types.length>1)pick.putExtra(Intent.EXTRA_MIME_TYPES,types);
                    r.picking=true;startActivityForResult(pick,WEBSITE_FILE_REQUEST);
                }catch(RuntimeException e){cancelWebsiteUpload();toast("Dateiauswahl nicht verfügbar.");}
            }).create();
        uploadDialog=dialog;dialog.setOnDismissListener(d->{if(uploadDialog==dialog)uploadDialog=null;if(uploadRequest==r&&!r.picking)cancelWebsiteUpload();});
        dialog.show();return r.result;
    }
    private void resumeWebsiteFile(){
        FileUpload r=uploadRequest;
        if(r==null||r.selected==null||r.picking||r.reviewing||r.copying||!foreground)return;
        if(!uploadOwnerCurrent(r)){cancelWebsiteUpload();return;}
        r.reviewing=true;uploadWorkerBusy=true;
        try{uploadWorker.submit(()->{
            String name=null;long size=-1;
            try(android.database.Cursor c=getContentResolver().query(r.selected,new String[]{android.provider.OpenableColumns.DISPLAY_NAME,android.provider.OpenableColumns.SIZE},null,null,null)){
                if(c!=null&&c.moveToFirst()){int n=c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME),s=c.getColumnIndex(android.provider.OpenableColumns.SIZE);
                    if(n>=0)name=GeckoDownloadPolicy.safeName(c.getString(n));if(s>=0&&!c.isNull(s))size=c.getLong(s);}
            }catch(Exception ignored){}
            final String display=name;final long length=size;
            runOnUiThread(()->{
                uploadWorkerBusy=false;
                if(uploadRequest!=r)return;
                if(!uploadOwnerCurrent(r)||display==null||!GeckoUploadFiles.fits(length,uploadAvailable(),uploadCount())){
                    cancelWebsiteUpload();toast("Datei nicht verfügbar oder Größenlimit erreicht.");return;
                }
                reviewWebsiteFile(r,display,length);
            });
        });}catch(java.util.concurrent.RejectedExecutionException e){uploadWorkerBusy=false;cancelWebsiteUpload();}
    }
    private void reviewWebsiteFile(FileUpload r,String name,long size){
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Datei an Webseite übergeben?")
            .setMessage(name+" · "+GeckoDownloadPolicy.bytes(size)+"\n\nGeöffnete Website: "+NavigationPolicy.displayHost(r.page)+"\nDie Webseite entscheidet, ob und wohin sie die ausgewählte Datei sendet.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Datei übergeben",(d,i)->copyWebsiteFile(r,name,size)).create();
        uploadDialog=dialog;dialog.setOnDismissListener(d->{if(uploadDialog==dialog)uploadDialog=null;if(uploadRequest==r&&!r.copying)cancelWebsiteUpload();});dialog.show();
    }
    private void copyWebsiteFile(FileUpload r,String name,long size){
        long available=uploadAvailable();
        if(!uploadOwnerCurrent(r)||uploadWorkerBusy||!GeckoUploadFiles.fits(size,available,uploadCount())){cancelWebsiteUpload();return;}
        r.copying=true;uploadWorkerBusy=true;
        try{uploadWorker.submit(()->{
            GeckoUploadFiles.Staged staged=null;
            try(java.io.InputStream in=getContentResolver().openInputStream(r.selected)){
                staged=GeckoUploadFiles.copy(uploadCache(),name,size,available,in,()->r.cancelled);
            }catch(Exception e){GeckoUploadFiles.erase(staged);staged=null;}
            final GeckoUploadFiles.Staged file=staged;
            runOnUiThread(()->{
                uploadWorkerBusy=false;
                if(!uploadOwnerCurrent(r)||file==null){GeckoUploadFiles.erase(file);if(uploadRequest==r){cancelWebsiteUpload();toast("Datei konnte nicht übergeben werden.");}return;}
                try{
                    // FilePrompt accepts a direct file path. URI never leaves this
                    // native Gecko API or an app-private, bounded temporary copy.
                    GeckoSession.PromptDelegate.PromptResponse response=r.prompt.confirm(getApplicationContext(),android.net.Uri.fromFile(file.file));
                    r.owner.stagedUploads.add(file);uploadRequest=null;r.result.complete(response);
                    toast("Datei ausgewählt.");
                }catch(RuntimeException e){GeckoUploadFiles.erase(file);if(uploadRequest==r)cancelWebsiteUpload();toast("Datei konnte nicht übergeben werden.");}
            });
        });}catch(java.util.concurrent.RejectedExecutionException e){uploadWorkerBusy=false;cancelWebsiteUpload();}
    }
    private void pickBookmarkImport(){
        if(isPrivateActive()||!foreground||active==null||bookmarkImportBusy||bookmarkExportOwner!=null||uploadRequest!=null){toast("Import momentan nicht verfügbar.");return;}
        bookmarkImportOwner=active;bookmarkImportBusy=true;
        try{
            Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(pick,BOOKMARK_IMPORT_REQUEST);
        }catch(RuntimeException e){clearBookmarkImport();toast("Dateiauswahl nicht verfügbar.");}
    }
    private boolean importOwnerValid(){
        return bookmarkImportBusy&&!destroyed&&foreground&&bookmarkImportOwner!=null
            &&active==bookmarkImportOwner&&live(bookmarkImportOwner)&&!isPrivateActive()&&fullscreen.owner()==null;
    }
    private void clearBookmarkImport(){bookmarkImportBusy=false;bookmarkImportOwner=null;}
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==SOURCE_EXPORT_REQUEST){
            SourceView r=sourceView;if(r==null||!r.exportPicking)return;
            r.exportPicking=false;
            android.net.Uri uri=resultCode==RESULT_OK&&data!=null?data.getData():null;
            if(uri==null||!"content".equals(uri.getScheme())||uri.getQuery()!=null||uri.getFragment()!=null
                    ||!android.provider.DocumentsContract.isDocumentUri(this,uri)||android.provider.DocumentsContract.isTreeUri(uri)
                    ||checkUriPermission(uri,android.os.Process.myPid(),android.os.Process.myUid(),Intent.FLAG_GRANT_WRITE_URI_PERMISSION)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
                cancelSourceView();if(foreground&&resultCode==RESULT_OK)toast("Kein beschreibbares einzelnes Dokument gewählt.");return;
            }
            r.exportUri=uri;processSourceExport();return;
        }
        if(requestCode==WEBSITE_FILE_REQUEST){
            if(uploadRequest==null||!uploadRequest.picking)return;
            FileUpload request=uploadRequest;request.picking=false;
            android.net.Uri uri=resultCode==RESULT_OK&&data!=null?data.getData():null;
            if(uri==null||!"content".equals(uri.getScheme())||!android.provider.DocumentsContract.isDocumentUri(this,uri)||android.provider.DocumentsContract.isTreeUri(uri)){cancelWebsiteUpload();return;}
            request.selected=uri;resumeWebsiteFile();return;
        }
        if(requestCode==BOOKMARK_EXPORT_REQUEST){
            if(bookmarkExportOwner==null)return;
            android.net.Uri uri=resultCode==RESULT_OK&&data!=null?data.getData():null;
            if(uri==null||!"content".equals(uri.getScheme())||!android.provider.DocumentsContract.isDocumentUri(this,uri)){clearBookmarkExport();return;}
            bookmarkExportUri=uri;processBookmarkExport();return;
        }
        if(requestCode!=BOOKMARK_IMPORT_REQUEST||!bookmarkImportBusy)return;
        android.net.Uri uri=resultCode==RESULT_OK&&data!=null?data.getData():null;
        if(uri==null||!"content".equals(uri.getScheme())){clearBookmarkImport();return;}
        Tab owner=bookmarkImportOwner;
        try{
            bookmarkImportWorker.submit(()->{
                try(java.io.InputStream in=getContentResolver().openInputStream(uri)){
                    GeckoBookmarkImport.Parsed parsed=GeckoBookmarkImport.read(in);
                    runOnUiThread(()->{
                        if(bookmarkImportOwner!=owner||!importOwnerValid()){if(bookmarkImportOwner==owner)clearBookmarkImport();return;}
                        previewBookmarkImport(parsed);
                    });
                }catch(Exception e){runOnUiThread(()->{
                    if(bookmarkImportOwner==owner){clearBookmarkImport();if(!destroyed&&foreground&&!isPrivateActive())toast("Ungültiger UTF-8-HTML-Export oder Importlimit erreicht. Nichts verändert.");}
                });}
            });
        }catch(java.util.concurrent.RejectedExecutionException e){clearBookmarkImport();toast("Import momentan nicht verfügbar.");}
    }
    private void previewBookmarkImport(GeckoBookmarkImport.Parsed parsed){
        GeckoBookmarkImport.Merge plan;
        try{plan=lists.previewImport(parsed);}catch(IllegalArgumentException ex){
            clearBookmarkImport();toast("Lesezeichen- oder Ordnergrenze erreicht. Nichts verändert.");return;
        }
        String message="Neue Lesezeichen: "+plan.links.size()+"\nNeue Ordner: "+plan.folders.size()
            +"\nBereits vorhanden oder doppelt: "+plan.duplicates
            +"\nNicht importierbare Adressen: "+plan.excluded
            +"\n\nVorhandene Lesezeichen und Ordner bleiben erhalten. Nur gefilterte HTTPS-Adressen; keine Seite wird automatisch geöffnet.";
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle("HTML-Lesezeichenimport")
            .setMessage(message).setNegativeButton(plan.hasChanges()?"Abbrechen":"Schließen",null);
        if(plan.hasChanges())builder.setPositiveButton("Importieren",(d,i)->{
            if(!importOwnerValid()||!lists.applyImport(parsed,plan)){toast("Import nicht übernommen. Bitte erneut versuchen.");return;}
            toast(plan.links.size()+" Lesezeichen und "+plan.folders.size()+" Ordner importiert.");
            showBookmarks("");
        });
        AlertDialog dialog=builder.create();bookmarkImportDialog=dialog;
        dialog.setOnDismissListener(d->{if(bookmarkImportDialog==dialog){bookmarkImportDialog=null;clearBookmarkImport();}});
        dialog.show();
    }
    private void historySettings(){
        boolean on=lists.historyEnabled();
        new AlertDialog.Builder(this).setTitle("Verlauf speichern")
            .setMessage(on?"Neue Besuche und lokale Adressvorschläge ausschalten? Bereits gespeicherte Webseiten bleiben bis zum Löschen erhalten.":"Nur bestätigte HTTPS-Webseiten-Herkünfte werden lokal gespeichert, ohne Pfade, Titel, Suchbegriffe, Anmeldeparameter oder Login-Domains. Keine Online-Vorschläge.")
            .setNegativeButton("Abbrechen",null).setPositiveButton(on?"Ausschalten":"Einschalten",(d,i)->{lists.setHistoryEnabled(!on);dismissSuggestions();toast(on?"Verlauf AUS":"Verlauf EIN");}).show();
    }
    private boolean dataOwnerValid(Tab owner){
        return foreground&&!destroyed&&owner!=null&&live(owner)&&active==owner&&!owner.privateMode;
    }
    private void dismissDataDialog(){if(dataDialog!=null)dataDialog.dismiss();}
    private void showDataDialog(AlertDialog dialog){
        dismissDataDialog();if(web!=null)web.cancelPull();dataDialog=dialog;
        dialog.setOnDismissListener(d->{if(dataDialog==dialog)dataDialog=null;});
        dialog.show();
    }
    private void showBrowserData(){
        Tab owner=active;if(!dataOwnerValid(owner))return;
        dismissSuggestions();
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Browserdaten")
            .setItems(new String[]{"Zwischenspeicher (Cache) löschen"+(cacheClearing?" · läuft …":""),
                "Lokalen Verlauf löschen ("+lists.history().size()+")","Cookies löschen (alle Websites)","Website-Speicher löschen (alle Websites)"},(d,i)->{
                if(!dataOwnerValid(owner))return;
                if(i==0)confirmClearCache(owner);else if(i==1)confirmClearHistory();else if(i==2)confirmSiteData(owner,true);else if(i==3)confirmSiteData(owner,false);
            }).setNegativeButton("Schließen",null).create();
        showDataDialog(dialog);
    }
    private boolean cacheOperationBusy(){
        if(sourceView!=null||cacheClearing||siteDataClearing||httpsUpgradeDialog!=null||imageFetchBusy||downloadPrompt!=null||downloadListDialog!=null||
                bookmarkImportBusy||bookmarkExportOwner!=null||uploadRequest!=null||uploadWorkerBusy||popupDialog!=null||contextDialog!=null||fullscreen.owner()!=null)return true;
        for(Tab t:tabs)if(t.loading)return true;
        return downloads.activeCount()>0;
    }
    private void confirmClearCache(Tab owner){
        if(!dataOwnerValid(owner))return;
        if(!GeckoDataPolicy.canClearCache(runtime!=null,true,hasPrivateTabs(),cacheOperationBusy())){
            toast(hasPrivateTabs()?"Bitte zuerst private Tabs schließen.":"Bitte laufende Seiten und Downloads beenden oder warten.");return;
        }
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Cache löschen?")
            .setMessage("Gecko löscht nur den Netzwerk- und Bildcache aller Webseiten. Cookies, Anmeldungen, Website-Speicher, Lesezeichen, Downloads, Verlauf und Tabs bleiben erhalten. Geöffnete Webseiten können den Cache erneut füllen.")
            .setNegativeButton("Abbrechen",null)
            .setPositiveButton("Cache löschen",(d,i)->clearCache(owner)).create();
        showDataDialog(dialog);
    }
    private void clearCache(Tab owner){
        if(!GeckoDataPolicy.canClearCache(runtime!=null,dataOwnerValid(owner),hasPrivateTabs(),cacheOperationBusy())){
            toast("Cache momentan nicht verfügbar. Bitte später erneut versuchen.");return;
        }
        cacheClearing=true;final long ticket=++cacheClearEpoch;
        toast("Cache wird gelöscht …");
        try{
            runtime.getStorageController().clearData(GeckoDataPolicy.cacheFlags()).accept(
                ignored->finishClearCache(ticket,true),error->finishClearCache(ticket,false));
        }catch(RuntimeException e){finishClearCache(ticket,false);}
    }
    private void finishClearCache(long ticket,boolean success){
        runOnUiThread(()->{
            if(ticket!=cacheClearEpoch||!cacheClearing)return;
            cacheClearing=false;
            if(!destroyed&&foreground)toast(success?"Cache gelöscht.":"Cache konnte nicht vollständig gelöscht werden.");
        });
    }
    private boolean canClearSiteData(Tab owner){
        return GeckoDataPolicy.canClearSiteData(runtime!=null,dataOwnerValid(owner),hasPrivateTabs(),cacheOperationBusy(),
            tabs.size()==1&&active==owner&&isHome(owner));
    }
    private void confirmSiteData(Tab owner,boolean cookies){
        if(!canClearSiteData(owner)){
            toast("Bitte zuerst alle Tabs schließen, zur lokalen Rocky-Startseite wechseln und laufende Downloads beenden.");return;
        }
        String title=cookies?"Cookies aller Websites löschen?":"Website-Speicher aller Websites löschen?";
        String detail=cookies?"Gecko löscht die Cookies aller Websites. Du kannst dadurch bei vielen Diensten abgemeldet werden.":"Gecko löscht den lokalen Website-Speicher (z. B. LocalStorage und IndexedDB) aller Websites. Website-Einstellungen, Offline-Inhalte oder Anmeldesitzungen können verloren gehen.";
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(title)
            .setMessage(detail+"\n\nLesezeichen, lokaler Verlauf und heruntergeladene Dateien werden nicht gezielt gelöscht. Es wird keine Website automatisch neu geöffnet. Diese Aktion ist nicht rückgängig zu machen.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Endgültig löschen",(d,i)->clearSiteData(owner,cookies)).create();
        showDataDialog(dialog);
    }
    private void clearSiteData(Tab owner,boolean cookies){
        if(!canClearSiteData(owner)){toast("Browserdaten momentan nicht verfügbar.");return;}
        siteDataClearing=true;siteDataOutcome=null;final long ticket=++siteDataEpoch;
        dismissConnectionInfo();dismissTabOverview();dismissLocalSearch();closeFind();dismissSuggestions();dismissContextMenu();
        if(web.getSession()!=null)web.releaseSession();
        tabs.remove(owner);active=null;lastNormal=null;
        try{
            if(owner.session.isOpen())owner.session.close();eraseTabUploads(owner);
        }catch(RuntimeException error){
            // Do not request clearing if the last session could not be closed.
            if(owner.session.isOpen()){tabs.add(owner);active=null;siteDataClearing=false;select(owner);toast("Letzter Tab konnte nicht geschlossen werden. Nichts gelöscht.");return;}
            siteDataClearing=false;newTab("about:blank",false);toast("Löschvorgang nicht gestartet.");return;
        }
        saveTabs();beginSiteDataWait();
        try{
            runtime.getStorageController().clearData(cookies?GeckoDataPolicy.cookieFlags():GeckoDataPolicy.domStorageFlags()).accept(
                ignored->finishSiteData(ticket,true,cookies),error->finishSiteData(ticket,false,cookies));
        }catch(RuntimeException e){finishSiteData(ticket,false,cookies);}
    }
    private void beginSiteDataWait(){
        waitingForSiteData=true;showToolbar();root.requestFocus();
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
        for(View control:new View[]{homeButton,address,newButton,count,menuButton})control.setEnabled(false);
        setAddressText("");count.setText("0");home.setVisibility(View.GONE);web.setVisibility(View.INVISIBLE);
        status.setVisibility(View.VISIBLE);status.setTextColor(MUTED);status.setText("Browserdaten werden gelöscht …");
        progress.setVisibility(View.GONE);updateWebsiteWarning(false);
        if(foreground)refreshSiteDataWait();
    }
    private void refreshSiteDataWait(){
        siteDataUi.removeCallbacks(siteDataTick);
        if(destroyed||!foreground||!waitingForSiteData)return;
        if(siteDataClearing){siteDataUi.postDelayed(siteDataTick,300);return;}
        waitingForSiteData=false;
        for(View control:new View[]{homeButton,address,newButton,count,menuButton})control.setEnabled(true);
        // Opening a configured network home here could immediately recreate deleted data.
        if(tabs.isEmpty()&&runtime!=null)newTab("about:blank",false);
        if(siteDataOutcome!=null){toast(siteDataOutcome);siteDataOutcome=null;}
    }
    private void finishSiteData(long ticket,boolean success,boolean cookies){
        runOnUiThread(()->{
            if(!siteDataClearing||ticket!=siteDataEpoch)return;
            siteDataClearing=false;
            siteDataOutcome=success?(cookies?"Cookies gelöscht.":"Website-Speicher gelöscht."):"Browserdaten konnten nicht vollständig gelöscht werden.";
            refreshSiteDataWait();
        });
    }
    private void confirmClearHistory(){
        Tab owner=active;if(!dataOwnerValid(owner))return;
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Lokalen Verlauf löschen?")
            .setMessage("Nur gespeicherte Webseiten und daraus erzeugte Adressvorschläge werden entfernt. Lesezeichen, Cookies, Website-Daten, Downloads und offene Tabs (einschließlich Zurück/Vorwärts) bleiben unverändert. Ist der Verlauf eingeschaltet, werden neue Besuche weiterhin gespeichert.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Löschen",(d,i)->{
                if(!dataOwnerValid(owner))return;
                lists.clearHistory();dismissSuggestions();toast("Lokaler Verlauf gelöscht.");
            }).create();
        showDataDialog(dialog);
    }
    private void showHistory(){
        Tab owner=active;if(!menuOwnerCurrent(owner)||owner.privateMode)return;
        LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(LinearLayout.VERTICAL);wrap.setPadding(dp(12),dp(4),dp(12),dp(8));
        EditText query=dialogInput("","Webseite suchen");query.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(160)});wrap.addView(query,new LinearLayout.LayoutParams(-1,dp(50)));
        LinearLayout rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll=new ScrollView(this);scroll.addView(rows);wrap.addView(scroll,new LinearLayout.LayoutParams(-1,Math.min(dp(420),Math.max(dp(180),root.getHeight()/2))));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Verlauf · Webseiten").setView(wrap)
            .setNeutralButton("Verlauf löschen",(d,i)->{if(menuOwnerCurrent(owner)&&!owner.privateMode)confirmClearHistory();}).setNegativeButton("Schließen",null).create();
        Runnable refresh=()->{
            rows.removeAllViews();
            if(!lists.historyEnabled())rows.addView(button("Verlauf ist AUS · einstellen","Verlauf einstellen",()->{
                if(menuOwnerCurrent(owner)&&!owner.privateMode){dialog.dismiss();historySettings();}
            }));
            List<String> items=lists.history();int count=0;
            for(String origin:items)if(GeckoLocalSearch.matches(query.getText().toString(),GeckoListPolicy.hostLabel(origin))){
                count++;rows.addView(button(GeckoListPolicy.hostLabel(origin),"Webseite aus Verlauf öffnen",()->{
                    if(menuOwnerCurrent(owner)&&!owner.privateMode&&lists.history().contains(origin)){dialog.dismiss();navigate(origin);}
                }));
            }
            if(count==0)rows.addView(homeText(items.isEmpty()?"Noch kein Verlauf":"Keine passenden Webseiten",14,MUTED,false));
        };
        query.addTextChangedListener(localSearchWatcher(refresh));showLocalSearch(dialog);refresh.run();
    }
    private void showAbout(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16),dp(6),dp(16),dp(16));content.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.addView(content,new ScrollView.LayoutParams(-1,-2));
        ImageView team=new ImageView(this);
        boolean teamLoaded=false;
        // An immutable bundled asset keeps its exact approved bytes and path;
        // no resource-path shortening or network retrieval.
        try(java.io.InputStream stream=getAssets().open("gecko_team_high_five.webp")){
            android.graphics.Bitmap artwork=android.graphics.BitmapFactory.decodeStream(stream);
            if(artwork!=null){team.setImageBitmap(artwork);teamLoaded=true;}
        }catch(java.io.IOException|RuntimeException ignored){}
        if(!teamLoaded)team.setImageResource(R.drawable.gecko_mascot);
        team.setAdjustViewBounds(true);team.setMaxHeight(dp(330));team.setScaleType(ImageView.ScaleType.FIT_CENTER);
        team.setContentDescription(teamLoaded?"André hält Robo-Rocky und Robo-Gecko auf der Hand beim High Five":"Rocky Gecko – Maskottchen");
        content.addView(team,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout.LayoutParams titleParams=new LinearLayout.LayoutParams(-1,-2);titleParams.topMargin=dp(12);
        content.addView(homeText("ROCKY GECKO",24,BLUE,true),titleParams);
        String version="TEST";
        try{android.content.pm.PackageInfo info=getPackageManager().getPackageInfo(getPackageName(),0);
            if(info.versionName!=null)version=info.versionName;}
        catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
        content.addView(homeText("Version "+version+" · Gecko 162.0.2",14,MUTED,false));
        content.addView(homeText("André · Robo-Rocky · Robo-Gecko",15,FG,true));
        TextView info=new TextView(this);info.setTextColor(FG);info.setTextSize(14);info.setPadding(0,dp(14),0,dp(8));
        info.setText("Separat installierbarer ARM64-Testbrowser. Nur HTTPS.\n\nGoogle-Anmeldung bei Uptodown und Zugriff auf den offiziellen Google Passwortmanager am Gerät bestätigt. Kein eigener Passwortspeicher oder Passwortimport.\n\nEigener Rocky-Code: GPL-3.0-only. Gecko: MPL 2.0 und Drittanbieter-Lizenzen. Entwicklerbild mit Freigabe von André; separate Bildrechte.");
        content.addView(info,new LinearLayout.LayoutParams(-1,-2));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Über Rocky Gecko").setView(scroll)
            .setNeutralButton("Buildinfo",(d,i)->navigate("about:buildconfig"))
            .setNegativeButton("Lizenzen",(d,i)->navigate("about:license"))
            .setPositiveButton("Schließen",null).create();
        Button source=button("Rocky Gecko – Quellcode","Rocky Gecko Quellcode öffnen",()->{
            dialog.dismiss();navigate("https://github.com/music4ever2026-collab/Rocky-Speed-Browser/tree/development/gecko-test");
        });addHomeControl(content,source,dp(48));
        Button engine=button("Gecko – Quellcode (MPL 2.0)","Exakten Mozilla-Quellstand öffnen",()->{
            dialog.dismiss();navigate("https://github.com/mozilla-firefox/firefox/commit/240969af5975604545e2a230c17bcb3868808f45");
        });addHomeControl(content,engine,dp(48));
        dialog.show();
        if(dialog.getWindow()!=null){GradientDrawable bg=new GradientDrawable();bg.setColor(PANEL);bg.setCornerRadius(dp(12));dialog.getWindow().setBackgroundDrawable(bg);}
        for(int which:new int[]{AlertDialog.BUTTON_NEUTRAL,AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_POSITIVE}){
            Button action=dialog.getButton(which);if(action!=null)action.setTextColor(BLUE);
        }
    }
    @Override protected void onResume(){super.onResume();foreground=true;if(siteDataClearing||waitingForSiteData){if(!waitingForSiteData)beginSiteDataWait();else refreshSiteDataWait();return;}if(active!=null)attachSelected(active);if(downloadListDialog!=null)refreshDownloads();processBookmarkExport();processSourceExport();resumeWebsiteFile();}
    @Override protected void onPause(){saveTabs();foreground=false;downloadRates.clear();if(sourceView==null||!sourceView.exportPicking)cancelSourceView();if(uploadRequest!=null&&!uploadRequest.picking)cancelWebsiteUpload();siteDataUi.removeCallbacks(siteDataTick);dismissLocalSearch();dismissConnectionInfo();dismissTabOverview();dismissHttpsUpgrade();dismissDataDialog();cancelImageWork();dismissContextMenu();if(web!=null)web.cancelPull();if(bookmarkImportDialog!=null)bookmarkImportDialog.dismiss();exitFullscreen(fullscreen.owner(),true);downloadUi.removeCallbacks(downloadTick);if(downloadPrompt!=null)downloadPrompt.dismiss();closeFind();dismissSuggestions();if(popupDialog!=null)popupDialog.dismiss();if(active!=null&&active.session.isOpen()&&!downloads.ownsSession(active.session))active.session.setActive(false);super.onPause();}
    @Override public void onBackPressed(){
        if(fullscreen.owner()!=null){exitFullscreen(fullscreen.owner(),true);return;}
        if(suggestions!=null&&suggestions.getVisibility()==View.VISIBLE){dismissSuggestions();return;}
        if(findOwner!=null){closeFind();return;}
        if(toolbarHidden){showToolbar();return;}
        if(active!=null&&active.back){active.session.goBack();return;}
        if(active!=null&&(active.opener!=null||active.privateMode)){close(active);return;}
        super.onBackPressed();
    }
    @Override protected void onDestroy(){
        downloadRates.clear();cancelSourceView();sourceUi.removeCallbacksAndMessages(null);sourceWorker.shutdownNow();cancelWebsiteUpload();uploadWorker.shutdownNow();siteDataUi.removeCallbacks(siteDataTick);saveTabs();dismissLocalSearch();dismissConnectionInfo();dismissTabOverview();dismissHttpsUpgrade();dismissDataDialog();cancelImageWork();imageProbeWorker.shutdownNow();dismissContextMenu();exitFullscreen(fullscreen.owner(),true);closeFind();destroyed=true;if(web!=null)web.cancelPull();if(bookmarkImportDialog!=null)bookmarkImportDialog.dismiss();clearBookmarkImport();clearBookmarkExport();bookmarkImportWorker.shutdownNow();downloadUi.removeCallbacks(downloadTick);if(downloadPrompt!=null)downloadPrompt.dismiss();if(downloadListDialog!=null)downloadListDialog.dismiss();/* Confirmed transfers belong to the process-local service, not this Activity. */if(popupDialog!=null)popupDialog.dismiss();
        if(web!=null&&web.getSession()!=null)web.releaseSession();
        for(Tab t:new ArrayList<>(tabs)){
            // GeckoView owns visibility; an explicitly confirmed stream keeps only its detached session until cleanup.
            if(t.session.isOpen()&&!downloads.retireSession(t.session))t.session.close();eraseTabUploads(t);
        }
        tabs.clear();active=null;lastNormal=null;super.onDestroy();
    }
}
