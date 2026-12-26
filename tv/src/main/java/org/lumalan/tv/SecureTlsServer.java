package org.lumalan.tv;
import android.content.Context;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.*;
import org.json.JSONObject;
import org.lumalan.net.*;
/** Two local interface-bound listeners: read-only identity proof and pinned TLS exact actions. */
final class SecureTlsServer {
    private static volatile SecureTlsServer active;
    final Context app;final android.app.Service owner;final LanNetwork lan;final ReceiverIdentity identity;final GrantStore grants;final PairWindow pairing=new PairWindow();final ControlReplay replay=new ControlReplay(android.os.SystemClock::elapsedRealtime);
    final ServerSocket discovery;final SSLServerSocket tls;
    final Set<Socket> peers=ConcurrentHashMap.newKeySet();
    final ExecutorService discoveryWorkers=new ThreadPoolExecutor(2,2,0,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<Runnable>(4));
    final ExecutorService workers=new ThreadPoolExecutor(4,4,0,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<Runnable>(8));
    private volatile boolean stopped;
    private SecureTlsServer(Context c)throws Exception{
        app=c.getApplicationContext();owner=c instanceof android.app.Service?(android.app.Service)c:null;lan=LanNetwork.select(app);identity=ReceiverIdentity.create();grants=new GrantStore(app,identity.publicKey);
        ServerSocket d=new ServerSocket();SSLServerSocket s=null;
        try{d.bind(new InetSocketAddress(lan.address,Protocol.DISCOVERY_PORT),8);s=(SSLServerSocket)identity.tls.getServerSocketFactory().createServerSocket();s.setEnabledProtocols(new String[]{"TLSv1.2"});s.setNeedClientAuth(false);s.bind(new InetSocketAddress(lan.address,Protocol.TLS_PORT),8);d.setSoTimeout(1000);s.setSoTimeout(1000);SecureQueue.initialize(app);}
        catch(Exception e){try{d.close();}catch(Exception ignored){}if(s!=null)try{s.close();}catch(Exception ignored){}throw e;}
        discovery=d;tls=s;
    }
    static synchronized SecureTlsServer start(Context c)throws Exception{if(active!=null&&!active.stopped){if(active.owner==c)return active;throw new IOException("receiver owner still closing");}if(active!=null){active.close();active=null;}SecureTlsServer s=new SecureTlsServer(c);active=s;new Thread(()->s.accept(s.discovery,false),"lan-proof").start();new Thread(()->s.accept(s.tls,true),"lan-tls").start();return s;}
    static SecureTlsServer current(){SecureTlsServer s=active;return s!=null&&!s.stopped&&s.lan.current(s.app)?s:null;}
    static synchronized void stop(android.app.Service owner){SecureTlsServer s=active;if(s!=null&&s.owner==owner){s.close();active=null;}}
    synchronized void close(){if(stopped)return;stopped=true;pairing.close();try{discovery.close();}catch(Exception ignored){}try{tls.close();}catch(Exception ignored){}for(Socket peer:peers)try{peer.close();}catch(Exception ignored){}discoveryWorkers.shutdownNow();workers.shutdownNow();SecureQueue.shutdown();if(owner instanceof ReceiverService)((ReceiverService)owner).serverClosed();if(owner!=null)owner.stopSelf();}
    private void accept(ServerSocket server,boolean secure){
        try{while(!stopped&&lan.current(app)){try{Socket peer=server.accept();if(!lan.permits(app,peer)){peer.close();continue;}peers.add(peer);try{(secure?workers:discoveryWorkers).execute(()->handle(peer,secure));}catch(RejectedExecutionException e){peers.remove(peer);peer.close();}}catch(SocketTimeoutException e){}}}catch(Exception ignored){}finally{close();}
    }
    private boolean permitted(Socket s){return !stopped&&lan.permits(app,s);}
    private void handle(Socket peer,boolean secure){
        try(Socket s=peer){try{if(!permitted(s))return;s.setSoTimeout(secure?8000:3000);if(secure)((SSLSocket)s).startHandshake();
            InputStream in=new BufferedInputStream(s.getInputStream(),64*1024);
            String[] parts=FileReceive.readLine(in,4096).split(" ",-1);
            if(parts.length!=3||!(parts[2].equals("HTTP/1.1")||parts[2].equals("HTTP/1.0"))||!permitted(s)){respond(s,"400 Bad Request",new JSONObject().put("ok",false));return;}
            String method=parts[0],route=parts[1];
            if(!secure){if(!"GET".equals(method)||!route.matches("/identity\\?nonce=[A-Za-z0-9_-]{22}")){respond(s,"404 Not Found",new JSONObject().put("ok",false));return;}Headers h=new Headers(in);if(h.length!=0){respond(s,"400 Bad Request",new JSONObject().put("ok",false));return;}respond(s,"200 OK",identity.proof(route.substring(16),lan.host));return;}
            if(!Protocol.allowed(route)){respond(s,"404 Not Found",new JSONObject().put("ok",false));return;}
            if(Protocol.transfer(route)){SecureQueue.handle(app,s,in,method,route);return;}
            Headers h=new Headers(in);
            if("/secure/capabilities".equals(route)&&"GET".equals(method)&&h.length==0){respond(s,"200 OK",new JSONObject().put("ok",true).put("version",3).put("files",true).put("showSaveDownloads",true).put("directPendingDownloads",true).put("unifiedLanTransfers",true).put("control",true));return;}
            if("/secure/pair".equals(route)&&"POST".equals(method)){
                JSONObject request=h.json(in);if(request.length()!=1||!request.has("code"))throw new IOException("invalid approval");
                JSONObject issued=pairing.redeem(request.getString("code"),grants);respond(s,"200 OK",issued.put("ok",true).put("identity",identity.publicKey));return;
            }
            if("/secure/control/challenge".equals(route)&&"POST".equals(method)){
                String bearer=h.map.get("authorization");if(!grants.valid(Protocol.CONTROL,bearer)){respond(s,"401 Unauthorized",new JSONObject().put("ok",false));return;}
                JSONObject request=h.json(in);String action=request.optString("action");if(request.length()!=1||!action.matches("back|forward|toggle|up|down"))throw new IOException("invalid action");
                String challenge=replay.issue(bearer,action);if(challenge==null){respond(s,"503 Service Unavailable",new JSONObject().put("ok",false));return;}respond(s,"200 OK",new JSONObject().put("ok",true).put("challenge",challenge));return;
            }
            if(Protocol.control(route)&&"POST".equals(method)){
                if(!grants.valid(Protocol.CONTROL,h.map.get("authorization"))){respond(s,"401 Unauthorized",new JSONObject().put("ok",false));return;}
                String command=route.substring("/secure/control/".length());JSONObject action=h.json(in);if(action.length()!=1||!replay.consume(h.map.get("authorization"),command,action.optString("challenge"))){respond(s,"200 OK",new JSONObject().put("ok",true).put("status","unconfirmed"));return;}
                JSONObject result=MediaPlaylist.control(app,route.substring("/secure/control/".length()),()->permitted(s)&&grants.valid(Protocol.CONTROL,h.map.get("authorization")));
                respond(s,"200 OK",result);return;
            }
            respond(s,"400 Bad Request",new JSONObject().put("ok",false));
        }catch(Exception ignored){try{respond(s,"403 Forbidden",new JSONObject().put("ok",false));}catch(Exception noResponse){}}}catch(Exception ignored){}finally{peers.remove(peer);}
    }
    static boolean local(Socket s){SecureTlsServer r=current();return r!=null&&r.permitted(s);}
    static boolean valid(InetAddress peer,String scope,String header){SecureTlsServer r=current();return r!=null&&peer!=null&&r.lan.permits(r.app,peer.getHostAddress())&&r.grants.valid(scope,header);}
    static void respond(Socket s,String status,JSONObject json)throws IOException{
        byte[] b=json.toString().getBytes(StandardCharsets.UTF_8);OutputStream out=s.getOutputStream();out.write(("HTTP/1.1 "+status+"\r\nContent-Type: application/json\r\nCache-Control: no-store\r\nContent-Length: "+b.length+"\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));out.write(b);out.flush();
    }
    private static final class Headers{
        final Map<String,String> map=new HashMap<>();final long length;
        Headers(InputStream in)throws IOException{int total=0;while(true){String line=FileReceive.readLine(in,4096);total+=line.length()+2;if(total>8192||map.size()>24)throw new IOException("headers");if(line.isEmpty())break;int i=line.indexOf(':');if(i<1||!line.substring(0,i).matches("[A-Za-z0-9-]+"))throw new IOException("header");if(map.put(line.substring(0,i).toLowerCase(Locale.ROOT),line.substring(i+1).trim())!=null)throw new IOException("duplicate");}if(map.containsKey("transfer-encoding")||map.containsKey("expect"))throw new IOException("framing");String len=map.get("content-length");if(len!=null&&!len.matches("[0-9]{1,4}"))throw new IOException("length");length=len==null?0:Long.parseLong(len);if(length>4096)throw new IOException("length");}
        JSONObject json(InputStream in)throws Exception{if(length<1||!map.getOrDefault("content-type","").equalsIgnoreCase("application/json"))throw new IOException("json");byte[] bytes=new byte[(int)length];new DataInputStream(in).readFully(bytes);return new JSONObject(new String(bytes,StandardCharsets.UTF_8));}
    }
}

