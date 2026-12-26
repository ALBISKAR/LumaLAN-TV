package org.lumalan.phone;
import java.io.*;import java.security.MessageDigest;
/** One bounded, coalesced upload body; precise bytes, SHA, cancellation and progress. */
final class UploadBodyStream {
    static final int BUFFER=512*1024;
    interface Check {void check()throws IOException;}
    interface Progress {void update(long sent,long total);}
    static String copy(InputStream in,OutputStream out,long size,boolean bounded,Check check,Progress progress)throws Exception{
        if(size<0)throw new IOException("invalid_length");MessageDigest sha=MessageDigest.getInstance("SHA-256");byte[] b=new byte[BUFFER];long left=size,last=System.nanoTime();progress.update(0,size);
        while(left>0){int chunk=(int)Math.min(left,b.length),filled=0;
            while(filled<chunk){check.check();int n=in.read(b,filled,chunk-filled);if(n<0)throw new EOFException();if(n==0)continue;filled+=n;}
            check.check();out.write(b,0,filled);sha.update(b,0,filled);left-=filled;long now=System.nanoTime();if(left==0||now-last>=400000000L){last=now;progress.update(size-left,size);}
        }
        if(!bounded&&in.read()!=-1)throw new IOException("source length changed");check.check();StringBuilder result=new StringBuilder(64);for(byte x:sha.digest())result.append(Character.forDigit((x&255)>>>4,16)).append(Character.forDigit(x&15,16));return result.toString();
    }
}
