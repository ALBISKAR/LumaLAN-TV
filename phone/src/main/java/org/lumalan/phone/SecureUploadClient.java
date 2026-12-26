package org.lumalan.phone;
import java.io.IOException;
import org.json.JSONObject;
/** One common file body/commit engine for external sharing, in-app files/photos,
 * and immediate-video durable storage. Never replay a body or commit. */
final class SecureUploadClient {
    interface Control {JSONObject request(String route,String item,String token,JSONObject data)throws Exception;}
    static final class DisplayFailure extends IOException{final String reason;DisplayFailure(String reason){super("display_failed");this.reason=reason;}}
    static final class Unknown extends IOException {Unknown(){super("receipt_unconfirmed");}}
    static final class Receipt {
        final String name,hash;final long length,uploadMillis;
        Receipt(String name,String hash,long length,long uploadMillis){this.name=name;this.hash=hash;this.length=length;this.uploadMillis=uploadMillis;}
    }
    private static boolean exact(JSONObject response,long length,String hash,String state){
        return response!=null&&state.equals(response.optString("state"))&&response.optLong("length",-1)==length&&hash!=null&&hash.matches("[a-f0-9]{64}")&&hash.equals(response.optString("sha256"));
    }
    private static Receipt published(JSONObject response,long length,String hash)throws Unknown {
        if(!exact(response,length,hash,"published"))throw new Unknown();String name=response.optString("name","");
        if(name.isEmpty()||name.length()>255||name.indexOf('/')>=0||name.indexOf('\\')>=0)throw new Unknown();long uploadMillis=response.optLong("uploadMillis",-1);if(uploadMillis<=0||uploadMillis>3600000L)uploadMillis=-1;return new Receipt(name,hash,length,uploadMillis);
    }
    interface Preparation {JSONObject request(String route,JSONObject data)throws Exception;}
    static JSONObject prepare(Preparation control,org.json.JSONArray metadata)throws Exception{
        byte[] entropy=new byte[32];new java.security.SecureRandom().nextBytes(entropy);StringBuilder id=new StringBuilder(64);
        for(byte v:entropy)id.append(Character.forDigit((v&255)>>>4,16)).append(Character.forDigit(v&15,16));String request=id.toString();
        try{return control.request("/secure/prepare",new JSONObject().put("request",request).put("items",metadata));}
        catch(Exception ambiguous){try{return control.request("/secure/prepare-status",new JSONObject().put("request",request));}catch(Exception e){throw new Unknown();}}
    }
    interface PhaseFeedback {void phase(String phase);}
    private static final long PENDING_NANOS=90L*1000*1000*1000;
    private static final int MAX_CHECKS=90,MAX_OFFLINE=5;
    private static boolean before(long until){return System.nanoTime()<until;}

    static Receipt upload(SecureFile file,SecureLink link,String capability,String purpose,String session,String ordinal,String token,Control control,TransferProgress progress)throws Exception{
        return upload(file,link,capability,purpose,session,ordinal,token,control,progress,phase->{});
    }
    static Receipt upload(SecureFile file,SecureLink link,String capability,String purpose,String session,String ordinal,String token,Control control,TransferProgress progress,PhaseFeedback feedback)throws Exception{
        String hash;
        try{hash=file.upload(link,capability,purpose,session,ordinal,token,(sent,total)->{progress.update(sent,total);if(sent==total)feedback.phase("verifying");});}
        catch(Exception e){
            hash=file.localDigest;if(hash==null)throw e; // no complete local digest, never replay
            feedback.phase("recovering");boolean received=false;long until=System.nanoTime()+PENDING_NANOS;int offline=0;
            for(int tries=0;tries<MAX_CHECKS&&before(until);tries++){
                JSONObject actual=null;try{actual=status(control,ordinal,token);offline=0;}catch(Unknown ignored){if(++offline>=MAX_OFFLINE)break;}
                if(exact(actual,file.size,hash,"published"))return published(actual,file.size,hash);
                if(exact(actual,file.size,hash,"received")){received=true;break;}
                if(actual!=null&&actual.optString("state").matches("aborted|published|received"))throw new Unknown();
                if(before(until))Thread.sleep(600);
            }
            if(!received)throw new Unknown();
        }
        feedback.phase("saving");
        try{return published(control.request("/secure/commit",ordinal,token,new JSONObject().put("sha256",hash)),file.size,hash);}
        catch(Exception e){
            feedback.phase("recovering");
            // Commit may continue after a lost ACK. Only read the exact item;
            // never replay a body, commit, or publish operation.
            long until=System.nanoTime()+PENDING_NANOS;int offline=0;
            for(int tries=0;tries<MAX_CHECKS&&before(until);tries++){
                JSONObject actual=null;try{actual=status(control,ordinal,token);offline=0;}catch(Unknown unavailable){if(++offline>=MAX_OFFLINE)break;}
                if(actual!=null){String state=actual.optString("state");if("aborted".equals(state))throw new IOException("receiver rejected");
                    if("published".equals(state))return published(actual,file.size,hash);
                    if(!state.matches("received|verified|receiving"))throw new Unknown();}
                if(before(until))Thread.sleep(600);
            }
            throw new Unknown();
        }
    }
    static JSONObject status(Control control,String ordinal,String token)throws Unknown {
        try{return control.request("/secure/status",ordinal,token,null);}catch(Exception e){throw new Unknown();}
    }
    static boolean complete(Control control,String ordinal,String token,int count,boolean display)throws Exception{
        try{JSONObject response=control.request("/secure/complete",null,null,null);if(display)return response.optBoolean("ok");return response.optInt("completed")==count;}
        catch(Exception e){
            // One-shot completion. A receiver that reports pending can be
            // observed within a bounded window, never replayed.
            long until=System.nanoTime()+PENDING_NANOS;for(int tries=0;tries<MAX_CHECKS&&before(until);tries++)try{JSONObject report=status(control,ordinal,token);String state=report.optString("completion");if("done".equals(state))return true;
                String failure=report.optString("displayFailure");if(display&&failure.matches("unsupported_or_corrupt_video|published_media_unavailable|display_not_confirmed"))throw new DisplayFailure(failure);
                if(!"pending".equals(state))return false;if(before(until))Thread.sleep(600);}catch(DisplayFailure failure){throw failure;}catch(Exception ignored){return false;}
            return false;
        }
    }
}
