package de.firetvstick2k2.rockyspeedbrowser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Maps native hit-test addresses to independent, explicitly selected HTTP(S) actions. */
final class WebContextActions {
    enum Kind { OPEN, COPY, DOWNLOAD }
    static final class Action {
        final Kind kind;
        final String label,url;
        Action(Kind kind,String label,String url){this.kind=kind;this.label=label;this.url=url;}
    }
    static final class Targets {
        private final String href,src;
        private Targets(String href,String src){this.href=valid(href);this.src=valid(src);}
        String title(){return href!=null&&src!=null?"Bild und Link":src!=null?"Bild":"Link";}
        List<Action> actions(){
            List<Action> result=new ArrayList<>(6);
            if(href!=null){
                result.add(new Action(Kind.OPEN,"Link in neuem Tab öffnen",href));
                result.add(new Action(Kind.COPY,"Link kopieren",href));
                result.add(new Action(Kind.DOWNLOAD,"Link herunterladen",href));
            }
            if(src!=null){
                result.add(new Action(Kind.OPEN,"Bild in neuem Tab öffnen",src));
                result.add(new Action(Kind.COPY,"Bildadresse kopieren",src));
                result.add(new Action(Kind.DOWNLOAD,"Bild herunterladen",src));
            }
            return Collections.unmodifiableList(result);
        }
    }
    private WebContextActions(){}
    static Targets link(String href){return new Targets(href,null);}
    static Targets image(String src){return new Targets(null,src);}
    static Targets linked(String href,String src){return new Targets(href,src);}
    private static String valid(String value){return BrowserPolicy.webUri(value)!=null?value:null;}
}
