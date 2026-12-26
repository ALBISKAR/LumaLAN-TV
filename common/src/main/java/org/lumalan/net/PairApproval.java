package org.lumalan.net;
import java.util.*;
import java.util.function.LongSupplier;
/** Pure, testable one-use physical approval state. Network code may redeem, never open it. */
public final class PairApproval {
 private final LongSupplier clock;private String code;private long until;private int attempts;private Set<String> scopes;
 public PairApproval(LongSupplier clock){this.clock=Objects.requireNonNull(clock);}
 public synchronized String open(Set<String> allowed){
  if(allowed==null||allowed.isEmpty()||!allowed.stream().allMatch(Protocol::purpose))throw new IllegalArgumentException();
  code=Secrets.code();scopes=new LinkedHashSet<>(allowed);until=clock.getAsLong()+120000;attempts=5;return code;
 }
 public synchronized boolean active(){return code!=null&&clock.getAsLong()<until&&attempts>0;}
 public synchronized void close(){code=null;scopes=null;until=0;attempts=0;}
 public synchronized Set<String> redeem(String entered){
  if(!active()){close();throw new IllegalStateException("no local approval");}
  if(entered==null||!entered.matches("[0-9]{8}")||!Secrets.same(code,entered)){if(--attempts<=0)close();throw new IllegalStateException("invalid code");}
  Set<String> allowed=Collections.unmodifiableSet(scopes);close();return allowed;
 }
}
