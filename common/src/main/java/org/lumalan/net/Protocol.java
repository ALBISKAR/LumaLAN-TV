package org.lumalan.net;
import java.util.*;
public final class Protocol {
    public static final int DISCOVERY_PORT=18080,TLS_PORT=18443;
    public static String discoveryAuthority(String host){return host+":"+DISCOVERY_PORT;}
    public static String bindingMessage(String nonce,String host,String pin){return "LumaLAN TLS binding v1\n"+nonce+"\n"+host+":"+TLS_PORT+"\n"+pin;}
    public static final String FILES="files",SHOW="show_save",CONTROL="control";
    public static boolean purpose(String p){return FILES.equals(p)||SHOW.equals(p)||CONTROL.equals(p);}
    public static boolean transferPurpose(String p){return FILES.equals(p)||SHOW.equals(p);}
    public static boolean transfer(String r){return r!=null&&Arrays.asList("/secure/session","/secure/prepare","/secure/prepare-status","/secure/upload","/secure/status","/secure/commit","/secure/complete","/secure/cancel").contains(r);}
    public static boolean control(String r){return r!=null&&Arrays.asList("/secure/control/back","/secure/control/forward","/secure/control/toggle","/secure/control/up","/secure/control/down").contains(r);}
    public static boolean allowed(String r){return "/secure/capabilities".equals(r)||"/secure/pair".equals(r)||"/secure/control/challenge".equals(r)||transfer(r)||control(r);}
}
