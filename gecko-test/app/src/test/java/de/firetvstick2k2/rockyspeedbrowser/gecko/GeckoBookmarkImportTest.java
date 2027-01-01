package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.junit.Assert.*;

public class GeckoBookmarkImportTest {
    private static String wrap(String s){return "<!DOCTYPE NETSCAPE-Bookmark-file-1><TITLE>Bookmarks</TITLE><H1>Bookmarks</H1><DL><p>"+s+"</DL><p>";}
    @Test public void hierarchyNamesAndEmptyFolders(){
        GeckoBookmarkImport.Parsed p=GeckoBookmarkImport.parse(wrap("<DT><H3>Funk &amp; Code</H3><DL><p><A HREF='https://example.org/a'>Hallo &#x1F98E;</A><DT><H3>Leer</H3><DL><p></DL></DL><A HREF=https://example.com>Root</A>"));
        assertEquals(Arrays.asList("Funk & Code","Funk & Code/Leer"),p.folders);
        assertEquals("Funk & Code",p.links.get(0).folder);
        assertEquals("Hallo 🦎",p.links.get(0).title);
        assertEquals("",p.links.get(1).folder);
    }
    @Test public void ignoresUnsafeAndActiveContent(){
        GeckoBookmarkImport.Parsed p=GeckoBookmarkImport.parse(wrap("<!-- <A HREF='https://hidden.org'>X</A> --><script><A HREF='https://hidden.org'>Y</A></script><style><A HREF='https://hidden.org'>Z</A></style><A HREF='javascript:alert(1)'>No</A><A HREF='http://example.org'>No</A><A HREF='https://accounts.google.com'>No</A><A HREF='https://example.org/a?token=secret'>No</A><A HREF='https://user@example.org/a'>No</A><A HREF='https://example.org/#token'>No</A><A HREF='https://example.org/a'>OK</A>"));
        assertEquals(6,p.excluded);assertEquals(1,p.links.size());assertEquals("https://example.org/a",p.links.get(0).url);
    }
    @Test public void attributeQuotesAndLargeIcon(){
        char[] chars=new char[120000];Arrays.fill(chars,'x');
        GeckoBookmarkImport.Parsed p=GeckoBookmarkImport.parse(wrap("<A ICON='data:image/png;base64,"+new String(chars)+" href=\"https://hidden.org\"' HREF=\"https://example.com/a\">OK</A><A HREF='https://example.com/b' HREF='https://example.com/c'>Bad</A>"));
        assertEquals(1,p.links.size());assertEquals("https://example.com/a",p.links.get(0).url);assertEquals(1,p.excluded);
    }
    @Test public void retainsExistingAndDeduplicates(){
        GeckoBookmarkImport.Parsed p=GeckoBookmarkImport.parse(wrap("<DT><H3>Funk</H3><DL><A HREF='https://example.org'>Duplicate</A><DT><H3>Neu</H3><DL><A HREF='https://example.net'>Test</A><A HREF='https://example.net'>Dup</A></DL></DL>"));
        GeckoBookmarkImport.Merge m=GeckoBookmarkImport.merge(p,Arrays.asList("Funk"),Arrays.asList("https://example.org"));
        assertEquals(Arrays.asList("Funk/Neu"),m.folders);assertEquals(2,m.duplicates);assertEquals(1,m.links.size());assertEquals("Funk/Neu",m.links.get(0).folder);
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsArbitraryHtml(){GeckoBookmarkImport.parse("<DL><A HREF='https://example.org'>X</A></DL>");}
    @Test(expected=IllegalArgumentException.class) public void rejectsBrokenTree(){GeckoBookmarkImport.parse("<!DOCTYPE NETSCAPE-Bookmark-file-1><DL><H3>Funk</H3><DL><A HREF='https://example.org'>X</A></DL>");}
    @Test(expected=IllegalArgumentException.class) public void rejectsTooManyLinks(){
        StringBuilder b=new StringBuilder();for(int i=0;i<513;i++)b.append("<A HREF='https://example.org'>X</A>");
        GeckoBookmarkImport.parse(wrap(b.toString()));
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsOverCapacityBeforeMutation(){
        List<String> existing=new ArrayList<>();for(int i=0;i<GeckoListPolicy.MAX_BOOKMARKS;i++)existing.add("https://example.org/"+i);
        GeckoBookmarkImport.merge(GeckoBookmarkImport.parse(wrap("<A HREF='https://example.net'>X</A>")),Collections.emptyList(),existing);
    }
    @Test public void utf8FileReader() throws Exception {
        GeckoBookmarkImport.Parsed p=GeckoBookmarkImport.read(new ByteArrayInputStream(("\ufeff"+wrap("<A HREF='https://example.org'>Grüße</A>")).getBytes(StandardCharsets.UTF_8)));
        assertEquals("Grüße",p.links.get(0).title);
    }
    @Test(expected=IllegalArgumentException.class) public void refusesOversizeFile() throws Exception {
        GeckoBookmarkImport.read(new ByteArrayInputStream(new byte[GeckoBookmarkImport.MAX_BYTES+1]));
    }
}
