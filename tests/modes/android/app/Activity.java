package android.app;
public class Activity extends android.content.Context {
    public boolean rotating,finished;
    public boolean isChangingConfigurations(){return rotating;}
    public void finish(){finished=true;}
}
