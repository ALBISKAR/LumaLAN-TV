package org.lumalan.tv;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.security.*;
import java.security.cert.X509Certificate;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.net.ssl.*;
import javax.security.auth.x500.X500Principal;
import org.json.JSONObject;
import org.lumalan.net.Secrets;
import org.lumalan.net.Protocol;
final class ReceiverIdentity {
    private static final String ID="lumalan-identity-v1",TLS="lumalan-tls-v1";
    final PrivateKey privateKey;final String publicKey,id,pin;final SSLContext tls;
    private ReceiverIdentity(PrivateKey k,String pub,String id,String pin,SSLContext tls){privateKey=k;publicKey=pub;this.id=id;this.pin=pin;this.tls=tls;}
    static ReceiverIdentity create()throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(!ks.containsAlias(ID)){KeyPairGenerator gen=KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA,"AndroidKeyStore");gen.initialize(new KeyGenParameterSpec.Builder(ID,KeyProperties.PURPOSE_SIGN|KeyProperties.PURPOSE_VERIFY).setKeySize(2048).setDigests(KeyProperties.DIGEST_SHA256).setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1).build());gen.generateKeyPair();}
        if(!ks.containsAlias(TLS)){KeyPairGenerator gen=KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC,"AndroidKeyStore");gen.initialize(new KeyGenParameterSpec.Builder(TLS,KeyProperties.PURPOSE_SIGN|KeyProperties.PURPOSE_VERIFY).setAlgorithmParameterSpec(new java.security.spec.ECGenParameterSpec("secp256r1")).setDigests(KeyProperties.DIGEST_NONE,KeyProperties.DIGEST_SHA256,KeyProperties.DIGEST_SHA384,KeyProperties.DIGEST_SHA512).setCertificateSubject(new X500Principal("CN=LumaLAN TV")).setCertificateNotAfter(new java.util.Date(System.currentTimeMillis()+10L*365*24*60*60*1000)).build());gen.generateKeyPair();}
        byte[] pub=ks.getCertificate(ID).getPublicKey().getEncoded();PrivateKey signing=(PrivateKey)ks.getKey(ID,null),leafKey=(PrivateKey)ks.getKey(TLS,null);X509Certificate cert=(X509Certificate)ks.getCertificate(TLS);cert.checkValidity();
        byte[] probe=new byte[32];new SecureRandom().nextBytes(probe);Signature raw=Signature.getInstance("NONEwithECDSA");raw.initSign(leafKey);raw.update(probe);byte[] signature=raw.sign();Signature verify=Signature.getInstance("NONEwithECDSA");verify.initVerify(cert.getPublicKey());verify.update(probe);if(!verify.verify(signature))throw new GeneralSecurityException("TLS unavailable");
        X509KeyManager km=new X509KeyManager(){public String[] getClientAliases(String t,Principal[] a){return null;}public String chooseClientAlias(String[] t,Principal[] a,java.net.Socket s){return null;}public String[] getServerAliases(String t,Principal[] a){return t!=null&&t.startsWith("EC")?new String[]{TLS}:null;}public String chooseServerAlias(String t,Principal[] a,java.net.Socket s){return t!=null&&t.startsWith("EC")?TLS:null;}public X509Certificate[] getCertificateChain(String a){return TLS.equals(a)?new X509Certificate[]{cert}:null;}public PrivateKey getPrivateKey(String a){return TLS.equals(a)?leafKey:null;}};
        SSLContext context=SSLContext.getInstance("TLSv1.2");context.init(new KeyManager[]{km},null,new SecureRandom());
        return new ReceiverIdentity(signing,Base64.getUrlEncoder().withoutPadding().encodeToString(pub),Secrets.fingerprint(pub),Secrets.hex(MessageDigest.getInstance("SHA-256").digest(cert.getEncoded())),context);
    }
    JSONObject proof(String nonce,String host)throws Exception{
        if(nonce==null||!nonce.matches("[A-Za-z0-9_-]{22}"))throw new GeneralSecurityException("invalid nonce");
        Signature sig=Signature.getInstance("SHA256withRSA");sig.initSign(privateKey);sig.update(Protocol.bindingMessage(nonce,host,pin).getBytes(StandardCharsets.UTF_8));
        return new JSONObject().put("ok",true).put("identity",publicKey).put("pin",pin).put("port",Protocol.TLS_PORT).put("proof",Base64.getUrlEncoder().withoutPadding().encodeToString(sig.sign()));
    }
}
