package org.lumalan.phone;
/** Main's explicit picker/child-result gate and generation-safe transient notice. UI-thread only. */
public final class TransferFlowState {
    private boolean pending;
    private long epoch;
    public boolean begin(){if(pending)return false;pending=true;epoch++;return true;}
    public void end(){pending=false;}
    public boolean pending(){return pending;}
    public void restorePending(boolean value){pending=value;epoch++;}
    public long notice(){return ++epoch;}
    public void clear(){epoch++;}
    public boolean canHide(long generation){return !pending&&generation==epoch;}
    public void close(){pending=false;epoch++;}
}
