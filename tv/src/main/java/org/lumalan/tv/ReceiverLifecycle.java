package org.lumalan.tv;

/** Pure owner/generation state. Serial I/O runs separately; no Android or network access. */
final class ReceiverLifecycle {
    enum Phase { STOPPED, STARTING, READY, STOPPING, FAILED }
    private Phase phase=Phase.STOPPED;
    private long generation;
    private Object owner;
    private boolean shutdownStarted;
    synchronized long requestStart(){
        if(!canStart())return 0;
        generation++; phase=Phase.STARTING; return generation;
    }
    synchronized boolean claim(long id,Object candidate){
        if(id==0||id!=generation||candidate==null||owner!=null||phase!=Phase.STARTING)return false;
        owner=candidate;shutdownStarted=false;return true;
    }
    synchronized boolean isOwner(long id,Object candidate){return id!=0&&id==generation&&candidate!=null&&owner==candidate;}
    synchronized boolean mayStart(long id,Object candidate){return isOwner(id,candidate)&&phase==Phase.STARTING;}
    synchronized boolean ready(long id,Object candidate){
        if(!mayStart(id,candidate))return false;
        phase=Phase.READY;return true;
    }
    synchronized boolean requestStop(){return requestStopGeneration()!=0;}
    synchronized long requestStopGeneration(){
        if(!canStop())return 0;
        phase=owner==null?Phase.STOPPED:Phase.STOPPING;return generation;
    }
    synchronized boolean stopFailed(long id){
        if(id==0||id!=generation||owner==null||shutdownStarted||phase!=Phase.STOPPING)return false;
        phase=Phase.FAILED;return true;
    }
    synchronized void requestFailed(long id){
        if(id!=0&&id==generation&&owner==null&&phase==Phase.STARTING)phase=Phase.FAILED;
    }
    synchronized void failed(long id,Object candidate){
        if(isOwner(id,candidate)&&(phase==Phase.STARTING||phase==Phase.READY))phase=Phase.FAILED;
    }
    synchronized boolean beginShutdown(long id,Object candidate){
        if(!isOwner(id,candidate))return false;
        shutdownStarted=true;if(phase!=Phase.FAILED)phase=Phase.STOPPING;
        return true;
    }
    synchronized boolean finished(long id,Object candidate){
        if(!isOwner(id,candidate))return false;
        owner=null;shutdownStarted=false;if(phase!=Phase.FAILED)phase=Phase.STOPPED;return true;
    }
    synchronized Phase phase(){return phase;}
    synchronized boolean canStart(){return owner==null&&(phase==Phase.STOPPED||phase==Phase.FAILED);}
    synchronized boolean canStop(){return phase==Phase.STARTING||phase==Phase.READY||(phase==Phase.FAILED&&owner!=null&&!shutdownStarted);}
}
