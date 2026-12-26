package org.lumalan.phone;
/** Decimal MB/s over actual streamed bytes and monotonic time; no prepare/finalize time. */
final class TransferRate {
    private long start=-1,bytes;
    void update(long sent,long nanos){if(start<0){start=nanos;bytes=0;}if(sent>=bytes)bytes=sent;}
    double speed(long nanos){return mbps(bytes,nanos-start);}
    static double mbps(long bytes,long nanos){return bytes>0&&nanos>0?bytes*1000.0/nanos:0.0;}
    static String label(double rate){return String.format(java.util.Locale.ROOT,"%.1f MB/s",Math.max(0,rate));}
}
