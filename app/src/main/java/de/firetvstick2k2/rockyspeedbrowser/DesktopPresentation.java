package de.firetvstick2k2.rockyspeedbrowser;
final class DesktopPresentation {
    private DesktopPresentation(){}
    static String desktopUserAgent(String original){
        return original.replaceAll("\\([^)]*Android[^)]*\\)","(X11; Linux x86_64)").replace(" Mobile","").replace("; wv","");
    }
}
