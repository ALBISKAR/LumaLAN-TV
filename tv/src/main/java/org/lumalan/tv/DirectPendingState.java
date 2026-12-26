package org.lumalan.tv;
import java.io.IOException;
/** Exactly one body write, independent verification, then one publication. */
final class DirectPendingState {
 enum Phase { RESERVED, WRITING, WRITTEN, VERIFIED, PUBLISHED, ABORTED }
 private Phase phase=Phase.RESERVED;
 synchronized Phase phase(){return phase;}
 private void transition(Phase expected,Phase next)throws IOException{if(phase!=expected)throw new IOException("pending_state");phase=next;}
 synchronized void beginWrite()throws IOException{transition(Phase.RESERVED,Phase.WRITING);}
 synchronized void written()throws IOException{transition(Phase.WRITING,Phase.WRITTEN);}
 synchronized void verified()throws IOException{transition(Phase.WRITTEN,Phase.VERIFIED);}
 synchronized void published()throws IOException{transition(Phase.VERIFIED,Phase.PUBLISHED);}
 synchronized boolean abort(){if(phase==Phase.PUBLISHED||phase==Phase.ABORTED)return false;phase=Phase.ABORTED;return true;}
}
