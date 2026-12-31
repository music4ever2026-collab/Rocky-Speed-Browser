package de.firetvstick2k2.rockyspeedbrowser.gecko;

import android.app.Activity;
import android.app.AlertDialog;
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
            FG=0xffeef6ff, MUTED=0xffa4bad0, WARN=0xffffc45d;
    private static final int MAX_TABS=8;
    private static GeckoRuntime runtime;
    private final List<Tab> tabs=new ArrayList<>();
    private Tab active;
    private GeckoView web;
    private LinearLayout root,chrome;
    private ScrollView home;
    private EditText address,homeSearch;
    private Button homeProvider,homeSearchButton;
    private SearchEngine searchEngine=SearchEngine.GOOGLE;
    private TextView status;
    private Button count,back,forward,reload;
    private ProgressBar progress;
    private boolean destroyed,foreground;
    private AlertDialog popupDialog;
    private Tab popupOwner;
    private static final class Tab {
        final GeckoSession session;
        final Tab opener;
        String uri="about:blank", title="Neuer Tab", securityOrigin="", error="";
        boolean back,forward,loading,secure;
        int progress;
        Tab(Tab parent) {
            opener=parent;
            session=new GeckoSession(new GeckoSessionSettings.Builder()
                    .suspendMediaWhenInactive(true).build());
        }
    }

    @Override public void onCreate(Bundle ignored) {
        super.onCreate(ignored);
        searchEngine=SearchEngine.fromId(getSharedPreferences("gecko-browser-settings",MODE_PRIVATE).getString("search-engine","GOOGLE"));
        buildUi();
        try {
            if(runtime==null) {
                GeckoRuntimeSettings settings=new GeckoRuntimeSettings.Builder()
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
            newTab();
        } catch (RuntimeException | LinkageError e) {
            status.setTextColor(WARN);
            status.setText("Gecko konnte nicht gestartet werden. Test-App schließen.");
        }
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
    private void addToolbarButton(LinearLayout row,Button b){
        // Equal shares: text/button minimums must never consume the address field.
        b.setMinWidth(0);b.setMinimumWidth(0);b.setSingleLine(true);b.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1);
        if(row.getChildCount()>0)lp.setMargins(dp(4),0,0,0);
        row.addView(b,lp);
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
        chrome=new LinearLayout(this);chrome.setOrientation(LinearLayout.VERTICAL);chrome.setPadding(dp(5),dp(4),dp(5),dp(3));
        TextView heading=new TextView(this);heading.setText("ROCKY GECKO · TEST");heading.setTextColor(WARN);heading.setTextSize(15);heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);chrome.addView(heading);
        // The address bar occupies its own full-width row even on narrow screens.
        address=new EditText(this);address.setSingleLine(true);address.setSaveEnabled(false);
        address.setSelectAllOnFocus(true);address.setContentDescription("Webadresse eingeben");
        address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        address.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        address.setTextColor(FG);address.setHintTextColor(MUTED);address.setHint("HTTPS-Adresse");
        address.setTextSize(16);address.setPadding(dp(8),0,dp(8),0);address.setBackground(buttonBg());
        address.setOnFocusChangeListener((v,focused)->{
            if(active==null)return;
            if(focused){address.setText("about:blank".equals(active.uri)?"":active.uri);address.selectAll();}
            else address.setText(NavigationPolicy.visibleAddress(active.uri));
        });
        address.setOnEditorActionListener((v,action,event)->{
            if(action==EditorInfo.IME_ACTION_GO){submit();return true;}return false;
        });
        LinearLayout.LayoutParams addressParams=new LinearLayout.LayoutParams(-1,dp(48));
        addressParams.setMargins(0,dp(4),0,dp(4));chrome.addView(address,addressParams);
        LinearLayout main=row();
        addToolbarButton(main,button("⌂","Startseite",()->navigate("about:blank")));
        addToolbarButton(main,button("↵","Adresse öffnen",this::submit));
        addToolbarButton(main,button("+","Neuer Tab",this::newTab));
        count=button("0","Tabs",this::showTabs);addToolbarButton(main,count);
        chrome.addView(main,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout nav=row();
        back=button("◀","Zurück",()->{if(active!=null&&active.back)active.session.goBack();});
        forward=button("▶","Vorwärts",()->{if(active!=null&&active.forward)active.session.goForward();});
        reload=button("↻","Neu laden oder stoppen",()->{
            Tab t=active;if(t==null||!t.session.isOpen())return;
            if(t.loading){t.session.stop();t.loading=false;t.error="Angehalten";refresh(false);}
            else {t.error="";t.secure=false;t.session.reload();refresh(false);}
        });
        addToolbarButton(nav,back);addToolbarButton(nav,forward);addToolbarButton(nav,reload);
        addToolbarButton(nav,button("☰","Menü",this::showMenu));
        LinearLayout.LayoutParams navParams=new LinearLayout.LayoutParams(-1,-2);navParams.topMargin=dp(4);chrome.addView(nav,navParams);
        status=new TextView(this);status.setTextSize(14);status.setTextColor(MUTED);status.setPadding(dp(4),dp(4),dp(4),dp(4));
        status.setMaxLines(3);chrome.addView(status);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);
        chrome.addView(progress,new LinearLayout.LayoutParams(-1,dp(4)));root.addView(chrome);
        web=new GeckoView(this);web.setAutofillEnabled(false);
        web.setSaveEnabled(false);web.setSaveFromParentEnabled(false);
        FrameLayout content=new FrameLayout(this);
        content.addView(web,new FrameLayout.LayoutParams(-1,-1));
        home=buildHome();home.setVisibility(View.GONE);content.addView(home,new FrameLayout.LayoutParams(-1,-1));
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
        page.setGravity(Gravity.CENTER_HORIZONTAL);page.setPadding(dp(20),dp(12),dp(20),dp(20));scroll.addView(page,new ScrollView.LayoutParams(-1,-2));
        ImageView mascot=new ImageView(this);mascot.setImageResource(R.drawable.gecko_mascot);
        mascot.setScaleType(ImageView.ScaleType.FIT_CENTER);mascot.setContentDescription("Rocky Gecko – blaues Roboter-Maskottchen");
        page.addView(mascot,new LinearLayout.LayoutParams(dp(190),dp(190)));
        page.addView(homeText("ROCKY GECKO",26,BLUE,true));
        page.addView(homeText("Dein unabhängiger Browser · Gecko TEST",14,MUTED,false));
        homeSearch=new EditText(this);homeSearch.setSingleLine(true);homeSearch.setSaveEnabled(false);
        homeSearch.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        homeSearch.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_NORMAL);
        homeSearch.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        homeSearch.setTextSize(16);homeSearch.setTextColor(FG);homeSearch.setHintTextColor(MUTED);
        homeSearch.setPadding(dp(12),0,dp(12),0);homeSearch.setBackground(buttonBg());
        homeSearch.setContentDescription("Suchbegriff eingeben");
        homeSearch.setOnEditorActionListener((v,action,event)->{
            if(action==EditorInfo.IME_ACTION_SEARCH){submitSearch();return true;}return false;
        });
        addHomeControl(page,homeSearch,dp(52));
        homeSearchButton=button("Suchen","Websuche ausführen",this::submitSearch);
        addHomeControl(page,homeSearchButton,dp(48));
        homeProvider=button("Suchmaschine","Suchmaschine auswählen",this::showSearchProviders);
        addHomeControl(page,homeProvider,dp(48));updateSearchLabels();
        addHomeControl(page,button("Google Passwortmanager","Offiziellen Google Passwortmanager öffnen",()->navigate("https://passwords.google.com/")),dp(48));
        addHomeControl(page,button("Uptodown","Uptodown öffnen",()->navigate("https://en.uptodown.com/")),dp(48));
        page.addView(homeText("Keine Suchanfrage bis zum Antippen von Suchen.",13,MUTED,false));
        return scroll;
    }
    private void updateSearchLabels(){
        if(homeSearch!=null)homeSearch.setHint("Websuche mit "+searchEngine.label);
        if(homeSearchButton!=null)homeSearchButton.setText("Mit "+searchEngine.label+" suchen");
        if(homeProvider!=null)homeProvider.setText("Suchmaschine: "+searchEngine.label);
    }
    private void showSearchProviders(){
        SearchEngine[] engines=SearchEngine.values();
        String[] labels=new String[engines.length];for(int i=0;i<engines.length;i++)labels[i]=engines[i].label;
        new AlertDialog.Builder(this).setTitle("Suchmaschine").setSingleChoiceItems(labels,searchEngine.ordinal(),(dialog,index)->{
            searchEngine=engines[index];
            getSharedPreferences("gecko-browser-settings",MODE_PRIVATE).edit().putString("search-engine",searchEngine.name()).apply();
            updateSearchLabels();dialog.dismiss();
        }).setNegativeButton("Schließen",null).show();
    }
    private void submitSearch(){
        if(active==null||!isHome(active))return;
        String uri=searchEngine.searchUri(homeSearch.getText().toString());
        if(uri==null){toast("Bitte einen gültigen Suchbegriff eingeben.");return;}
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(homeSearch.getWindowToken(),0);
        homeSearch.setText("");root.requestFocus();navigate(uri);
    }
    private boolean isHome(Tab t){return t!=null&&t.opener==null&&"about:blank".equals(t.uri)&&!t.loading&&t.error.isEmpty();}
    private void showContent(Tab t){
        boolean start=isHome(t);
        if(home!=null){home.setVisibility(start?View.VISIBLE:View.GONE);web.setVisibility(start?View.INVISIBLE:View.VISIBLE);}
    }
    private boolean live(Tab t){return !destroyed&&tabs.contains(t);}
    private void toast(String msg){if(!destroyed)Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
    private void submit(){
        if(active==null)return;
        if(!address.hasFocus()&&"about:blank".equals(active.uri)){address.requestFocus();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(address,InputMethodManager.SHOW_IMPLICIT);return;}
        String uri=NavigationPolicy.typed(address.hasFocus()?address.getText().toString():active.uri);
        if(uri==null){toast("Nur gültige HTTPS-Adressen eingeben.");return;}
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
        root.requestFocus();navigate(uri);
    }
    private void navigate(String uri){
        Tab t=active;
        if(t==null||!t.session.isOpen()||!NavigationPolicy.allowed(uri))return;
        if(address.hasFocus()||homeSearch.hasFocus())root.requestFocus();
        t.error="";t.loading=true;t.secure=false;t.progress=0;t.securityOrigin="";
        // No mutation or special-case handling of a Google OAuth URI.
        t.session.loadUri(uri);refresh(false);
    }
    private void newTab(){
        if(runtime==null||destroyed)return;
        if(tabs.size()>=MAX_TABS){toast("Maximal acht Test-Tabs.");return;}
        Tab t=new Tab(null);configure(t);tabs.add(t);
        try{t.session.open(runtime);select(t);navigate("about:blank");}
        catch(RuntimeException e){tabs.remove(t);if(t.session.isOpen())t.session.close();toast("Tab konnte nicht geöffnet werden.");if(!tabs.isEmpty())select(tabs.get(0));}
    }
    private void select(Tab t){
        if(!live(t))return;
        if(popupDialog!=null&&popupOwner!=t)popupDialog.dismiss();
        if(active!=t&&active!=null&&active.session.isOpen())active.session.setActive(false);
        active=t;
        if(web.getSession()!=null&&web.getSession()!=t.session)web.releaseSession();
        attachSelected(t);if(address.hasFocus()||homeSearch.hasFocus())root.requestFocus();homeSearch.setText("");refresh(true);
    }
    private void attachSelected(Tab t){
        if(!live(t)||active!=t||!t.session.isOpen())return;
        if(web.getSession()!=t.session)web.setSession(t.session);
        t.session.setActive(foreground);
    }
    private void close(Tab t){
        if(!live(t))return;
        if(popupDialog!=null&&popupOwner==t)popupDialog.dismiss();
        int idx=tabs.indexOf(t);boolean selected=t==active;
        if(web.getSession()==t.session)web.releaseSession();
        tabs.remove(t);if(t.session.isOpen())t.session.close();
        if(selected){
            active=null;
            if(tabs.isEmpty()){if(!destroyed)newTab();}
            else select(tabs.contains(t.opener)?t.opener:tabs.get(Math.min(idx,tabs.size()-1)));
        }else refresh(false);
    }
    private void refresh(boolean updateAddress){
        if(destroyed||status==null)return;
        count.setText(Integer.toString(tabs.size()));
        Tab t=active;if(t==null)return;
        // A navigation callback must not overwrite an address the user is typing.
        if(updateAddress&&!address.hasFocus())address.setText(NavigationPolicy.visibleAddress(t.uri));
        showContent(t);
        back.setEnabled(t.back);forward.setEnabled(t.forward);
        reload.setText(t.loading?"■":"↻");
        progress.setProgress(t.progress);progress.setVisibility(t.loading?View.VISIBLE:View.GONE);
        String host=NavigationPolicy.displayHost(t.uri);
        boolean verified=t.secure&&!t.loading&&NavigationPolicy.origin(t.uri).equals(t.securityOrigin);
        String msg=!t.error.isEmpty()?t.error:t.loading?"Lädt …":verified?"TLS bestätigt":NavigationPolicy.https(t.uri)!=null?"TLS nicht bestätigt":"Bereit";
        status.setText(host+" · "+msg);
        status.setTextColor(verified&&t.error.isEmpty()?BLUE:(!t.error.isEmpty()?WARN:MUTED));
    }
    private void configure(Tab t){
        t.session.setNavigationDelegate(new GeckoSession.NavigationDelegate(){
            @Override public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession s,LoadRequest request){
                boolean blankPopup=request.target==TARGET_WINDOW_NEW&&(request.uri==null||request.uri.isEmpty());
                if(!live(t)||(!blankPopup&&!NavigationPolicy.allowed(request.uri))){
                    if(live(t)){t.error="Navigation blockiert: nur HTTPS";t.secure=false;if(active==t)refresh(false);}
                    return GeckoResult.deny();
                }
                // Normal redirect and window.opener semantics are left to Gecko.
                return GeckoResult.allow();
            }
            @Override public void onLocationChange(GeckoSession s,String uri,
                    List<GeckoSession.PermissionDelegate.ContentPermission> perms,Boolean hasUserGesture){
                if(!live(t))return;
                if(uri==null||!NavigationPolicy.allowed(uri)){t.uri="about:blank";t.secure=false;t.error="Nicht unterstützte Seite";s.stop();}
                else {if(!NavigationPolicy.origin(uri).equals(NavigationPolicy.origin(t.uri))){t.secure=false;t.securityOrigin="";}t.uri=uri;}
                if(active==t){attachSelected(t);refresh(true);}
            }
            @Override public void onCanGoBack(GeckoSession s,boolean b){if(live(t)){t.back=b;if(active==t)refresh(false);}}
            @Override public void onCanGoForward(GeckoSession s,boolean b){if(live(t)){t.forward=b;if(active==t)refresh(false);}}
            @Override public GeckoResult<GeckoSession> onNewSession(GeckoSession s,String uri){
                if(!live(t)||active!=t||!foreground||tabs.size()>=MAX_TABS||
                        (uri!=null&&!uri.isEmpty()&&!NavigationPolicy.allowed(uri)))return GeckoResult.fromValue(null);
                // Gecko opens and loads this fresh session itself. Preserve opener and
                // POST/redirect semantics; never call open() or loadUri() from here.
                Tab child=new Tab(t);configure(child);tabs.add(child);select(child);
                web.post(()->attachSelected(child));
                return GeckoResult.fromValue(child.session);
            }
            @Override public GeckoResult<String> onLoadError(GeckoSession s,String uri,WebRequestError error){
                if(live(t)){
                    if(NavigationPolicy.allowed(uri))t.uri=uri;
                    t.secure=false;t.securityOrigin="";t.loading=false;
                    t.error=(error.category==WebRequestError.ERROR_CATEGORY_SECURITY||
                             error.category==WebRequestError.ERROR_CATEGORY_SAFEBROWSING)
                            ?"Sicherheitsfehler – Seite blockiert":"Seite nicht geladen ("+error.code+")";
                    if(active==t)refresh(true);
                }
                // No custom error-document exception APIs, no insecure retry.
                return GeckoResult.fromValue(null);
            }
        });
        t.session.setProgressDelegate(new GeckoSession.ProgressDelegate(){
            @Override public void onPageStart(GeckoSession s,String uri){
                if(!live(t))return;
                if(!NavigationPolicy.allowed(uri)){s.stop();t.secure=false;t.loading=false;t.error="Navigation blockiert";if(active==t)refresh(false);return;}
                t.uri=uri;t.secure=false;t.securityOrigin="";t.loading=true;t.error="";t.progress=0;
                if(active==t){attachSelected(t);refresh(true);}
            }
            @Override public void onProgressChange(GeckoSession s,int p){if(live(t)){t.progress=p;if(active==t)refresh(false);}}
            @Override public void onPageStop(GeckoSession s,boolean success){
                if(live(t)){t.loading=false;if(!success&&t.error.isEmpty())t.error="Seite nicht vollständig geladen";if(active==t){attachSelected(t);refresh(false);}}
            }
            @Override public void onSecurityChange(GeckoSession s,SecurityInformation security){
                if(!live(t))return;
                String current=NavigationPolicy.origin(t.uri), origin=NavigationPolicy.origin(security.origin);
                t.secure=security.isSecure&&!security.isException&&!current.isEmpty()&&current.equals(origin)
                        &&security.mixedModeActive!=SecurityInformation.CONTENT_LOADED&&security.mixedModePassive!=SecurityInformation.CONTENT_LOADED;
                t.securityOrigin=t.secure?origin:"";if(active==t)refresh(false);
            }
        });
        t.session.setContentDelegate(new GeckoSession.ContentDelegate(){
            @Override public void onTitleChange(GeckoSession s,String title){
                if(live(t)){t.title=title==null?"Tab":title.substring(0,Math.min(title.length(),100));if(active==t)refresh(false);}
            }
            @Override public void onCloseRequest(GeckoSession s){if(live(t)&&t.opener!=null)web.post(()->{if(live(t))close(t);});}
            @Override public void onFocusRequest(GeckoSession s){if(live(t)&&foreground&&t.opener==active)select(t);}
            @Override public void onCrash(GeckoSession s){if(live(t)){t.loading=false;t.secure=false;t.error="Gecko-Tab abgestürzt; bitte schließen";if(active==t)refresh(false);}}
            @Override public void onKill(GeckoSession s){if(live(t)){t.loading=false;t.secure=false;t.error="Gecko-Tab beendet; bitte schließen";if(active==t)refresh(false);}}
        });
        t.session.setPermissionDelegate(new GeckoSession.PermissionDelegate(){
            @Override public void onAndroidPermissionsRequest(GeckoSession s,String[] permissions,Callback callback){callback.reject();}
            @Override public GeckoResult<Integer> onContentPermissionRequest(GeckoSession s,ContentPermission permission){
                return GeckoResult.fromValue(ContentPermission.VALUE_DENY);
            }
            @Override public void onMediaPermissionRequest(GeckoSession s,String uri,MediaSource[] video,MediaSource[] audio,MediaCallback callback){callback.reject();}
        });
        t.session.setPromptDelegate(new GeckoSession.PromptDelegate(){
            @Override public GeckoResult<PromptResponse> onPopupPrompt(GeckoSession s,PopupPrompt prompt){
                if(!live(t)||active!=t||!foreground||popupDialog!=null||tabs.size()>=MAX_TABS||
                        (prompt.targetUri!=null&&!prompt.targetUri.isEmpty()&&!NavigationPolicy.allowed(prompt.targetUri)))
                    return GeckoResult.fromValue(prompt.confirm(AllowOrDeny.DENY));
                GeckoResult<PromptResponse> result=new GeckoResult<>();
                final boolean[] done={false};
                java.util.function.Consumer<AllowOrDeny> finish=decision->{
                    if(done[0])return;done[0]=true;
                    if(!prompt.isComplete())result.complete(prompt.confirm(decision==AllowOrDeny.ALLOW&&live(t)&&active==t&&foreground?AllowOrDeny.ALLOW:AllowOrDeny.DENY));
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
        if(tabs.isEmpty())return;
        LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);list.setPadding(dp(12),dp(4),dp(12),dp(4));
        ScrollView scroll=new ScrollView(this);scroll.addView(list);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Gecko-Tabs").setView(scroll).setNegativeButton("Schließen",null).create();
        int index=0;
        for(Tab t:new ArrayList<>(tabs)){
            String tabLabel=(t==active?"● ":"")+(++index)+". "+(isHome(t)?"Startseite":NavigationPolicy.displayHost(t.uri));
            LinearLayout row=row();Button open=button(tabLabel,"Tab auswählen",()->{dialog.dismiss();if(live(t))select(t);});
            open.setEllipsize(TextUtils.TruncateAt.END);open.setSingleLine(true);row.addView(open,new LinearLayout.LayoutParams(0,dp(52),1));
            addButton(row,button("×","Tab schließen",()->{dialog.dismiss();close(t);}));
            list.addView(row,new LinearLayout.LayoutParams(-1,-2));
        }
        dialog.show();
    }
    private void showMenu(){
        String[] entries={"Google Passwortmanager","Uptodown öffnen","Suchmaschine: "+searchEngine.label,"Über diese Testversion","Gecko-Lizenzen (lokal)","Gecko-Buildinformationen (lokal)","Tab schließen"};
        new AlertDialog.Builder(this).setTitle("Rocky Gecko TEST").setItems(entries,(d,i)->{
            // Official Google page, opened only by the explicit menu selection.
            // No native credential UI, password extraction, import or storage.
            if(i==0)navigate("https://passwords.google.com/");
            else if(i==1)navigate("https://en.uptodown.com/");
            else if(i==2)showSearchProviders();
            else if(i==3)new AlertDialog.Builder(this).setTitle("Gecko 162.0.2 – Test")
                .setMessage("Separat installierbarer ARM64-Prototyp mit Mozilla GeckoView. Nur HTTPS. Keine Verbindung zu Chrome, Rocky-WebView-Daten oder Android-Konten. Kein eigener Passwortspeicher oder Passwortimport. Google-Anmeldung auf Uptodown wurde im ersten Gerätetest bestätigt. Andere Dienste sind noch offen. Google Passwortmanager öffnet die offizielle Webseite; Google entscheidet über Anmeldung und Entsperrung. Noch kein Ersatz für den regulären Browser.\n\nGecko MPL 2.0, exakter Quellstand:\nhttps://github.com/mozilla-firefox/firefox/commit/240969af5975604545e2a230c17bcb3868808f45\nEigener Rocky-Code GPL-3.0-only.")
                .setPositiveButton("OK",null).show();
            else if(i==4)navigate("about:license");
            else if(i==5)navigate("about:buildconfig");
            else if(active!=null)close(active);
        }).show();
    }
    @Override protected void onResume(){super.onResume();foreground=true;if(active!=null)attachSelected(active);}
    @Override protected void onPause(){foreground=false;if(popupDialog!=null)popupDialog.dismiss();if(active!=null&&active.session.isOpen())active.session.setActive(false);super.onPause();}
    @Override public void onBackPressed(){
        if(active!=null&&active.back){active.session.goBack();return;}
        if(active!=null&&active.opener!=null){close(active);return;}
        super.onBackPressed();
    }
    @Override protected void onDestroy(){
        destroyed=true;if(popupDialog!=null)popupDialog.dismiss();
        if(web!=null&&web.getSession()!=null)web.releaseSession();
        for(Tab t:new ArrayList<>(tabs))if(t.session.isOpen())t.session.close();
        tabs.clear();active=null;super.onDestroy();
    }
}
