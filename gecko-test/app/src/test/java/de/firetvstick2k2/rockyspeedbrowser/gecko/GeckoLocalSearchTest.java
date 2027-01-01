package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import static org.junit.Assert.*;

public class GeckoLocalSearchTest {
    @Test public void searchesLocalLabelsAndFolders(){
        assertTrue(GeckoLocalSearch.matches("funk","Andere","example.org","KurzwellenFunk"));
        assertTrue(GeckoLocalSearch.matches(" MÜNSTER ","Münster"));
        assertFalse(GeckoLocalSearch.matches("xxx","example.org"));
    }
    @Test public void combinedDownloadFilter(){
        assertTrue(GeckoLocalSearch.downloadMatches("rocky",4,"Rocky.apk","application/octet-stream","COMPLETE"));
        assertFalse(GeckoLocalSearch.downloadMatches("other",4,"Rocky.apk","application/octet-stream","COMPLETE"));
        assertTrue(GeckoLocalSearch.downloadMatches("",1,"a.bin","application/octet-stream","SAVING"));
        assertTrue(GeckoLocalSearch.downloadMatches("",3,"a.bin","application/octet-stream","CANCELLED"));
        assertFalse(GeckoLocalSearch.downloadMatches("",2,"a.bin","application/octet-stream","RUNNING"));
    }
    @Test public void mediaAndOtherAreSeparate(){
        assertTrue(GeckoLocalSearch.downloadMatches("",5,"a.png","image/png","COMPLETE"));
        assertTrue(GeckoLocalSearch.downloadMatches("",8,"a.pdf","application/pdf","COMPLETE"));
        assertFalse(GeckoLocalSearch.downloadMatches("",8,"a.png","image/png","COMPLETE"));
    }
}
