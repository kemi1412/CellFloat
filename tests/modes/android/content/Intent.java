package android.content;
public class Intent {
    public static final int FLAG_ACTIVITY_CLEAR_TOP=1,FLAG_ACTIVITY_SINGLE_TOP=2;
    final String name;
    public Intent(Context src,Class<?> target){name=target.getSimpleName();}
    public Intent addFlags(int flags){return this;}
}
