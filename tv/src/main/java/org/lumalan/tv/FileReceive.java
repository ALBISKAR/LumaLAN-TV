package org.lumalan.tv;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.EOFException;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

final class FileReceive {
    private static final int NAME_LIMIT = 128;
    private static final long SPACE_FLOOR = 100L * 1024 * 1024;
    private static final long UPLOAD_GRACE_MS = 2 * 60 * 1000L;
    private static final long MAX_UPLOAD_MS = 8 * 60 * 60 * 1000L;
    private static final long UPLOAD_BYTES_PER_SECOND = 128 * 1024L;

    static String readLine(InputStream in, int limit) throws IOException {
        byte[] bytes = new byte[limit];
        for (int n = 0; n < limit; n++) {
            int value = in.read();
            if (value == -1) throw new EOFException();
            if (value == '\n' && n > 0 && bytes[n - 1] == '\r') {
                return new String(bytes, 0, n - 1, StandardCharsets.UTF_8);
            }
            bytes[n] = (byte) value;
        }
        throw new Failure("431 Request Header Fields Too Large", "headers_too_large");
    }

    static String sanitizeName(String name) throws IOException {
        if (name == null || name.indexOf('/') >= 0 || name.indexOf('\\') >= 0
                || name.indexOf('\ufffd') >= 0 || name.indexOf('\0') >= 0) {
            throw new Failure("400 Bad Request", "invalid_name");
        }
        name = name.replaceAll("[^\\p{L}\\p{M}\\p{N} ._()\\-]", "_")
                .replaceAll("^[. ]+|[. ]+$", "");
        if (name.isEmpty()) throw new Failure("400 Bad Request", "invalid_name");
        int dot = name.lastIndexOf('.');
        String ext = dot > 0 && name.substring(dot + 1).matches("[A-Za-z0-9]{1,16}")
                ? name.substring(dot) : "";
        // Leave space for the provider's collision suffix.
        return shorten(name.substring(0, name.length() - ext.length()), NAME_LIMIT - ext.length() - 8) + ext;
    }

