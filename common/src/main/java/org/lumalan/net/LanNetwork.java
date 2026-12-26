package org.lumalan.net;
import android.content.Context;
import android.net.*;
import java.io.IOException;
import java.net.*;
import java.util.Objects;
/** Exactly one active private IPv4 Wi-Fi/Ethernet interface. No default-network or DNS fallback. */
public final class LanNetwork {
    public final Network network;public final InetAddress address;public final int prefix;public final String host;
    private LanNetwork(Network n,InetAddress a,int p){network=n;address=a;prefix=p;host=a.getHostAddress();}
    public static LanNetwork select(Context c)throws IOException{
        ConnectivityManager manager=(ConnectivityManager)c.getSystemService(Context.CONNECTIVITY_SERVICE);if(manager==null)throw new IOException("LAN unavailable");
        LanNetwork chosen=null;
        try{for(Network n:manager.getAllNetworks()){
            NetworkCapabilities caps=manager.getNetworkCapabilities(n);LinkProperties props=manager.getLinkProperties(n);
            if(caps!=null&&caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN))throw new IOException("VPN active; LAN blocked");
            if(caps==null||props==null||caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)||!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)||!(caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)||caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)))continue;
            for(LinkAddress l:props.getLinkAddresses()){InetAddress a=l.getAddress();int p=l.getPrefixLength();if(!(a instanceof Inet4Address)||LocalAddress.parse(a.getHostAddress())==null||p<8||p>30)continue;
                if(chosen!=null)throw new IOException("ambiguous LAN interfaces");chosen=new LanNetwork(n,a,p);
            }
        }}catch(RuntimeException e){throw new IOException("LAN unavailable",e);}
        if(chosen==null)throw new IOException("No private Wi-Fi/Ethernet LAN");return chosen;
    }
    public boolean current(Context c){try{LanNetwork now=select(c);return network.equals(now.network)&&address.equals(now.address)&&prefix==now.prefix;}catch(Exception e){return false;}}
    public boolean permits(Context c,String remote){return current(c)&&LocalAddress.peer(host,prefix,remote);}
    public boolean permits(Context c,Socket socket){return socket!=null&&address.equals(socket.getLocalAddress())&&socket.getInetAddress()!=null&&permits(c,socket.getInetAddress().getHostAddress());}
    public HttpURLConnection open(Context c,String peer,int port,String path,boolean tls)throws IOException{
        if(!tls||!permits(c,peer)||port!=Protocol.TLS_PORT||!Protocol.allowed(path)||path==null||!path.startsWith("/")||path.startsWith("//")||path.contains("#")||path.contains("\\")||path.contains("..")||path.contains("\r")||path.contains("\n"))throw new IOException("LAN endpoint denied");
        URL url=new URL("https://"+peer+":"+port+path);
        if(!peer.equals(url.getHost())||url.getPort()!=port||url.getUserInfo()!=null||url.getRef()!=null)throw new IOException("endpoint changed");
        URLConnection connection=network.openConnection(url,java.net.Proxy.NO_PROXY);if(!(connection instanceof HttpURLConnection))throw new IOException("invalid transport");
        HttpURLConnection h=(HttpURLConnection)connection;h.setInstanceFollowRedirects(false);h.setUseCaches(false);h.setConnectTimeout(5000);h.setReadTimeout(15000);return h;
    }
}
