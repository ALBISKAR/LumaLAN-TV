package org.lumalan.phone;
import android.content.Context;
import android.content.pm.*;
import android.net.Uri;
/** Strict system local providers. No unknown/cloud provider reads or external URLs. */
final class LocalContent {
    static boolean allowed(Context c,Uri uri){
        if(uri==null||!"content".equals(uri.getScheme())||uri.getUserInfo()!=null)return false;String authority=uri.getAuthority();
        if(!"com.android.externalstorage.documents".equals(authority)&&!"com.android.providers.downloads.documents".equals(authority)&&!"com.android.providers.media.documents".equals(authority)&&!"media".equals(authority))return false;
        if("media".equals(authority)){java.util.List<String> path=uri.getPathSegments();if(path.size()<3||!("external".equals(path.get(0))||"external_primary".equals(path.get(0))||"internal".equals(path.get(0)))||!path.get(path.size()-1).matches("[1-9][0-9]*")||!java.util.Arrays.asList("images","video","audio","file","downloads").contains(path.get(1)))return false;}
        try{ProviderInfo provider=c.getPackageManager().resolveContentProvider(authority,0);ApplicationInfo app=provider==null?null:provider.applicationInfo;return provider!=null&&provider.enabled&&app!=null&&app.enabled&&(app.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0;}catch(RuntimeException denied){return false;}
    }
}
