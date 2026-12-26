package org.lumalan.tv;
import java.io.*;
import java.security.*;
import java.util.regex.Pattern;
final class PublishedFileIntegrity {
 interface Guard {void check(long bytes)throws IOException;}
 static String readback(InputStream in,long length,String expected,Guard guard)throws IOException{
  if(length<0||expected==null||!expected.matches("[a-f0-9]{64}"))throw new IOException("invalid_expected_digest");
  try{
   MessageDigest sha=MessageDigest.getInstance("SHA-256");byte[] b=new byte[512*1024];long read=0;
   while(read<length){guard.check(read);int n=in.read(b,0,(int)Math.min(b.length,length-read));if(n<0)throw new EOFException("short_readback");if(n==0)throw new IOException("stalled_readback");sha.update(b,0,n);read+=n;}
   guard.check(read);if(in.read()!=-1)throw new IOException("long_readback");String actual=TransferLedger.hex(sha.digest());
   if(!MessageDigest.isEqual(actual.getBytes(java.nio.charset.StandardCharsets.US_ASCII),expected.getBytes(java.nio.charset.StandardCharsets.US_ASCII)))throw new IOException("readback_hash_mismatch");
   return actual;
  }catch(NoSuchAlgorithmException e){throw new IOException(e);}
 }
 static boolean allowedName(String requested,String actual){
  if(requested==null||actual==null)return false;if(requested.equals(actual))return true;
  int dot=requested.lastIndexOf('.');String stem=dot>0?requested.substring(0,dot):requested,ext=dot>0?requested.substring(dot):"";
  return actual.matches(Pattern.quote(stem)+" \\([1-9][0-9]*\\)"+Pattern.quote(ext));
 }
 static boolean allowedName(String requested,String actual,String extension){
  if(allowedName(requested,actual))return true;
  return requested!=null&&requested.lastIndexOf('.')<0&&extension!=null&&extension.matches("[A-Za-z0-9]{1,16}")&&allowedName(requested+"."+extension,actual);
 }
 static boolean usableVideoMetadata(String hasVideo,String duration){
  if(!"yes".equalsIgnoreCase(hasVideo))return false;
  try{return Long.parseLong(duration)>0;}catch(Exception e){return false;}
 }
}
