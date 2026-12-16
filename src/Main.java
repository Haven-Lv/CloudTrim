package dev.haven.cloudtrim;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public final class Main extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    private static final int INK=0xff202536,GRAY=0xff596174,RED=0xffbd2943;
    private SharedPreferences p;
    private TextView last,log;
    private LinearLayout page;
    int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color){
        GradientDrawable s=new GradientDrawable();s.setColor(color);s.setCornerRadius(dp(18));return s;
    }
    LinearLayout panel(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(shape(Color.WHITE));box.setPadding(dp(18),dp(14),dp(18),dp(14));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(14);page.addView(box,lp);return box;
    }
    TextView line(LinearLayout box,String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(4),0,dp(4));t.setLineSpacing(dp(2),1);
        box.addView(t,-1,-2);return t;
    }
    void button(LinearLayout row,String title,boolean primary,View.OnClickListener click){
        Button b=new Button(this);b.setText(title);b.setTextSize(15);
        b.setBackground(shape(primary?RED:0xfff1f2f6));b.setTextColor(primary?Color.WHITE:INK);
        b.setOnClickListener(click);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1);
        lp.setMargins(dp(3),dp(10),dp(3),dp(8));row.addView(b,lp);
    }
    protected void onCreate(Bundle state){
        super.onCreate(state);p=Bridge.prefs(this);
        ScrollView scroll=new ScrollView(this);page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(page);scroll.setOnApplyWindowInsetsListener((v,w)->{
            Insets a=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(a.left,a.top,a.right,a.bottom);return w;
        });
        page.setPadding(dp(20),dp(24),dp(20),dp(30));
        line(page,"LSPOSED    /    1.3.0",12,RED,true);
        line(page,"云乐简栏",30,INK,true);
        line(page,"网易云音乐 9.6.43   ·   Android "+android.os.Build.VERSION.RELEASE,14,GRAY,false);
        LinearLayout box=panel();
        Switch toggle=new Switch(this);toggle.setText("隐藏底栏「关注」");toggle.setTextColor(INK);
        toggle.setTextSize(18);toggle.setTypeface(Typeface.DEFAULT_BOLD);toggle.setMinHeight(dp(48));
        toggle.setChecked(p.getBoolean("enabled",true));box.addView(toggle,-1,-2);
        line(box,"保留关注页和原有页面顺序。其他模式使用相同按钮时也会生效。",14,GRAY,false);
        line(box,"识别方式",16,INK,true);
        RadioGroup group=new RadioGroup(this);
        String[] names={"自动识别关注（推荐）","隐藏第 1 项","隐藏第 2 项","隐藏第 3 项"};
        int[] modes={1,11,12,13};
        for(int i=0;i<names.length;i++){
            RadioButton b=new RadioButton(this);b.setId(modes[i]);b.setText(names[i]);
            b.setTextSize(15);b.setTextColor(INK);b.setMinHeight(dp(46));group.addView(b,-1,-2);
        }
        group.check(p.getInt("mode",1));box.addView(group,-1,-2);
        group.setOnCheckedChangeListener((g,id)->{
            if(id!=1 && (id<11 || id>13))return;
            p.edit().putInt("mode",id).apply();
            Bridge.record(this,id==1?"自动识别":"手动选择第 "+(id-10)+" 项");
            toast("请切回网易云首页同步设置");
        });
        line(box,"仅在自动识别失败时手动选择。手动模式仅适用于三项底栏，按原顺序从左往右数，不检查标题。",14,GRAY,false);
        toggle.setOnCheckedChangeListener((b,on)->{
            p.edit().putBoolean("enabled",on).apply();
            Bridge.record(this,on?"已开启，等待重启网易云音乐":"已关闭，等待重启网易云音乐");
            toast("请切回网易云首页同步设置");
        });
        box=panel();line(box,"最近一次运行",17,INK,true);last=line(box,"",15,RED,false);
        line(box,"在 LSPosed 启用模块，作用域只选网易云音乐。首次启用或升级后，请强行停止网易云音乐再打开。之后切回首页会同步设置，通信失败时沿用上次设置。",14,GRAY,false);
        LinearLayout host=new LinearLayout(this);box.addView(host,-1,-2);
        button(host,"打开网易云音乐应用信息",false,v->{
            try{startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+Bridge.HOST)));}
            catch(Exception e){toast("请从系统设置打开应用信息");}
        });
        box=panel();line(box,"运行日志",17,INK,true);
        line(box,"仅保存在本机，最新记录在上方。",13,GRAY,false);
        LinearLayout row=new LinearLayout(this);box.addView(row,-1,-2);
        button(row,"导出 TXT",true,v->{
            try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("text/plain").putExtra(Intent.EXTRA_TITLE,"CloudTrim-"+System.currentTimeMillis()+".txt"),7);}
            catch(Exception e){toast("无法打开系统文件选择器");}
        });
        button(row,"清空",false,v->new AlertDialog.Builder(this).setMessage("清空本机日志和最近运行记录？")
            .setNegativeButton("取消",null).setPositiveButton("清空",(d,i)->p.edit().remove("log").remove("last").apply()).show());
        log=line(box,"",13,GRAY,false);log.setTextIsSelectable(true);
        setContentView(scroll);refresh();
    }
    void refresh(){
        last.setText(p.getString("last","尚未收到网易云音乐的运行记录"));
        log.setText(p.getString("log","暂无记录"));
    }
    protected void onStart(){super.onStart();p.registerOnSharedPreferenceChangeListener(this);refresh();}
    protected void onStop(){p.unregisterOnSharedPreferenceChangeListener(this);super.onStop();}
    public void onSharedPreferenceChanged(SharedPreferences prefs,String key){refresh();}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    protected void onActivityResult(int id,int result,Intent data){
        super.onActivityResult(id,result,data);
        if(id!=7||result!=RESULT_OK||data==null||data.getData()==null)return;
        String text="CloudTrim 1.3.0 / API "+android.os.Build.VERSION.SDK_INT+" / enabled="+p.getBoolean("enabled",true)+"\n"+p.getString("log","暂无记录");
        try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){
            if(out==null)throw new IOException();
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }catch(Exception e){toast("写入失败，请重新选择位置");return;}
        toast("日志已保存");
    }
}
