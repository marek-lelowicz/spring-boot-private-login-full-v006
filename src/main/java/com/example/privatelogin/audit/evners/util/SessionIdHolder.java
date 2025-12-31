
package com.example.privatelogin.audit.evners.util;

public final class SessionIdHolder {
    private static final ThreadLocal<String> TL = new ThreadLocal<>();
    private SessionIdHolder() {}
    public static void set(String sessionId) { TL.set(sessionId); }
    public static String get() { return TL.get(); }
    public static void clear() { TL.remove(); }
}
