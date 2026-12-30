package de.firetvstick2k2.rockyspeedbrowser;
import java.io.*;
import java.security.*;
import java.util.Arrays;

/** Byte comparison for the app's own staged download. No network or arbitrary path access. */
final class DownloadTransferPolicy {
    static final int MAX_PENDING=32;
    static final String LOCAL_PROVIDER="com.android.externalstorage.documents";
    static boolean canQueue(int pending){return pending>=0&&pending<MAX_PENDING;}
    static boolean localProvider(String scheme,String authority){return "content".equals(scheme)&&LOCAL_PROVIDER.equals(authority);}
    static boolean ownStage(File base,String staging,String name,File candidate)throws IOException{
        if(base==null||candidate==null||staging==null||name==null||name.isEmpty()||name.startsWith(".")||name.contains("/")||name.contains("\\"))return false;
        File root=base.getCanonicalFile(),dir=new File(root,staging).getCanonicalFile();
        File expected=new File(dir,name).getCanonicalFile();
        return root.equals(dir.getParentFile())&&dir.equals(expected.getParentFile())&&expected.equals(candidate.getCanonicalFile());
    }
    static final class Copy {
        final long bytes;final byte[] sha;
        Copy(long size,byte[] digest){bytes=size;sha=digest;}
        boolean same(Copy other){return other!=null&&bytes==other.bytes&&Arrays.equals(sha,other.sha);}
    }
    static Copy stream(InputStream in,OutputStream out)throws IOException{
        MessageDigest sha;
        try{sha=MessageDigest.getInstance("SHA-256");}catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
        byte[] buffer=new byte[64*1024];long count=0;int n;
        while((n=in.read(buffer))!=-1){if(n==0)continue;sha.update(buffer,0,n);if(out!=null)out.write(buffer,0,n);count+=n;}
        return new Copy(count,sha.digest());
    }
    static boolean validCopy(Copy written,Copy verified,long expected){return written!=null&&written.same(verified)&&(expected<0||written.bytes==expected);}
}
