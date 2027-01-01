package cn.cellfloat.monitor;
import android.animation.*;
import android.view.*;
import android.view.animation.PathInterpolator;

/** Short transitions on user input. Telemetry itself is never animated or interpolated. */
final class Motion {
    static final PathInterpolator ease=new PathInterpolator(.19f,.82f,.23f,1);
    static boolean enabled(){return ValueAnimator.areAnimatorsEnabled();}
    static void enter(View view,int direction){enter(view,direction,false);}
    static void enter(View view,int direction,boolean rail){
        view.animate().cancel();
        float d=view.getResources().getDisplayMetrics().density;
        if(enabled()){
            view.setAlpha(.65f);
            view.setTranslationX(rail?0:direction*d*19);
            view.setTranslationY(direction==0?d*9:rail?direction*d*19:0);
            view.animate().translationX(0).translationY(0).alpha(1).setDuration(195).setInterpolator(ease).start();
        }else{view.setTranslationX(0);view.setTranslationY(0);view.setAlpha(1);}
    }
    static void swap(View v){
        if(!v.isShown()||!enabled())return;
        v.animate().cancel();v.setAlpha(.48f);v.setScaleX(.968f);v.setScaleY(.968f);
        v.animate().alpha(1).scaleX(1).scaleY(1).setDuration(235).setInterpolator(ease).start();
    }
    static ObjectAnimator scale(float amount,int time){
        ObjectAnimator anim=ObjectAnimator.ofPropertyValuesHolder((Object)null,
            PropertyValuesHolder.ofFloat("scaleX",amount),PropertyValuesHolder.ofFloat("scaleY",amount));
        anim.setDuration(time);anim.setInterpolator(ease);return anim;
    }
    static void press(View v){
        StateListAnimator states=new StateListAnimator();
        states.addState(new int[]{android.R.attr.state_pressed,android.R.attr.state_enabled},scale(.954f,95));
        states.addState(new int[0],scale(1,175));v.setStateListAnimator(states);
    }
    /** A separate animator per section keeps rapid reversals local to the tapped section. */
    static void expandable(View header,View body,View arrow){
        header.setOnClickListener(new View.OnClickListener(){
            boolean opened=body.getVisibility()==View.VISIBLE;
            ValueAnimator animation;
            public void onClick(View v){
                opened=!opened;
                if(animation!=null){animation.removeAllListeners();animation.cancel();}
                arrow.animate().rotation(opened?90:0).setDuration(185).setInterpolator(ease).start();
                ViewGroup.LayoutParams dim=body.getLayoutParams();
                int start=body.getVisibility()==View.GONE?0:body.getHeight();
                if(!enabled()||v.getWidth()==0){finish(dim);return;}
                body.setVisibility(View.VISIBLE);
                body.measure(View.MeasureSpec.makeMeasureSpec(v.getWidth(),View.MeasureSpec.EXACTLY),View.MeasureSpec.UNSPECIFIED);
                int full=Math.max(1,body.getMeasuredHeight());
                animation=ValueAnimator.ofInt(start,opened?full:0);
                animation.setDuration(opened?230:185);animation.setInterpolator(ease);
                animation.addUpdateListener(a->{
                    dim.height=(Integer)a.getAnimatedValue();
                    body.setAlpha(Math.min(1f,dim.height*1.4f/full));body.requestLayout();
                });
                animation.addListener(new AnimatorListenerAdapter(){
                    public void onAnimationEnd(Animator a){finish(dim);}
                });animation.start();
            }
            void finish(ViewGroup.LayoutParams dim){
                dim.height=ViewGroup.LayoutParams.WRAP_CONTENT;
                body.setVisibility(opened?View.VISIBLE:View.GONE);body.setAlpha(1);body.requestLayout();
            }
        });
    }
}
