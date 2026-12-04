package at.freiraum.video;

/** Access tokens never enter preferences, saved state, logs or the extraction client. */
final class AccountSession {
    private static String token;
    private static long deadline;
    private AccountSession() {}
    static synchronized void set(String value) { token=value; deadline=System.nanoTime()+50L*60*1_000_000_000L; }
    static synchronized String token() { return token!=null && System.nanoTime()<deadline?token:null; }
    static synchronized void clear() { token=null; deadline=0; }
}
