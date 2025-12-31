
package com.example.privatelogin.audit.evners.util;

public final class IpHolder {
    private static final ThreadLocal<String> TL = new ThreadLocal<>();
    private IpHolder() {}
    public static void set(String ip) { TL.set(ip); }
    public static String get() { return TL.get(); }
    public static void clear() { TL.remove(); }
}
