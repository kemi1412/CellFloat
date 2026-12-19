package android.provider;
public class Settings {
    public static boolean granted=true;
    public static boolean canDrawOverlays(android.content.Context ctx){return granted;}
}
