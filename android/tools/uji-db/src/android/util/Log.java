package android.util;
public class Log { public static int e(String t, String m, Throwable e) { System.err.println("LOG " + t + ": " + m); return 0; } }
