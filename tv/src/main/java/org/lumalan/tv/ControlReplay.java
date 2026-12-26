package org.lumalan.tv;
import java.util.*;
import java.util.function.LongSupplier;
import org.lumalan.net.Secrets;
/** Server-issued, scope-and-action-bound one-time challenge. Expired or consumed challenges never dispatch. */
final class ControlReplay {
    private static final int MAX=64;private static final long TTL=5000;
    private static final class Entry{final String owner,action;final long expiry;Entry(String owner,String action,long expiry){this.owner=owner;this.action=action;this.expiry=expiry;}}
    private final Map<String,Entry> pending=new HashMap<>(); private final LongSupplier clock; ControlReplay(LongSupplier clock){this.clock=Objects.requireNonNull(clock);}
    private void prune(long now){pending.entrySet().removeIf(e->e.getValue().expiry<=now);}
    synchronized String issue(String bearer,String action){
        if(bearer==null||action==null||!action.matches("back|forward|toggle|up|down"))return null;
        long now=clock.getAsLong();prune(now);if(pending.size()>=MAX)return null;
        String challenge=Secrets.random(24);pending.put(challenge,new Entry(Secrets.sha("control-owner\n"+bearer),action,now+TTL));return challenge;
    }
    synchronized boolean consume(String bearer,String action,String challenge){
        if(bearer==null||action==null||challenge==null||!challenge.matches("[A-Za-z0-9_-]{32}"))return false;
        long now=clock.getAsLong();prune(now);Entry entry=pending.get(challenge);
        if(entry==null||!Secrets.same(entry.owner,Secrets.sha("control-owner\n"+bearer))||!entry.action.equals(action))return false;pending.remove(challenge);return true;
    }
}

