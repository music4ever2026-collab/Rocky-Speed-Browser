package de.firetvstick2k2.rockyspeedbrowser;
import org.junit.Test;
import static org.junit.Assert.*;
public class TabCaptionTest {
    @Test public void actualTitle(){assertEquals("GitHub",TabCaption.shortName("GitHub","https://github.com/account/repo"));}
    @Test public void blankUsesHost(){assertEquals("google.com",TabCaption.shortName(" ","https://www.google.com/search?q=radio"));}
    @Test public void rawUrlUsesOnlyHost(){String url="https://github.com/owner/repo?secret=private#issue";assertEquals("github.com",TabCaption.shortName(url,url));}
    @Test public void domainPathAsCaptionUsesHost(){assertEquals("github.com",TabCaption.shortName("github.com/owner/repo","https://github.com/owner/repo"));}
    @Test public void blankTab(){assertEquals("Neuer Tab",TabCaption.shortName(null,""));}
    @Test public void longUnicodeSafe(){StringBuilder builder=new StringBuilder();for(int i=0;i<45;i++)builder.append("😀");String title=builder.toString();String shown=TabCaption.shortName(title,"https://example.org");assertEquals(40,shown.codePointCount(0,shown.length()));assertTrue(shown.endsWith("…"));assertEquals(title.substring(0,title.offsetByCodePoints(0,39))+"…",shown);}
    @Test public void brandedCaption(){assertEquals("ChatGPT",TabCaption.shortName("ChatGPT: Chat, Work, Create & Code with AI","https://chatgpt.com/"));assertEquals("Issue: Fix layout",TabCaption.shortName("Issue: Fix layout","https://github.com/x/y"));}
    @Test public void collapsesWhitespace(){assertEquals("Meine Seite",TabCaption.shortName("Meine\n\t Seite","https://example.org"));}
}
