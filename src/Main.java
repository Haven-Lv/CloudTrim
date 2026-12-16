package dev.haven.cloudtrim;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public final class Main extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    private static final int INK=0xff202536, GRAY=0xff5b6374, RED=0xffbd2943, GREEN=0xff096b51;
    private static final String[] MODES={"自动识别","智能识别","隐藏第 1 项","隐藏第 2 项","隐藏第 3 项"};
    private static final int[] IDS={1,Rule.SMART,11,12,13};
    private SharedPreferences p;
    private Switch toggle;
    private TextView title,detail,stamp,badge,method;
    private LinearLayout page,status;
    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private LinearLayout box(boolean vertical){
        LinearLayout b=new LinearLayout(this);
        b.setOrientation(vertical?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER_VERTICAL);return b;
    }
    private LinearLayout panel(){
        LinearLayout b=box(true);
        b.setBackground(shape(Color.WHITE,20));b.setPadding(dp(18),dp(6),dp(18),dp(6));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(16);
        page.addView(b,lp);return b;
    }
    private TextView text(String value,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setIncludeFontPadding(false);t.setLineSpacing(dp(2),1);return t;
    }
    private void add(LinearLayout b,View v,int gap){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(gap);b.addView(v,lp);
    }
    private void divider(LinearLayout b){
        View v=new View(this);v.setBackgroundColor(0xffedf0f4);b.addView(v,-1,dp(1));
    }
    private TextView row(LinearLayout b,String name,View.OnClickListener action){
        LinearLayout line=box(false);line.setMinimumHeight(dp(58));
        line.setPadding(0,dp(10),0,dp(10));
        line.addView(text(name,16,INK,false),new LinearLayout.LayoutParams(0,-2,1));
        TextView value=text("",14,GRAY,false);value.setMaxWidth(dp(130));line.addView(value);
        TextView arrow=text("›",24,GRAY,false);arrow.setPadding(dp(12),0,0,0);line.addView(arrow);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        line.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x15000000),null,shape(Color.WHITE,10)));
        line.setOnClickListener(action);line.setFocusable(true);b.addView(line,-1,-2);return value;
    }
    private int choice(){
        for(int i=0;i<IDS.length;i++)if(p.getInt("mode",1)==IDS[i])return i;
        return 0;
    }
    private SharedPreferences.Editor reset(){
        return p.edit().remove("last").remove("when").remove("confirmedMode").remove("visible");
    }
    private void smart(){
        String previous=p.getString("chosen","关注");
        java.util.LinkedHashSet<String> options=new java.util.LinkedHashSet<>();
        java.util.Collections.addAll(options,"关注","笔记","搜索");
        for(String list:new String[]{p.getString("tabs",""),previous,"首页|我的"}){
            for(String name:list.split("[|]"))if(!name.isEmpty())options.add(name);
        }
        String[] items=options.toArray(new String[0]);
        boolean[] checked=new boolean[items.length];
        for(int i=0;i<items.length;i++)checked[i]=Rule.contains(previous,items[i]);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("勾选要隐藏的入口")
            .setMultiChoiceItems(items,checked,(dialog,i,on)->checked[i]=on)
            .setNeutralButton("返回",(dialog,i)->choose())
            .setNegativeButton("取消",null).setPositiveButton("保存",null).create();
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            java.util.ArrayList<String> selected=new java.util.ArrayList<>();
            for(int i=0;i<items.length;i++)if(checked[i])selected.add(items[i]);
            if(selected.isEmpty()){toast("请至少选择一个入口");return;}
            String chosen=String.join("|",selected);
            String tabs=p.getString("tabs","");
            if(!tabs.isEmpty()){
                boolean keep=false;
                for(String t:tabs.split("[|]"))if(!Rule.contains(chosen,t))keep=true;
                if(!keep){toast("请为最近检测到的底栏保留至少一项");return;}
            }
            d.dismiss();
            if(p.getInt("mode",1)==Rule.SMART && previous.equals(chosen))return;
            reset().putInt("mode",Rule.SMART).putString("chosen",chosen).apply();
            Bridge.record(this,"智能识别 · "+chosen.replace('|','、'));
            if(p.getBoolean("enabled",true))toast("切回网易云首页同步设置");
        });
    }
    private void choose(){
        new AlertDialog.Builder(this).setTitle("识别方式")
            .setSingleChoiceItems(MODES,choice(),(dialog,i)->{
                dialog.dismiss();
                if(IDS[i]==Rule.SMART){smart();return;}
                if(choice()==i)return;
                reset().putInt("mode",IDS[i]).apply();
                Bridge.record(this,"识别方式 · "+MODES[i]);
                if(p.getBoolean("enabled",true))toast("切回网易云首页同步设置");
            }).setNegativeButton("取消",null)
            .setNeutralButton("位置说明",(d,i)->new AlertDialog.Builder(this).setTitle("手动选择位置")
                .setMessage("仅适用于三项底栏。按原始顺序从左往右数，手动模式会忽略按钮名称。")
                .setPositiveButton("返回选择",(a,j)->choose()).show()).show();
    }
    private static final String REPO="https://github.com/Haven-Lv/CloudTrim";
    private void copyRepo(){
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("CloudTrim",REPO));
    }
    private void help(){
        ScrollView scroll=new ScrollView(this);
        LinearLayout content=box(true);
        content.setPadding(dp(24),dp(14),dp(24),dp(8));
        scroll.addView(content);
        add(content,text("1. 在 LSPosed 启用云乐简栏，作用域仅选网易云音乐。\n\n2. 首次安装或升级后，强行停止网易云音乐再打开，进入首页。\n\n3. 修改设置后切回网易云首页。同步失败时会沿用上次设置。\n\n自适应模式会先检查底栏结构和文字，识别不明确时保留原样。\n\n自动识别只隐藏关注。智能识别可勾选多个入口，按名称匹配，至少保留一项。再次点智能识别可修改。按位置隐藏仅适用于三项底栏。",15,INK,false),0);
        add(content,text("GitHub 仓库",15,INK,true),20);
        TextView link=text(REPO,15,RED,false);
        link.setMinHeight(dp(48));
        link.setGravity(Gravity.CENTER_VERTICAL);
        link.setPaintFlags(link.getPaintFlags()|Paint.UNDERLINE_TEXT_FLAG);
        link.setOnClickListener(v->{
            try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(REPO)));}
            catch(ActivityNotFoundException | SecurityException ex){copyRepo();toast("无法打开链接，已复制仓库地址");}
        });
        link.setOnLongClickListener(v->{copyRepo();return true;});
        link.setFocusable(true);
        add(content,link,0);
        add(content,text("点击打开，长按复制地址",13,GRAY,false),0);
        new AlertDialog.Builder(this).setTitle("使用说明").setView(scroll)
            .setPositiveButton("知道了",null)
            .setNeutralButton("网易云应用信息",(d,i)->{
                try{startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+Bridge.HOST)));}
                catch(Exception e){toast("请从系统设置打开应用信息");}
            }).show();
    }
    protected void onCreate(Bundle state){
        super.onCreate(state);p=Bridge.prefs(this);
        ScrollView scroll=new ScrollView(this);page=box(true);scroll.addView(page);
        scroll.setOnApplyWindowInsetsListener((v,w)->{
            Insets a=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(a.left,a.top,a.right,a.bottom);return w;
        });
        page.setPadding(dp(20),dp(24),dp(20),dp(28));
        LinearLayout header=box(false);
        header.addView(text("云乐简栏",28,INK,true),new LinearLayout.LayoutParams(0,-2,1));
        TextView version=text("v1.6.0",13,RED,true);
        version.setPadding(dp(10),dp(5),dp(10),dp(5));version.setBackground(shape(0xffffe8ec,14));
        header.addView(version);page.addView(header,-1,-2);
        String host="网易云音乐 · 未检测到安装";
        try{
            android.content.pm.PackageInfo info=getPackageManager().getPackageInfo(Bridge.HOST,0);
            host="网易云音乐 "+info.versionName+"  ·  "+(Compat.profile(info.versionName,info.getLongVersionCode())==null?"自适应模式":"专用适配");
        }catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
        add(page,text(host,14,GRAY,false),6);
        status=panel();status.setPadding(dp(18),dp(20),dp(18),dp(20));
        LinearLayout head=box(false);
        badge=text("",23,Color.WHITE,true);badge.setGravity(Gravity.CENTER);
        head.addView(badge,dp(38),dp(38));
        title=text("",21,INK,true);title.setPadding(dp(12),0,0,0);head.addView(title);
        status.addView(head,-1,-2);
        detail=text("",15,INK,false);add(status,detail,14);
        stamp=text("",13,GRAY,false);add(status,stamp,6);
        LinearLayout settings=panel();
        toggle=new Switch(this);toggle.setTextColor(INK);
        toggle.setTextSize(16);toggle.setTypeface(Typeface.DEFAULT_BOLD);toggle.setMinHeight(dp(60));
        toggle.setChecked(p.getBoolean("enabled",true));settings.addView(toggle,-1,-2);
        toggle.setOnCheckedChangeListener((b,on)->{
            reset().putBoolean("enabled",on).apply();
            Bridge.record(this,(on?"开启":"关闭")+"隐藏 · 等待同步");
            toast("切回网易云首页同步设置");
        });
        divider(settings);method=row(settings,"识别方式",v->choose());
        LinearLayout tools=panel();
        row(tools,"运行日志",v->logs(0));divider(tools);row(tools,"使用说明",v->help());
        TextView footer=text("LSPosed   ·   Android "+android.os.Build.VERSION.RELEASE,13,GRAY,false);
        footer.setGravity(Gravity.CENTER);add(page,footer,22);
        setContentView(scroll);refresh();
    }
    private void refresh(){
        boolean enabled=p.getBoolean("enabled",true);
        int i=choice(),mode=IDS[i];
        boolean smart=mode==Rule.SMART;
        toggle.setText(mode==1?"隐藏底栏「关注」":smart?"隐藏所选入口":"隐藏底栏第 "+(mode-10)+" 项");
        method.setText(MODES[i]);
        String chosen=p.getString("chosen","关注").replace('|','、');
        String last=p.getString("last",""),when=p.getString("when","");
        int n=p.getInt("visible",0);
        boolean ok=enabled && p.getInt("confirmedMode",0)==IDS[i] && n>0;
        boolean error=last.startsWith("请至少") || last.startsWith("匹配冲突") || last.startsWith("未匹配") || last.startsWith("处理失败") || last.contains("仍显示") || (last.startsWith("版本不匹配") || last.startsWith("未识别底栏"));
        boolean absent=last.startsWith("未匹配") && (smart || mode==1);
        int color=ok?GREEN:!enabled || absent?GRAY:error?RED:0xff855412;
        status.setBackground(shape(ok?0xffdcf6eb:!enabled || absent?0xffe9ecf2:error?0xffffe8ec:0xfffff2d9,20));
        badge.setBackground(shape(color,22));badge.setText(ok?"✓":!enabled || absent?"−":error?"!":"…");
        title.setTextColor(color);
        title.setText(ok?"已成功隐藏":!enabled?"隐藏已关闭":absent?"无需隐藏":error?"未能隐藏":"等待确认");
        String message;
        if(ok)message=(smart?"已隐藏"+p.getString("hidden","所选入口"):mode==1?"「关注」已隐藏":"已隐藏第 "+(mode-10)+" 项")+"，底栏显示 "+n+" 项";
        else if(!enabled)message=last.startsWith("已同步")?"已同步关闭设置":"切回网易云音乐首页，同步关闭设置";
        else if(last.startsWith("版本不匹配") || last.startsWith("未识别底栏"))message="未能确认当前版本的底栏，请导出日志反馈";
        else if(last.startsWith("请至少"))message="已保留原底栏，请至少留一个可见入口";
        else if(absent && !smart)message="未识别到「关注」，已保留原底栏";
        else if(absent)message="当前底栏未找到所选入口，已保留原样";
        else if(error)message="请检查识别方式，或查看运行日志";
        else message="打开网易云音乐首页，等待底栏检测";
        detail.setText(smart && !ok && enabled?message+"\n已选 · "+chosen:message);
        stamp.setText(when.isEmpty()?"首次使用请查看下方说明":"最近检测  "+when);
    }
    private void logs(int pageIndex){
        String raw=p.getString("log","").trim();
        String[] lines=raw.isEmpty()?new String[0]:raw.split("\n");
        final int size=6, pages=Math.max(1,(lines.length+size-1)/size);
        int current=Math.min(pageIndex,pages-1);
        LinearLayout b=box(true);b.setPadding(dp(22),dp(12),dp(22),0);
        if(lines.length==0)add(b,text("暂无运行记录",15,GRAY,false),12);
        for(int i=current*size;i<Math.min(lines.length,(current+1)*size);i++){
            int cut=lines[i].indexOf("  ");
            if(cut>0)add(b,text(lines[i].substring(0,cut),12,GRAY,false),10);
            TextView entry=text(lines[i].substring(cut<0?0:cut+2),14,INK,false);
            entry.setTextIsSelectable(true);entry.setPadding(0,0,0,dp(9));add(b,entry,2);divider(b);
        }
        LinearLayout nav=box(false);Button prev=new Button(this),next=new Button(this);
        prev.setText("上一页");next.setText("下一页");
        prev.setEnabled(current>0);next.setEnabled(current+1<pages);
        nav.addView(prev,new LinearLayout.LayoutParams(0,-2,1));
        nav.addView(next,new LinearLayout.LayoutParams(0,-2,1));
        if(pages>1)add(b,nav,8);
        ScrollView scroll=new ScrollView(this);scroll.addView(b);
        AlertDialog dlg=new AlertDialog.Builder(this).setTitle("运行日志  "+(current+1)+" / "+pages)
            .setView(scroll).setNegativeButton("关闭",null)
            .setPositiveButton("导出全部",(d,i)->exportLog())
            .setNeutralButton("清空",(d,i)->new AlertDialog.Builder(this).setMessage("清空本机日志？保留最近检测结果。")
                .setNegativeButton("取消",null).setPositiveButton("清空",(x,y)->p.edit().remove("log").apply()).show()).create();
        prev.setOnClickListener(v->{dlg.dismiss();logs(current-1);});
        next.setOnClickListener(v->{dlg.dismiss();logs(current+1);});
        dlg.show();
    }
    private void exportLog(){
        try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("text/plain").putExtra(Intent.EXTRA_TITLE,"CloudTrim-"+System.currentTimeMillis()+".txt"),7);}
        catch(Exception e){toast("无法打开系统文件选择器");}
    }
    protected void onStart(){super.onStart();p.registerOnSharedPreferenceChangeListener(this);refresh();}
    protected void onStop(){p.unregisterOnSharedPreferenceChangeListener(this);super.onStop();}
    public void onSharedPreferenceChanged(SharedPreferences prefs,String key){refresh();}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    protected void onActivityResult(int id,int result,Intent data){
        super.onActivityResult(id,result,data);
        if(id!=7||result!=RESULT_OK||data==null||data.getData()==null)return;
        String text="CloudTrim 1.6.0 / API "+android.os.Build.VERSION.SDK_INT+" / enabled="+p.getBoolean("enabled",true)+"\n"+p.getString("log","暂无记录");
        try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){
            if(out==null)throw new IOException();
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }catch(Exception e){toast("写入失败，请重新选择位置");return;}
        toast("日志已保存");
    }
}
