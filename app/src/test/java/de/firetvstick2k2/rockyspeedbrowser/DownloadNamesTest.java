package de.firetvstick2k2.rockyspeedbrowser;
import java.util.*;
import java.io.IOException;
import org.junit.Test;
import static org.junit.Assert.*;
public class DownloadNamesTest {
    private Set<String> names(String...items){return new HashSet<>(Arrays.asList(items));}
    @Test public void unusedKeepsOriginal()throws Exception{assertEquals("Rocky.apk",DownloadNames.available("Rocky.apk",names()));}
    @Test public void duplicateSuffixBeforeExtension()throws Exception{assertEquals("Rocky (2).apk",DownloadNames.available("Rocky.apk",names("Rocky.apk","Rocky (1).apk")));}
    @Test public void caseInsensitiveCollision()throws Exception{assertEquals("Rocky (1).apk",DownloadNames.available("Rocky.apk",names("ROCKY.APK")));}
    @Test public void extensionlessName()throws Exception{assertEquals("Datei (1)",DownloadNames.available("Datei",names("Datei")));}
    @Test public void suffixKeepsFinalExtension()throws Exception{assertEquals("archive.tar (1).gz",DownloadNames.available("archive.tar.gz",names("archive.tar.gz")));}
    @Test(expected=IOException.class) public void rejectsTraversal()throws Exception{DownloadNames.available("../file.apk",names());}
    @Test(expected=IOException.class) public void boundedExhaustion()throws Exception{Set<String>s=names("file.apk");for(int i=1;i<=999;i++)s.add("file ("+i+").apk");DownloadNames.available("file.apk",s);}
}
