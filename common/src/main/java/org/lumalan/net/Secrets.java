package org.lumalan.net;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Base64;
public final class Secrets {
    private static final SecureRandom RANDOM=new SecureRandom();
    public static String random(int bytes){byte[] b=new byte[bytes];RANDOM.nextBytes(b);return Base64.getUrlEncoder().withoutPadding().encodeToString(b);}
    public static String code(){return String.format(java.util.Locale.ROOT,"%08d",RANDOM.nextInt(100_000_000));}
    public static String sha(String str){try{return Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(str.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
    public static String fingerprint(byte[] key){try{return Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(key)).substring(0,16);}catch(Exception e){throw new IllegalStateException(e);}}
    public static boolean same(String a,String b){return a!=null&&b!=null&&MessageDigest.isEqual(a.getBytes(StandardCharsets.US_ASCII),b.getBytes(StandardCharsets.US_ASCII));}
    public static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte x:b)s.append(String.format(java.util.Locale.ROOT,"%02x",x&255));return s.toString();}
}
