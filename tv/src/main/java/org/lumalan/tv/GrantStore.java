package org.lumalan.tv;
import android.content.*;
import java.util.*;
import org.json.JSONObject;
import org.lumalan.net.Protocol;
import org.lumalan.net.Secrets;
/** TV stores only group ID, scope and token digest. All changes are atomic local commits. */
final class GrantStore {
    private final SharedPreferences prefs;private final String identity;
    GrantStore(Context c,String identity){prefs=c.getSharedPreferences("public_lan_grants_v1",Context.MODE_PRIVATE);this.identity=identity;}
    private String hash(String purpose,String token){return purpose+":"+Secrets.sha("LumaLAN grant v1\n"+identity+"\n"+purpose+"\n"+token);}
    private Set<String> records(){return Secrets.same(identity,prefs.getString("identity",null))?new HashSet<>(prefs.getStringSet("grants",Collections.emptySet())):new HashSet<>();}
    synchronized boolean valid(String purpose,String header){
        if(!Protocol.purpose(purpose)||header==null||!header.matches("Bearer [A-Za-z0-9_-]{43}"))return false;
        String expected=hash(purpose,header.substring(7));boolean yes=false;for(String line:records()){int at=line.indexOf(':');if(at==16)yes|=Secrets.same(expected,line.substring(at+1));}return yes;
    }
    synchronized JSONObject issue(Set<String> scopes)throws Exception{
        if(scopes==null||scopes.isEmpty())throw new IllegalArgumentException();Set<String> existing=records();Set<String> groups=new HashSet<>();for(String line:existing){int at=line.indexOf(':');if(at==16)groups.add(line.substring(0,at));}if(groups.size()>=8)throw new IllegalStateException("pairing limit");
        String group=Secrets.random(12);if(groups.contains(group))throw new IllegalStateException();JSONObject tokens=new JSONObject();
        for(String scope:scopes){if(!Protocol.purpose(scope))throw new IllegalArgumentException();String token=Secrets.random(32);if(!existing.add(group+":"+hash(scope,token)))throw new IllegalStateException();tokens.put(scope,token);}
        if(!prefs.edit().putString("identity",identity).putStringSet("grants",existing).commit())throw new IllegalStateException("grant storage");return new JSONObject().put("pairingId",group).put("grants",tokens);
    }
    synchronized String[] pairings(){Set<String> groups=new TreeSet<>();for(String line:records()){int at=line.indexOf(':');if(at==16&&line.substring(0,at).matches("[A-Za-z0-9_-]{16}"))groups.add(line.substring(0,at));}return groups.toArray(new String[0]);}
    synchronized boolean revoke(String group){if(group==null||!group.matches("[A-Za-z0-9_-]{16}"))return false;Set<String> data=records();boolean removed=data.removeIf(x->x.startsWith(group+":"));return removed&&prefs.edit().putStringSet("grants",data).commit();}
    synchronized boolean revokeAll(){return prefs.edit().remove("grants").remove("identity").commit();}
}
