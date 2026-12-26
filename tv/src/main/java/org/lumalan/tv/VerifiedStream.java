package org.lumalan.tv;
import java.io.*;
import java.security.MessageDigest;
/** Streaming receiver core: bounded coalesced disk writes, exact length and SHA. */
final class VerifiedStream {
    static final int BUFFER=512*1024;
    interface Guard {void check(int next)throws IOException;}
    interface FlowGuard {void beforeRead(int next)throws IOException;void beforeWrite(int next)throws IOException;void complete()throws IOException;}
    static byte[] copy(InputStream in,OutputStream out,long length,Guard guard)throws Exception{
        return copy(in,out,length,new FlowGuard(){public void beforeRead(int n)throws IOException{guard.check(n);}public void beforeWrite(int n)throws IOException{guard.check(n);}public void complete()throws IOException{guard.check(0);}});
    }
    static byte[] copy(InputStream in,OutputStream out,long length,FlowGuard guard)throws Exception{
        if(length<0)throw new IOException("invalid_length");
        MessageDigest sha=MessageDigest.getInstance("SHA-256");byte[] b=new byte[BUFFER];long remaining=length;
        while(remaining>0){int chunk=(int)Math.min(remaining,b.length),filled=0;
            while(filled<chunk){guard.beforeRead(chunk-filled);int n=in.read(b,filled,chunk-filled);if(n<0)throw new EOFException("incomplete_body");if(n==0)continue;filled+=n;}
            guard.beforeWrite(filled);out.write(b,0,filled);sha.update(b,0,filled);remaining-=filled;
        }
        guard.complete();return sha.digest();
    }
}
