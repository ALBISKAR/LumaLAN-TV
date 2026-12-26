package org.lumalan.phone;
/** Selection actions reset after terminal outcomes; a possible prior body
 * requires a deliberate new send rather than automatic duplicate upload. */
final class TransferUiState {
    static final long TERMINAL_MS=7000L;
    private boolean active,confirmation;
    boolean begin(){if(active||confirmation)return false;active=true;return true;}
    void terminal(boolean mayHaveSent){active=false;confirmation=mayHaveSent;}
    boolean confirmationRequired(){return confirmation;}
    void confirmNewSend(){if(!active)confirmation=false;}
    boolean choices(boolean ready,boolean supported,boolean checking){return ready&&supported&&!checking&&!active;}
}
