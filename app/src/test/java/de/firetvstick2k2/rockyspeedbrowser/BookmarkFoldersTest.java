package de.firetvstick2k2.rockyspeedbrowser;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class BookmarkFoldersTest {
 private static String wrap(String input){return "<!DOCTYPE NETSCAPE-Bookmark-file-1><TITLE>Bookmarks</TITLE><DL><p>"+input+"</DL><p>";}
 @Test public void titleOnly(){assertEquals("Mein GitHub",BookmarkFolders.displayTitle(" Mein GitHub ","https://github.com/x/y?a=1"));assertEquals("Funk & Entwicklung",BookmarkFolders.displayTitle("Funk & Entwicklung","https://example.org/a"));}
 @Test public void missingTitleUsesHost(){assertEquals("github.com",BookmarkFolders.displayTitle(null,"https://github.com/x/y?token=example#part"));assertEquals("example.org",BookmarkFolders.displayTitle("  ","https://example.org/long/path"));assertEquals("Lesezeichen",BookmarkFolders.displayTitle("","not-a-url"));}
 @Test public void urlTitleUsesHost(){assertEquals("example.org",BookmarkFolders.displayTitle("https://example.org/long?token=example","https://example.org/long?token=example"));assertEquals("example.org",BookmarkFolders.displayTitle("HTTPS://example.org/truncated","https://example.org/full"));}
 @Test public void foldersAndCase(){assertEquals(Arrays.asList("GitHub","github","Streaming"),BookmarkFolders.children("",Arrays.asList("GitHub/Repo","github","Streaming","Streaming/TV")));assertEquals(Arrays.asList("GitHub/Repo"),BookmarkFolders.children("GitHub",Arrays.asList("GitHub/Repo","github","Streaming")));}
 @Test public void paths(){assertEquals("GitHub/Funk",BookmarkFolders.join("GitHub","Funk"));assertNull(BookmarkFolders.join("GitHub","a/b"));assertNull(BookmarkFolders.join("a/b/c/d/e/f/g/h","i"));assertFalse(BookmarkFolders.validPath("a//b"));}
 @Test public void exportFoldersAndEntities(){List<BookmarkFolders.Link> links=BookmarkFolders.parse(wrap("<DT><H3>GitHub &amp; Code</H3><DL><p><DT><A HREF=\"https://github.com/x/y?a=1&amp;b=2\">Repo &quot;A&quot;</A><DT><H3>Unter</H3><DL><p><DT><A HREF='https://example.org'>Test</A></DL><p></DL><p><DT><A HREF=https://example.com>Root</A>"));assertEquals(3,links.size());assertEquals("GitHub & Code",links.get(0).folder);assertEquals("GitHub & Code/Unter",links.get(1).folder);assertEquals("",links.get(2).folder);assertEquals("https://github.com/x/y?a=1&b=2",links.get(0).url);assertEquals("Repo \"A\"",links.get(0).title);}
 @Test public void unsafeUrlsIgnored(){List<BookmarkFolders.Link> links=BookmarkFolders.parse(wrap("<A HREF='javascript:alert(1)'>Bad</A><A HREF='file:///etc/passwd'>Bad</A><A HREF='https://alice:secret@example.com'>Bad</A><!-- <A HREF='https://bad.org'>No</A> --><script><A HREF='https://bad.org'>No</A></script><A HREF='https://example.org'>OK</A>"));assertEquals(1,links.size());assertEquals("https://example.org",links.get(0).url);}
 @Test(expected=IllegalArgumentException.class) public void notExport(){BookmarkFolders.parse("<A HREF='https://example.org'>OK</A>");}
 @Test(expected=IllegalArgumentException.class) public void unclosedFolder(){BookmarkFolders.parse("<!DOCTYPE NETSCAPE-Bookmark-file-1><DL><A HREF='https://example.org'>OK</A>");}
 @Test public void longIconAttribute(){char[] c=new char[120000];Arrays.fill(c,'A');String raw=wrap("<A HREF='https://example.org' ICON='data:image/png;base64,"+new String(c)+"'>OK</A>");assertEquals(1,BookmarkFolders.parse(raw).size());}
 @Test(expected=IllegalArgumentException.class) public void importLimit(){StringBuilder b=new StringBuilder();for(int i=0;i<513;i++)b.append("<A HREF='https://example.org'>OK</A>");BookmarkFolders.parse(wrap(b.toString()));}
}
