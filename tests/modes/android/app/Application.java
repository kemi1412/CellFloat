package android.app;
import android.os.Bundle;
public class Application extends android.content.Context {
    public interface ActivityLifecycleCallbacks {
        void onActivityCreated(Activity activity,Bundle state);
        void onActivityStarted(Activity activity);
        void onActivityResumed(Activity activity);
        void onActivityPaused(Activity activity);
        void onActivityStopped(Activity activity);
        void onActivityDestroyed(Activity activity);
        void onActivitySaveInstanceState(Activity activity,Bundle state);
    }
    public void onCreate(){}
    public void registerActivityLifecycleCallbacks(ActivityLifecycleCallbacks fn){}
}
