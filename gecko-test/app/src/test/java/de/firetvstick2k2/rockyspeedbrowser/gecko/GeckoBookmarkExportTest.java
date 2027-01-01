package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import static org.junit.Assert.*;

public class GeckoBookmarkExportTest {
    @Test public void roundTripFoldersEmptyFolderAndHtmlEscaping() throws Exception{
        byte[] bytes=GeckoBookmarkExport.encode(Arrays.asList("Funk & Wissen","Funk & Wissen/Leer"),Arrays.asList(
            new GeckoBookmarkImport.Link("https://example.org/a","<Foto> & \"Text\"","Funk & Wissen"),
            new GeckoBookmarkImport.Link("https://example.com/","Start","")));
        String html=new String(bytes,StandardCharsets.UTF_8);
        assertTrue(html.contains("&lt;Foto&gt; &amp; &quot;Text&quot;"));
        GeckoBookmarkImport.Parsed parsed=GeckoBookmarkImport.read(new ByteArrayInputStream(bytes));
        assertEquals(Arrays.asList("Funk & Wissen","Funk & Wissen/Leer"),parsed.folders);
        assertEquals("<Foto> & \"Text\"",parsed.links.get(0).title);
        assertEquals("Funk & Wissen",parsed.links.get(0).folder);
        assertEquals("",parsed.links.get(1).folder);
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsSensitiveLinks(){
        GeckoBookmarkExport.encode(Collections.emptyList(),Collections.singletonList(new GeckoBookmarkImport.Link("https://example.org/login","Login","")));
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsMissingParent(){
        GeckoBookmarkExport.encode(Collections.singletonList("A/B"),Collections.emptyList());
    }
    @Test public void emptyExportCanBeRead() throws Exception{
        GeckoBookmarkImport.Parsed p=GeckoBookmarkImport.read(new ByteArrayInputStream(GeckoBookmarkExport.encode(Collections.emptyList(),Collections.emptyList())));
        assertTrue(p.folders.isEmpty());assertTrue(p.links.isEmpty());
    }
}
