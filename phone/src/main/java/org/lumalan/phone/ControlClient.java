package org.lumalan.phone;
import android.content.Context;
import java.net.HttpURLConnection;
import org.json.JSONObject;
import org.lumalan.net.Protocol;
final class ControlClient {
    static String request(Context c,String action){
        String route="/secure/control/"+action;if(!Protocol.control(route))return "unsupported";
        String base=WidgetLink.target(c),token=PairedTv.grant(c,base,Protocol.CONTROL);if(base==null||token==null)return "pair";
        try{SecureLink link=SecureLink.discover(c,base);JSONObject ready=post(c,link,"/secure/control/challenge",token,new JSONObject().put("action",action));String challenge=ready.getString("challenge");if(!challenge.matches("[A-Za-z0-9_-]{32}"))return "unconfirmed";
            String state=post(c,link,route,token,new JSONObject().put("challenge",challenge)).optString("status");return state.matches("requested|unsupported|unconfirmed")?state:"unconfirmed";
        }catch(Exception e){return "unconfirmed";} // Never retry a possibly dispatched action.
    }
    private static JSONObject post(Context c,SecureLink link,String route,String token,JSONObject body)throws Exception{
        HttpURLConnection h=link.open(c,route);try{h.setConnectTimeout(1500);h.setReadTimeout(2500);h.setRequestMethod("POST");h.setRequestProperty("Authorization","Bearer "+token);byte[] data=body.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);h.setDoOutput(true);h.setFixedLengthStreamingMode(data.length);h.setRequestProperty("Content-Type","application/json");try(java.io.OutputStream out=h.getOutputStream()){out.write(data);}return SecureLink.read(h);}finally{h.disconnect();}
    }
    static int label(String status){if("requested".equals(status))return R.string.control_requested;if("unsupported".equals(status))return R.string.control_unsupported;if("pair".equals(status))return R.string.control_pair;return R.string.control_unconfirmed;}
}
