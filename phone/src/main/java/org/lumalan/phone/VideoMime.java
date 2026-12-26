package org.lumalan.phone;
/** Only supported, verified-by-provider or probed media is offered for SHOW. */
final class VideoMime {
    static boolean supportedVideo(String mime){return "video/mp4".equals(mime)||"video/webm".equals(mime)||"video/3gpp".equals(mime)||"video/x-matroska".equals(mime);}
    static boolean supportedShow(String mime){return supportedVideo(mime)||"image/jpeg".equals(mime)||"image/png".equals(mime)||"image/webp".equals(mime)||"image/gif".equals(mime);}
    private static boolean generic(String mime){return mime==null||mime.isEmpty()||"application/octet-stream".equals(mime)||"video/*".equals(mime)||"*/*".equals(mime);}
    static String extension(String name){if(name==null)return null;int dot=name.lastIndexOf('.');if(dot<0)return null;switch(name.substring(dot+1).toLowerCase(java.util.Locale.ROOT)){case "mp4":case "m4v":return "video/mp4";case "webm":return "video/webm";case "3gp":case "3gpp":return "video/3gpp";case "mkv":return "video/x-matroska";default:return null;}}
    static boolean needsProbe(String name,String mime,String selectedType){return generic(mime)&&(extension(name)!=null||selectedType!=null&&selectedType.startsWith("video/"));}
    static String normalize(String name,String mime,boolean hasVideo,String probedMime){
        if(!generic(mime))return mime; // never spoof a declared unsupported MIME
        if(!hasVideo)return "application/octet-stream";
        if(supportedVideo(probedMime))return probedMime;
        if(!generic(probedMime))return "application/octet-stream";
        String byExtension=extension(name);return byExtension==null?"application/octet-stream":byExtension;
    }
}
