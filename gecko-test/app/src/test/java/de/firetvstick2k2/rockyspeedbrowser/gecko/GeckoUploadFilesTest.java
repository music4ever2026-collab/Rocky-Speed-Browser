package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import java.io.*;
import java.nio.file.Files;
import static org.junit.Assert.*;

public class GeckoUploadFilesTest {
    @Test public void gatesRequireNormalSecureForegroundSingleFile(){
        assertTrue(GeckoUploadFiles.canOffer(true,true,true,true,true,false));
        assertFalse(GeckoUploadFiles.canOffer(true,false,true,true,true,false));
        assertFalse(GeckoUploadFiles.canOffer(true,true,false,true,true,false));
        assertFalse(GeckoUploadFiles.canOffer(true,true,true,true,false,false));
        assertFalse(GeckoUploadFiles.canOffer(true,true,true,true,true,true));
    }
    @Test public void sanitizeMimeFilters(){
        assertArrayEquals(new String[]{"image/*","application/pdf"},GeckoUploadFiles.mimeTypes(new String[]{"IMAGE/*","application/pdf","image/*","bad","text/html; x=y"}));
        assertArrayEquals(new String[]{"*/*"},GeckoUploadFiles.mimeTypes(new String[]{".jpg"}));
    }
    @Test public void byteAndCountLimits(){
        assertTrue(GeckoUploadFiles.fits(-1,15,0));
        assertFalse(GeckoUploadFiles.fits(16,15,1));
        assertFalse(GeckoUploadFiles.fits(1,15,8));
        assertFalse(GeckoUploadFiles.fits(GeckoUploadFiles.FILE_LIMIT+1,GeckoUploadFiles.TOTAL_LIMIT,0));
    }
    @Test public void copiesExactNamedBytesAndErases() throws Exception{
        File root=Files.createTempDirectory("upload-test").toFile();
        try{
            byte[] data={1,2,3};
            GeckoUploadFiles.Staged s=GeckoUploadFiles.copy(root,"photo.jpg",3,10,new ByteArrayInputStream(data),()->false);
            assertEquals("photo.jpg",s.file.getName());assertArrayEquals(data,Files.readAllBytes(s.file.toPath()));
            GeckoUploadFiles.erase(s);assertFalse(s.file.exists());
        }finally{GeckoUploadFiles.eraseAbandoned(root);root.delete();}
    }
    @Test public void oversizedIncompleteAndCancelledDoNotLeaveFiles() throws Exception{
        File root=Files.createTempDirectory("upload-test").toFile();
        try{
            for(int i=0;i<3;i++){
                final int attempt=i;
                try{GeckoUploadFiles.copy(root,"photo.jpg",i==1?4:-1,i==0?2:10,new ByteArrayInputStream(new byte[]{1,2,3}),()->attempt==2);fail("must reject");}
                catch(IOException expected){}
                assertEquals(0,root.list().length);
            }
            try{GeckoUploadFiles.copy(root,"../bad",1,10,new ByteArrayInputStream(new byte[]{1}),()->false);fail("must reject");}catch(IOException expected){}
        }finally{GeckoUploadFiles.eraseAbandoned(root);root.delete();}
    }
}