    interface VideoCommit {
        void progress(long done) throws IOException;
        void verify(String digest,long length) throws IOException;
    }
    static final class SavedVideo {
        final String name;final Uri uri;
        SavedVideo(String name,Uri uri){this.name=name;this.uri=uri;}
    }
    static boolean downloadsItem(Uri uri){
        if(uri==null||!"content".equals(uri.getScheme())||!"media".equals(uri.getAuthority()))return false;
        java.util.List<String> expected=MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY).getPathSegments(),actual=uri.getPathSegments();
        return actual.size()==expected.size()+1&&actual.subList(0,expected.size()).equals(expected)&&actual.get(actual.size()-1).matches("[1-9][0-9]*");
    }
    static void validatePublishedMedia(ContentResolver resolver,SavedVideo file,long length)throws IOException{
        if(file==null||length<1||!downloadsItem(file.uri))
            throw new IOException("published_media_unavailable");
        String relative=column(resolver,file.uri,MediaStore.MediaColumns.RELATIVE_PATH);
        if(!(Environment.DIRECTORY_DOWNLOADS+"/").equals(relative)
                ||!file.name.equals(column(resolver,file.uri,MediaStore.MediaColumns.DISPLAY_NAME))
                ||!"0".equals(column(resolver,file.uri,MediaStore.MediaColumns.IS_PENDING)))throw new IOException("published_media_unavailable");
        try(ParcelFileDescriptor fd=resolver.openFileDescriptor(file.uri,"r")){
            if(fd==null||fd.getStatSize()!=length)throw new IOException("published_media_unavailable");
        }
    }
    static void validateVideoMetadata(Context context,SavedVideo file)throws IOException{
        android.media.MediaMetadataRetriever meta=new android.media.MediaMetadataRetriever();
        try{meta.setDataSource(context,file.uri);if(!PublishedFileIntegrity.usableVideoMetadata(meta.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO),meta.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)))throw new IOException("unsupported_or_corrupt_video");}
        catch(RuntimeException e){throw new IOException("unsupported_or_corrupt_video",e);}
        finally{try{meta.release();}catch(Exception ignored){}}
    }
    /** Current secure Downloads transfers create and write exactly one pending provider row.
     * None of its bytes are moved or copied after upload. The commit independently reads
     * this same owned row and publishes it only after both SHA and grant validate.
     * Pending rows have provider expiry; we never enumerate or delete other Downloads at startup.
     */
    static final class PendingDownload {
        private final ContentResolver resolver;private final Uri item,pending;private final String owner,requested,mime;
        private final long length;private final DirectPendingState state=new DirectPendingState();
        private String name;private StructStat inode;private ParcelFileDescriptor writer;
        PendingDownload(Context ctx,Uri item,String requested,String mime,long length){
            this.resolver=ctx.getContentResolver();this.owner=ctx.getPackageName();this.item=item;
            this.pending=MediaStore.setIncludePending(item);this.requested=requested;this.mime=mime;this.length=length;
        }
        private boolean metadataExact()throws IOException{
            return downloadsItem(item)&&"1".equals(column(resolver,pending,MediaStore.MediaColumns.IS_PENDING))
                &&owner.equals(column(resolver,pending,MediaStore.MediaColumns.OWNER_PACKAGE_NAME))
                &&(Environment.DIRECTORY_DOWNLOADS+"/").equals(column(resolver,pending,MediaStore.MediaColumns.RELATIVE_PATH))
                &&name!=null&&name.equals(column(resolver,pending,MediaStore.MediaColumns.DISPLAY_NAME))
                &&PublishedFileIntegrity.allowedName(requested,name,android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mime));
        }
        private void requireMetadata()throws IOException{if(!metadataExact())throw new IOException("pending_metadata_changed");}
        private boolean exactInode(StructStat actual){return inode!=null&&actual.st_dev==inode.st_dev&&actual.st_ino==inode.st_ino;}
        void reserve()throws IOException{
            try{
                name=column(resolver,pending,MediaStore.MediaColumns.DISPLAY_NAME);requireMetadata();
                // Provider-owned pending URI only, never direct filesystem or broad storage access.
                writer=resolver.openFileDescriptor(pending,"rw");
                if(writer==null)throw new IOException("pending_writer_unavailable");
                StructStat found=Os.fstat(writer.getFileDescriptor());
                if(found.st_size!=0||writer.getStatSize()!=0)throw new IOException("pending_not_empty");
                inode=found;
                requireMetadata();
                if(writer==null||inode==null||inode.st_size!=0)throw new IOException("pending_writer_unavailable");
            }catch(ErrnoException e){throw new IOException("pending_reserve_failed",e);}
        }
        synchronized byte[] writeFrom(InputStream in,VerifiedStream.FlowGuard guard)throws Exception{
            state.beginWrite();requireMetadata();
            if(writer==null)throw new IOException("pending_writer_unavailable");
            ParcelFileDescriptor fd=writer;writer=null;
            byte[] digest;
            try(ParcelFileDescriptor.AutoCloseOutputStream out=new ParcelFileDescriptor.AutoCloseOutputStream(fd)){
                if(!exactInode(Os.fstat(out.getFD())))throw new IOException("pending_identity_changed");
                digest=VerifiedStream.copy(in,out,length,guard);
                out.getFD().sync();
                StructStat written=Os.fstat(out.getFD());
                if(!exactInode(written)||written.st_size!=length)throw new IOException("pending_length_changed");
            }
            state.written();return digest;
        }
        synchronized SavedVideo publish(String expected,VideoCommit verify)throws IOException{
            if(state.phase()!=DirectPendingState.Phase.WRITTEN)throw new IOException("pending_state");
            requireMetadata();long deadline=SystemClock.elapsedRealtime()+uploadBudgetMillis(length);
            try{
                ParcelFileDescriptor readback=resolver.openFileDescriptor(pending,"r");
                if(readback==null)throw new IOException("pending_readback_unavailable");
                try(ParcelFileDescriptor.AutoCloseInputStream input=new ParcelFileDescriptor.AutoCloseInputStream(readback)){
                    StructStat actual=Os.fstat(readback.getFileDescriptor());
                    if(!exactInode(actual)||actual.st_size!=length||readback.getStatSize()!=length)throw new IOException("pending_identity_or_length_changed");
                    String digest=PublishedFileIntegrity.readback(input,length,expected,done->{uploadMillisLeft(deadline);verify.progress(done);});
                    if(!exactInode(Os.fstat(readback.getFileDescriptor())))throw new IOException("pending_identity_changed");
                    verify.verify(digest,length);
                }
                requireMetadata();
                // The exact authenticated bytes already reside on the destination. No second write or rename.
                state.verified();ContentValues values=new ContentValues();values.put(MediaStore.MediaColumns.IS_PENDING,0);
                if(Build.VERSION.SDK_INT==29)values.putNull(MediaStore.MediaColumns.DATE_EXPIRES);
                uploadMillisLeft(deadline);verify.verify(expected,length);
                if(resolver.update(pending,values,MediaStore.MediaColumns.IS_PENDING+"=?",new String[]{"1"})!=1)throw new IOException("pending_publish_failed");
                state.published();return new SavedVideo(name,item);
            }catch(ErrnoException e){throw new IOException("pending_readback_failed",e);}
        }
        synchronized void abort(){
            if(!state.abort())return;
            if(writer!=null){try{writer.close();}catch(IOException ignored){}writer=null;}
            try{
                // A changed/missing inode or metadata is ambiguous. Leave it pending for provider expiry
                // instead of risking any published or unrelated data.
                if(!metadataExact()||inode==null)return;
                boolean exact;

                try(ParcelFileDescriptor fd=resolver.openFileDescriptor(pending,"r")){exact=fd!=null&&exactInode(Os.fstat(fd.getFileDescriptor()));}
                if(exact)resolver.delete(pending,MediaStore.MediaColumns.IS_PENDING+"=?",new String[]{"1"});
            }catch(Exception ignored){}
        }
        long usableSpace(){return Environment.getExternalStorageDirectory().getUsableSpace();}
    }
    static PendingDownload beginDirectDownload(Context ctx,String name,String mime,long length)throws IOException{
        if(Build.VERSION.SDK_INT<29||length<0)throw new IOException("direct_download_unsupported");
        if(mime==null||mime.length()>100||!mime.matches("[A-Za-z0-9.+-]+/[A-Za-z0-9.+-]+"))mime="application/octet-stream";
        requireSpace(Environment.getExternalStorageDirectory(),length);
        ContentValues values=new ContentValues();values.put(MediaStore.MediaColumns.DISPLAY_NAME,name);
        values.put(MediaStore.MediaColumns.MIME_TYPE,mime);values.put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/");
        values.put(MediaStore.MediaColumns.IS_PENDING,1);
        if(Build.VERSION.SDK_INT==29)values.put(MediaStore.MediaColumns.DATE_EXPIRES,System.currentTimeMillis()/1000+86400);
        Uri owned=ctx.getContentResolver().insert(MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),values);
        if(!downloadsItem(owned))throw new IOException("pending_insert_failed");
        PendingDownload handle=new PendingDownload(ctx,owned,name,mime,length);
        try{handle.reserve();return handle;}catch(IOException|RuntimeException e){handle.abort();throw e;}
    }
    private static long uploadBudgetMillis(long length) {
        return Math.min(MAX_UPLOAD_MS, UPLOAD_GRACE_MS + length / UPLOAD_BYTES_PER_SECOND * 1000);
    }

    private static long uploadMillisLeft(long deadline) throws Failure {
        long remaining = deadline - SystemClock.elapsedRealtime();
        if (remaining <= 0) throw new Failure("408 Request Timeout", "upload_deadline_exceeded");
        return remaining;
    }

    private static void requireSpace(File volume, long length) throws IOException {
        if (length > volume.getUsableSpace() - SPACE_FLOOR) {
            throw new Failure("507 Insufficient Storage", "insufficient_space");
        }
    }

    private static String column(ContentResolver resolver, Uri item, String column) throws IOException {
        try (Cursor cursor = resolver.query(item, new String[] {column}, null, null, null)) {
            if (cursor != null && cursor.getCount()==1 && cursor.moveToFirst()) {
                String value = cursor.getString(0);
                if (value != null && !value.isEmpty()) return value;
            }
        }
        throw new IOException("Missing pending download metadata");
    }

    private static String shorten(String name, int bytes) {
        int end = 0;
        while (end < name.length()) {
            int codePoint = name.codePointAt(end);
            bytes -= codePoint < 0x80 ? 1 : codePoint < 0x800 ? 2 : codePoint < 0x10000 ? 3 : 4;
            if (bytes < 0) break;
            end += Character.charCount(codePoint);
        }
        return name.substring(0, end).replaceAll("[. ]+$", "");
    }

    private static final class Failure extends IOException {
        final String status;

        Failure(String status, String error) {
            super(error);
            this.status = status;
        }
    }
}
