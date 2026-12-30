package de.firetvstick2k2.rockyspeedbrowser;
import java.io.*;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;
public class DownloadTransferPolicyTest {
 @Test public void restrictToLocalStorageProvider(){assertTrue(DownloadTransferPolicy.localProvider("content","com.android.externalstorage.documents"));assertFalse(DownloadTransferPolicy.localProvider("file","com.android.externalstorage.documents"));assertFalse(DownloadTransferPolicy.localProvider("content","com.google.android.apps.docs.storage"));assertFalse(DownloadTransferPolicy.localProvider(null,null));}
 @Test public void boundedPendingJobs(){assertTrue(DownloadTransferPolicy.canQueue(0));assertTrue(DownloadTransferPolicy.canQueue(31));assertFalse(DownloadTransferPolicy.canQueue(32));assertFalse(DownloadTransferPolicy.canQueue(-1));}
 @Test public void streamCopiesAndVerifiesAcrossChunks()throws Exception{
    byte[] data=new byte[320000];for(int i=0;i<data.length;i++)data[i]=(byte)(i*13);
    ByteArrayOutputStream out=new ByteArrayOutputStream();DownloadTransferPolicy.Copy a=DownloadTransferPolicy.stream(new ByteArrayInputStream(data),out);
    assertArrayEquals(data,out.toByteArray());DownloadTransferPolicy.Copy b=DownloadTransferPolicy.stream(new ByteArrayInputStream(out.toByteArray()),null);
    assertTrue(DownloadTransferPolicy.validCopy(a,b,data.length));assertTrue(DownloadTransferPolicy.validCopy(a,b,-1));assertFalse(DownloadTransferPolicy.validCopy(a,b,data.length-1));
 }
 @Test public void rejectsEqualLengthCorruptionAndShortCopy()throws Exception{
    byte[] data={1,2,3},wrong={1,4,3};DownloadTransferPolicy.Copy a=DownloadTransferPolicy.stream(new ByteArrayInputStream(data),null);
    assertFalse(DownloadTransferPolicy.validCopy(a,DownloadTransferPolicy.stream(new ByteArrayInputStream(wrong),null),3));
    assertFalse(DownloadTransferPolicy.validCopy(a,DownloadTransferPolicy.stream(new ByteArrayInputStream(Arrays.copyOf(data,2)),null),3));assertFalse(DownloadTransferPolicy.validCopy(a,null,3));
 }
 @Test public void restrictTemporaryCleanupToExactStage()throws Exception{
    File base=new File(System.getProperty("java.io.tmpdir"),"rocky-test-base");File stage=new File(base,"rocky-staging");
    assertTrue(DownloadTransferPolicy.ownStage(base,"rocky-staging","abc.apk",new File(stage,"abc.apk")));
    assertFalse(DownloadTransferPolicy.ownStage(base,"rocky-staging","abc.apk",new File(base,"abc.apk")));
    assertFalse(DownloadTransferPolicy.ownStage(base,"rocky-staging","../abc.apk",new File(base,"abc.apk")));
    assertFalse(DownloadTransferPolicy.ownStage(base,"rocky-staging","abc.apk",new File(stage,"other.apk")));
    assertFalse(DownloadTransferPolicy.ownStage(base,"../outside","abc.apk",new File(base.getParentFile(),"outside/abc.apk")));
 }
 @Test(expected=IOException.class) public void failedWriteIsNotSuccess()throws Exception{
    DownloadTransferPolicy.stream(new ByteArrayInputStream(new byte[8]),new OutputStream(){public void write(int b)throws IOException{throw new IOException("storage full");}});
 }
}
