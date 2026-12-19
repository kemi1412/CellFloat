package android.content;
public class Context {
    public static final SharedPreferences prefs=new SharedPreferences();
    public static final java.util.List<String> calls=new java.util.ArrayList<>();
    public SharedPreferences getSharedPreferences(String name,int access){return prefs;}
    public boolean stopService(Intent i){return calls.add("stop "+i.name);}
    public void startActivity(Intent i){calls.add("start "+i.name);}
}
