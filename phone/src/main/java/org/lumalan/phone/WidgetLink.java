package org.lumalan.phone;
import android.content.Context;
import java.net.URI;
import org.lumalan.net.LocalAddress;
import org.lumalan.net.Protocol;
final class WidgetLink {
    private WidgetLink(){}
    static String target(Context c){return normalize(PairedTv.prefs(c).getString("host",null));}
    static String normalize(String value){
        if(value==null)return null;if(LocalAddress.parse(value)!=null)return "http://"+Protocol.discoveryAuthority(value);
        try{URI u=new URI(value);String h=u.getHost();return "http".equals(u.getScheme())&&LocalAddress.parse(h)!=null&&u.getPort()==Protocol.DISCOVERY_PORT&&u.getRawUserInfo()==null&&(u.getRawPath()==null||u.getRawPath().isEmpty())&&u.getRawQuery()==null&&u.getRawFragment()==null?"http://"+Protocol.discoveryAuthority(h):null;}catch(Exception e){return null;}
    }
    static String host(String target){String normalized=normalize(target);return normalized==null?null:URI.create(normalized).getHost();}
}
