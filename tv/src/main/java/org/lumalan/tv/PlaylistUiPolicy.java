package org.lumalan.tv;
final class PlaylistUiPolicy {
 static boolean controlsVisible(String mime){return mime!=null&&!mime.startsWith("video/");}
 static int videoDirection(boolean left,int position,int count){return left?(position>0?-1:0):(position+1<count?1:0);}
 static boolean renderingStarted(int event,int actualRenderingEvent,int generation,int current,boolean finishing){return event==actualRenderingEvent&&generation==current&&!finishing;}
}
