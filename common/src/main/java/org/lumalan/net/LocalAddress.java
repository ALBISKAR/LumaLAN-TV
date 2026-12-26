package org.lumalan.net;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
/** Numeric private IPv4 only; same selected connected prefix, never a DNS lookup. */
public final class LocalAddress {
    private LocalAddress(){}
    public static byte[] parse(String value){
        if(value==null||!value.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}"))return null;
        String[] parts=value.split("\\.");byte[] bytes=new byte[4];
        for(int n=0;n<4;n++){if(parts[n].length()>1&&parts[n].startsWith("0"))return null;int v=Integer.parseInt(parts[n]);if(v>255)return null;bytes[n]=(byte)v;}
        int a=bytes[0]&255,b=bytes[1]&255;
        return a==10||a==172&&b>=16&&b<=31||a==192&&b==168?bytes:null;
    }
    static long number(byte[] a){long n=0;for(byte b:a)n=(n<<8)|(b&255);return n;}
    public static boolean peer(String own,int prefix,String target){
        byte[] a=parse(own),b=parse(target);if(a==null||b==null||prefix<8||prefix>30||Arrays.equals(a,b))return false;
        long mask=(0xffffffffL<<(32-prefix))&0xffffffffL,x=number(a),y=number(b),network=x&mask,broadcast=network|(~mask&0xffffffffL);
        return (y&mask)==network&&x!=network&&x!=broadcast&&y!=network&&y!=broadcast;
    }
    public static InetAddress address(String numeric)throws UnknownHostException{byte[] bytes=parse(numeric);if(bytes==null)throw new UnknownHostException("not a private numeric IPv4");return InetAddress.getByAddress(bytes);}
}
