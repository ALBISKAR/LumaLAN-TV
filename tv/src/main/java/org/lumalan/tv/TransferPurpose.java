package org.lumalan.tv;
final class TransferPurpose {
    static final String FILES="files",SHOW_SAVE="show_save";
    static boolean valid(String p){return FILES.equals(p)||SHOW_SAVE.equals(p);}
    static boolean displays(String p){return SHOW_SAVE.equals(p);}
    static boolean downloads(String p){return valid(p);}
    static boolean matches(String granted,String requested){return valid(requested)&&requested.equals(granted);}
}
