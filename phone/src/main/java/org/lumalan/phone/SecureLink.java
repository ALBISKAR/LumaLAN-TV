package org.lumalan.phone;
import android.content.Context;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;
import javax.net.ssl.*;
import org.json.JSONObject;
import org.lumalan.net.*;
/** Known identity + exact pinned TLS + selected LAN. Discovery is read-only and contains no secrets. */
final class SecureLink {
    static final class HttpFailure extends IOException{final int status;HttpFailure(int status){super("TV rejected request");this.status=status;}}
    static final class IdentityMismatch extends IOException{IdentityMismatch(){super("TV identity not verified");}}
    final String base,identity,host,certificatePin;private final LanNetwork lan;private final PinPolicy policy;private final SSLSocketFactory factory;
    private SecureLink(LanNetwork lan,String host,String identity,String pin)throws Exception{
        this.lan=lan;this.host=host;this.base=WidgetLink.normalize(host);this.identity=identity;this.certificatePin=pin;
        if(base==null||identity==null||pin==null||!pin.matches("[a-f0-9]{64}"))throw new IdentityMismatch();byte[] bytes=new byte[32];for(int i=0;i<32;i++)bytes[i]=(byte)Integer.parseInt(pin.substring(i*2,i*2+2),16);policy=new PinPolicy(host,bytes);factory=policy.context().getSocketFactory();
    }
    static SecureLink discover(Context c,String base)throws Exception{String host=WidgetLink.host(base),identity=PairedTv.knownIdentity(c,base),pin=PairedTv.pin(c,base);LanNetwork lan=LanNetwork.select(c);if(host==null||identity==null||pin==null||!lan.permits(c,host))throw new IdentityMismatch();return new SecureLink(lan,host,identity,pin);}
    HttpsURLConnection open(Context c,String route)throws Exception{
        if(!base.equals(WidgetLink.target(c))||!identity.equals(PairedTv.knownIdentity(c,base))||!certificatePin.equals(PairedTv.pin(c,base))||"/secure/pair".equals(route)||!Protocol.allowed(route))throw new IdentityMismatch();
        return tls(c,route);
    }
    private HttpsURLConnection tls(Context c,String route)throws Exception{
        if(!Protocol.allowed(route))throw new IOException("route denied");
        HttpURLConnection h=lan.open(c,host,Protocol.TLS_PORT,route,true);if(!(h instanceof HttpsURLConnection))throw new IOException("TLS required");
        HttpsURLConnection secure=(HttpsURLConnection)h;secure.setSSLSocketFactory(factory);secure.setHostnameVerifier(policy);secure.setInstanceFollowRedirects(false);return secure;
    }
    static boolean pair(Context c,long expected,String host,String displayedId,String code,java.util.function.BooleanSupplier gate)throws Exception{
        if(gate==null||!gate.getAsBoolean()||LocalAddress.parse(host)==null||displayedId==null||!displayedId.matches("[A-Za-z0-9_-]{16}")||code==null||!code.matches("[0-9]{8}")||PairedTv.generation(c)!=expected)throw new IdentityMismatch();
        LanNetwork lan=LanNetwork.select(c);if(!lan.permits(c,host))throw new IdentityMismatch();
        String nonce=Secrets.random(16);JSONObject binding=proof(c,lan,host,nonce);
        String identity=binding.getString("identity"),pin=binding.getString("pin");
        if(!identity.matches("[A-Za-z0-9_-]{200,800}")||!pin.matches("[a-f0-9]{64}")||binding.getInt("port")!=Protocol.TLS_PORT)throw new IdentityMismatch();
        PublicKey key=KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(Base64.getUrlDecoder().decode(identity)));
        if(!Secrets.same(displayedId,Secrets.fingerprint(key.getEncoded())))throw new IdentityMismatch();
        Signature sig=Signature.getInstance("SHA256withRSA");sig.initVerify(key);sig.update(Protocol.bindingMessage(nonce,host,pin).getBytes(StandardCharsets.UTF_8));if(!sig.verify(Base64.getUrlDecoder().decode(binding.getString("proof"))))throw new IdentityMismatch();
        if(!gate.getAsBoolean()||PairedTv.generation(c)!=expected||!lan.permits(c,host))throw new IdentityMismatch();
        SecureLink link=new SecureLink(lan,host,identity,pin);HttpsURLConnection conn=link.tls(c,"/secure/pair");
        try{conn.setRequestMethod("POST");byte[] bytes=new JSONObject().put("code",code).toString().getBytes(StandardCharsets.UTF_8);conn.setDoOutput(true);conn.setFixedLengthStreamingMode(bytes.length);conn.setRequestProperty("Content-Type","application/json");
            if(!gate.getAsBoolean()||PairedTv.generation(c)!=expected||!lan.permits(c,host))throw new IdentityMismatch();try(OutputStream out=conn.getOutputStream()){out.write(bytes);}
            JSONObject result=read(conn);if(!identity.equals(result.getString("identity")))throw new IdentityMismatch();return gate.getAsBoolean()&&PairedTv.save(c,expected,host,identity,pin,result.getString("pairingId"),result.getJSONObject("grants"));
        }finally{conn.disconnect();}
    }
    private static JSONObject proof(Context c,LanNetwork lan,String host,String nonce)throws Exception{
        if(!lan.permits(c,host))throw new IdentityMismatch();try(Socket socket=lan.network.getSocketFactory().createSocket()){
            socket.connect(new InetSocketAddress(LocalAddress.address(host),Protocol.DISCOVERY_PORT),5000);socket.setSoTimeout(5000);if(!lan.permits(c,host)||!socket.getInetAddress().equals(LocalAddress.address(host)))throw new IdentityMismatch();
            byte[] request=("GET /identity?nonce="+nonce+" HTTP/1.1\r\nHost: "+Protocol.discoveryAuthority(host)+"\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII);OutputStream out=socket.getOutputStream();out.write(request);out.flush();
            DataInputStream in=new DataInputStream(new BufferedInputStream(socket.getInputStream()));if(!line(in,1024).equals("HTTP/1.1 200 OK"))throw new IdentityMismatch();Map<String,String> headers=new HashMap<>();int total=0;while(true){String x=line(in,2048);total+=x.length()+2;if(total>8192||headers.size()>24)throw new IOException("headers");if(x.isEmpty())break;int colon=x.indexOf(':');if(colon<1||headers.put(x.substring(0,colon).toLowerCase(Locale.ROOT),x.substring(colon+1).trim())!=null)throw new IOException("header");}
            String len=headers.get("content-length");if(len==null||!len.matches("[0-9]{1,5}")||headers.containsKey("transfer-encoding"))throw new IOException("framing");int n=Integer.parseInt(len);if(n<1||n>16384)throw new IOException("length");byte[] payload=new byte[n];in.readFully(payload);JSONObject j=new JSONObject(new String(payload,StandardCharsets.UTF_8));if(!j.optBoolean("ok"))throw new IdentityMismatch();return j;
        }
    }
    private static String line(InputStream in,int max)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();for(int i=0;i<max;i++){int b=in.read();if(b<0)throw new EOFException();if(b=='\r'){if(in.read()!='\n')throw new IOException("framing");return out.toString("US-ASCII");}if(b=='\n'||b<32||b>126)throw new IOException("framing");out.write(b);}throw new IOException("line");}
    static JSONObject read(HttpURLConnection c)throws Exception{int status=c.getResponseCode();if(status!=200)throw new HttpFailure(status);try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[1024];int n;while((n=in.read(b))!=-1){if(out.size()+n>65536)throw new IOException("response too large");out.write(b,0,n);}JSONObject j=new JSONObject(out.toString("UTF-8"));if(!Boolean.TRUE.equals(j.opt("ok")))throw new IOException("TV did not confirm");return j;}}
}
