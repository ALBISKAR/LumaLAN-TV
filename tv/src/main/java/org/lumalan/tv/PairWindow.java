package org.lumalan.tv;
import android.os.SystemClock;
import java.util.*;
import org.json.JSONObject;
import org.lumalan.net.PairApproval;
/** Only the native local TV screen can open an approval. */
final class PairWindow {
 private final PairApproval state=new PairApproval(SystemClock::elapsedRealtime);
 synchronized String open(Set<String> allowed){return state.open(allowed);}
 synchronized boolean active(){return state.active();}
 synchronized void close(){state.close();}
 synchronized JSONObject redeem(String entered,GrantStore grants)throws Exception{return grants.issue(state.redeem(entered));}
}
