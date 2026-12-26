package org.lumalan.phone;
import android.content.*;
import org.json.JSONObject;
import org.lumalan.net.*;
import java.util.*;
final class PairedTv {
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("public_lan_peer_v1",Context.MODE_PRIVATE);}
    static long generation(Context c){return prefs(c).getLong("generation",0);}
    static synchronized boolean save(Context c,long expected,String host,String identity,String pin,String pairingId,JSONObject grants)throws Exception{
        if(generation(c)!=expected||LocalAddress.parse(host)==null||identity==null||!identity.matches("[A-Za-z0-9_-]{200,800}")||pin==null||!pin.matches("[a-f0-9]{64}")||pairingId==null||!pairingId.matches("[A-Za-z0-9_-]{16}")||grants.length()<1||grants.length()>3)return false;
        Map<String,String> sealed=new HashMap<>();Iterator<String> keys=grants.keys();while(keys.hasNext()){String scope=keys.next(),token=grants.getString(scope);if(!Protocol.purpose(scope)||!token.matches("[A-Za-z0-9_-]{43}"))return false;String enc=TvCredentialVault.seal(token,"LumaLAN:"+scope+":"+identity);if(enc==null)return false;sealed.put(scope,enc);}
        SharedPreferences.Editor e=prefs(c).edit().clear().putLong("generation",expected+1).putString("host",host).putString("identity",identity).putString("pin",pin).putString("pairing_id",pairingId);
        for(Map.Entry<String,String> entry:sealed.entrySet())e.putString("grant_"+entry.getKey(),entry.getValue());return e.commit();
    }
    static String knownIdentity(Context c,String base){return base!=null&&base.equals(WidgetLink.target(c))?prefs(c).getString("identity",null):null;}
    static String pin(Context c,String base){return knownIdentity(c,base)==null?null:prefs(c).getString("pin",null);}
    static boolean isKnown(Context c,String base){return knownIdentity(c,base)!=null&&pin(c,base)!=null;}
    static String grant(Context c,String base,String purpose){
        String scope=purpose!=null&&purpose.startsWith("tls_")?purpose.substring(4):purpose,identity=knownIdentity(c,base);if(identity==null||!Protocol.purpose(scope))return null;
        String raw=TvCredentialVault.open(prefs(c).getString("grant_"+scope,null),"LumaLAN:"+scope+":"+identity);return raw!=null&&raw.matches("[A-Za-z0-9_-]{43}")?raw:null;
    }
    static void forgetGrant(Context c,String purpose){String scope=purpose!=null&&purpose.startsWith("tls_")?purpose.substring(4):purpose;if(Protocol.purpose(scope))prefs(c).edit().remove("grant_"+scope).apply();}
    static synchronized boolean forget(Context c){long n=generation(c);return prefs(c).edit().clear().putLong("generation",n+1).commit();}
    static String resolve(Context c,String base){if(!isKnown(c,base))return null;try{return LanNetwork.select(c).permits(c,WidgetLink.host(base))?base:null;}catch(Exception e){return null;}}
    static boolean verifyCurrent(Context c,String base){try{SecureLink link=SecureLink.discover(c,base);java.net.HttpURLConnection h=link.open(c,"/secure/capabilities");try{h.setRequestMethod("GET");return SecureLink.read(h).optBoolean("unifiedLanTransfers");}finally{h.disconnect();}}catch(Exception e){return false;}}
}
