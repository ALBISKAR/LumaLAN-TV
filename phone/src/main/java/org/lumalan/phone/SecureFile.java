package org.lumalan.phone;
import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.os.CancellationSignal;
import android.net.Uri;
import java.io.*;
import java.security.MessageDigest;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;

final class SecureFile {
    static final long LIMIT=2L*1024*1024*1024, SPACE=128L*1024*1024;
    private final Context context;final Uri uri;final String name,mime; final long size;
    private final File cached;private final CancellationSignal signal;
    private volatile HttpsURLConnection connection;private volatile InputStream source;
    private volatile boolean cancelled;
    private SecureFile(Context c,Uri u,String name,String mime,long size,File cached,CancellationSignal signal){
        context=c;uri=u;this.name=name;this.mime=mime;this.size=size;this.cached=cached;this.signal=signal;
    }
    static SecureFile inspect(Context c,Uri u,String name,String mime,CancellationSignal signal)throws Exception{
        if(signal.isCanceled()||!LocalContent.allowed(c,u))throw new IOException("local source required");
        String safe=SharedFileName.sanitize(name);if(safe.isEmpty())safe="file";
        if(mime==null||!mime.matches("[A-Za-z0-9.+-]+/[A-Za-z0-9.+-]+"))mime="application/octet-stream";
        long length=-1;
        // Some selected-content providers only expose a stream or an unknown
        // descriptor. Keep the exact user URI and use the existing bounded cache.
        AssetFileDescriptor afd=null;
        try{afd=c.getContentResolver().openAssetFileDescriptor(u,"r",signal);
            if(afd!=null){length=afd.getDeclaredLength();if(length<0)length=afd.getLength();}
        }catch(FileNotFoundException|UnsupportedOperationException unavailable){length=-1;}
        finally{if(afd!=null)afd.close();}
        if(signal.isCanceled()||!LocalContent.allowed(c,u))throw new IOException("local source required");
        if(length>LIMIT)throw new IOException("file too large");
        File cache=null;
        if(length<0){
            cache=File.createTempFile("secure-share-",".part",c.getCacheDir());boolean yes=false;
            try(InputStream in=c.getContentResolver().openInputStream(u);FileOutputStream out=new FileOutputStream(cache)){
                if(in==null)throw new IOException("cannot read file");
                byte[] b=new byte[256*1024];long count=0;int n;
                while((n=in.read(b))!=-1){if(signal.isCanceled()||n>LIMIT-count||cache.getUsableSpace()<SPACE+n)throw new IOException("cancelled or too large");out.write(b,0,n);count+=n;}
                length=count;yes=true;
            }finally{if(!yes)cache.delete();}
        }
        return new SecureFile(c,u,safe,mime,length,cache,signal);
    }
    JSONObject metadata()throws Exception{return new JSONObject().put("name",name).put("mime",mime).put("length",size);}
    void cancel(){cancelled=true;signal.cancel();HttpsURLConnection c=connection;if(c!=null)c.disconnect();InputStream in=source;if(in!=null)try{in.close();}catch(Exception ignored){}}
    void cleanup(){if(cached!=null)cached.delete();}
    private void check()throws IOException{if(cancelled||signal.isCanceled())throw new IOException("cancelled");}
    volatile String localDigest;
    String upload(SecureLink link,String capability,String purpose,String session,String ordinal,String token,TransferProgress progress)throws Exception{
        check();localDigest=null;boolean bounded=cached!=null;
        if(cached!=null)source=new FileInputStream(cached);
        else{
            AssetFileDescriptor afd=context.getContentResolver().openAssetFileDescriptor(uri,"r",signal);
            if(afd==null)throw new IOException("missing file");
            long declared=afd.getDeclaredLength();if(declared>=0&&declared!=size){afd.close();throw new IOException("file changed");}
            bounded=declared>=0;
            source=new android.os.ParcelFileDescriptor.AutoCloseInputStream(afd.getParcelFileDescriptor());
            try{long skip=afd.getStartOffset();while(skip>0){check();long n=source.skip(skip);if(n>0)skip-=n;else if(source.read()<0)throw new EOFException();else skip--;}}catch(Exception e){InputStream failed=source;source=null;if(failed!=null)failed.close();throw e;}
        }
        HttpsURLConnection c;try{c=link.open(context,"/secure/upload");}catch(Exception e){InputStream failed=source;source=null;if(failed!=null)failed.close();throw e;} connection=c;
        try{
            c.setRequestMethod("POST");c.setReadTimeout(60000);c.setDoOutput(true);c.setFixedLengthStreamingMode(size);
            c.setRequestProperty("Content-Type","application/octet-stream");c.setRequestProperty("Authorization","Bearer "+capability);c.setRequestProperty("X-Purpose",purpose);
            c.setRequestProperty("X-Session",session);c.setRequestProperty("X-File",ordinal);c.setRequestProperty("X-File-Token",token);
            try(InputStream in=source;OutputStream out=c.getOutputStream()){
                localDigest=UploadBodyStream.copy(in,out,size,bounded,this::check,progress::update);
            }
            String digest=localDigest;JSONObject ack=SecureLink.read(c);
            if(!digest.equals(ack.getString("sha256")))throw new IOException("checksum mismatch");return digest;
        }finally{connection=null;c.disconnect();InputStream in=source;source=null;if(in!=null)try{in.close();}catch(Exception ignored){}}
    }
    static String hex(byte[] digest){StringBuilder s=new StringBuilder();for(byte b:digest){s.append(Character.forDigit((b&255)>>>4,16));s.append(Character.forDigit(b&15,16));}return s.toString();}
}
