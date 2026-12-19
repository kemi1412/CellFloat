package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

/** A foreground-only prompt bound to one live BLE session. */
final class AntPrompt {
    private final Main host;
    private AlertDialog dialog;
    private EditText entry;
    private AntLogin showing;

    AntPrompt(Main host){this.host=host;}

    void clear(){
        showing=null;
        if(entry!=null){entry.getText().clear();entry=null;}
        if(dialog!=null){dialog.dismiss();dialog=null;}
    }
    void sync(Monitor monitor){
        AntLogin pending=monitor==null?null:monitor.awaitingAnt();
        if(pending==showing)return;
        clear();
        if(pending==null||!host.resumed||host.isFinishing()||host.isDestroyed())return;
        showing=pending;
        int pad=host.dp(20);
        LinearLayout pane=host.box(false);pane.setPadding(pad,host.dp(10),pad,host.dp(12));
        pane.setBackgroundColor(Main.WHITE);
        host.add(pane,host.txt(monitor.displayName(),16,Main.INK,true),0);
        host.add(pane,host.txt(monitor.antAddress(),14,Main.MUTED,false),4);
        host.add(pane,host.txt(t("仅限自己的 7E A1 蚂蚁板。一级密码将通过蓝牙发送一次，应用不保存。请勿输入设置密码。",
                "Only for your own ANT 7E A1 board. The level 1 password is sent once over Bluetooth and not saved. Never use a settings password."),14,Main.MUTED,false),10);
        EditText field=new EditText(host);entry=field;
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        field.setSaveEnabled(false);field.setSaveFromParentEnabled(false);
        field.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_ACTION_DONE);
        field.setHint(t("8 位一级密码","8-character level 1 password"));
        field.setTextColor(Main.INK);field.setHintTextColor(Main.MUTED);
        field.setFilterTouchesWhenObscured(true);
        host.add(pane,field,10);
        ScrollView content=new ScrollView(host);content.addView(pane);
        AlertDialog box=new AlertDialog.Builder(host).setTitle(t("蚂蚁 · 只读验证","ANT · Read-only access"))
            .setView(content).setNegativeButton(android.R.string.cancel,(d,w)->monitor.cancelAnt(pending))
            .setOnCancelListener(d->monitor.cancelAnt(pending))
            .setPositiveButton(t("验证并监测","Verify & monitor"),null).create();
        dialog=box;
        box.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        box.setOnDismissListener(d->{field.getText().clear();if(dialog==box){dialog=null;entry=null;showing=null;}});
        box.show();host.bringForward(box);
        Button verify=box.getButton(AlertDialog.BUTTON_POSITIVE);
        verify.setFilterTouchesWhenObscured(true);
        verify.setOnClickListener(v->{
            if(!host.resumed||showing!=pending||monitor.awaitingAnt()!=pending){clear();return;}
            if(!AntLogin.valid(field.getText())){
                field.setError(t("请输入 8 个半角可打印字符","Use exactly 8 printable ASCII characters"));
                return;
            }
            try{monitor.submitAnt(pending,field.getText());}finally{clear();}
        });
        field.setOnEditorActionListener((v,action,event)->{
            if(action!=EditorInfo.IME_ACTION_DONE)return false;
            verify.performClick();return true;
        });
    }
}
