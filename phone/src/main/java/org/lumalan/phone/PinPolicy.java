package org.lumalan.phone;
import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import javax.net.ssl.*;
import java.security.GeneralSecurityException;
import java.util.Locale;

/** Exact certificate pin for one already verified private-IP endpoint. No global trust changes. */
public final class PinPolicy implements X509TrustManager, HostnameVerifier {
    private final byte[] pin;
    private final String expectedHost;
    public PinPolicy(String host, byte[] fingerprint) {
        if (!privateAddress(host) || fingerprint == null || fingerprint.length != 32) throw new IllegalArgumentException();
        expectedHost = host; pin = fingerprint.clone();
    }
    static boolean privateAddress(String host) {
        if (host == null || !host.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) return false;
        String[] p=host.split("\\."); int[] a=new int[4];
        for(int i=0;i<4;i++){ if(p[i].length()>1 && p[i].startsWith("0"))return false; a[i]=Integer.parseInt(p[i]); if(a[i]>255)return false; }
        return a[0]==10 || a[0]==192 && a[1]==168 || a[0]==172 && a[1]>=16 && a[1]<=31;
    }
    @Override public void checkClientTrusted(X509Certificate[] chain,String authType) throws CertificateException { throw new CertificateException("Client certificate not supported"); }
    @Override public void checkServerTrusted(X509Certificate[] chain,String authType) throws CertificateException {
        if(chain==null || chain.length!=1 || chain[0]==null || authType==null || authType.isEmpty()) throw new CertificateException("Invalid TV leaf");
        X509Certificate leaf=chain[0]; leaf.checkValidity();
        try {
            byte[] got=MessageDigest.getInstance("SHA-256").digest(leaf.getEncoded());
            if(!MessageDigest.isEqual(pin,got))throw new CertificateException("TV certificate mismatch");
        } catch(GeneralSecurityException e){throw new CertificateException("Unable to verify TV certificate",e);}
    }
    @Override public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
    @Override public boolean verify(String host,SSLSession session){
        if(!expectedHost.equals(host)||session==null)return false;
        try {
            java.security.cert.Certificate[] raw=session.getPeerCertificates();
            if(raw.length!=1 || !(raw[0] instanceof X509Certificate))return false;
            checkServerTrusted(new X509Certificate[]{(X509Certificate)raw[0]},"PIN");
            String protocol=session.getProtocol(); return "TLSv1.2".equals(protocol)||"TLSv1.3".equals(protocol);
        }catch(GeneralSecurityException|SSLPeerUnverifiedException e){return false;}
    }
    public SSLContext context() throws GeneralSecurityException {
        SSLContext context=SSLContext.getInstance("TLSv1.2");
        context.init(null,new TrustManager[]{this},null); return context;
    }
}
