package org.lumalan.phone;
/** Non-exported entrypoint reachable only from the user's in-app picker action. */
public final class InternalShareActivity extends ShareActivity {
    @Override int internalMode(){return getIntent().getBooleanExtra("internal_show",false)?2:1;}
}
