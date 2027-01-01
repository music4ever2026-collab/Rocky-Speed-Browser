package de.firetvstick2k2.rockyspeedbrowser.gecko;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;

public class GeckoMediaProfileTest {
    @Test public void fixedPlaybackOnlyPrefs(){
        String yaml=GeckoMediaProfile.startupYaml();
        String[] lines=yaml.split("\\n");
        assertEquals("prefs:",lines[0]);
        Map<String,String> actual=new LinkedHashMap<>();
        for(int i=1;i<lines.length;i++){
            assertTrue(lines[i].startsWith("  "));
            String[] entry=lines[i].trim().split(": ",2);
            assertEquals(2,entry.length);
            assertNull(actual.put(entry[0],entry[1]));
        }
        Map<String,String> expected=new LinkedHashMap<>();
        expected.put("media.android-media-codec.enabled","false");
        expected.put("media.android-media-codec.preferred","false");
        expected.put("media.ffvpx-hw.enabled","true");
        expected.put("media.gpu-process-decoder","true");
        expected.put("media.rdd-ffvpx.enabled","true");
        expected.put("media.rdd-opus.enabled","true");
        expected.put("media.rdd-process.enabled","true");
        expected.put("media.rdd-vorbis.enabled","true");
        expected.put("media.rdd-vpx.enabled","true");
        expected.put("media.rdd-wav.enabled","true");
        assertEquals(expected,actual);
    }
    @Test public void configurationHasNoExternalArgumentsOrEnvironment(){
        String yaml=GeckoMediaProfile.startupYaml();
        assertFalse(yaml.contains("args:"));
        assertFalse(yaml.contains("env:"));
        assertFalse(yaml.contains("https"));
        assertFalse(yaml.contains("permission"));
        assertFalse(yaml.contains("encoder"));
        assertFalse(yaml.contains("debug"));
    }
}
