package dev.haven.cloudtrim;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.LinearLayout;
import java.lang.reflect.Method;
import java.util.WeakHashMap;
import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class Hook implements IXposedHookLoadPackage {

    private Method code,view,at;
    private boolean installed;
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam load){
        if(!Bridge.HOST.equals(load.packageName)||!Bridge.HOST.equals(load.processName)) return;
        XposedHelpers.findAndHookMethod(Instrumentation.class,"callActivityOnCreate",Activity.class,Bundle.class,new XC_MethodHook(){
            protected void beforeHookedMethod(MethodHookParam p){
                Activity a=(Activity)p.args[0];
                if(!a.getClass().getName().equals(Bridge.HOST+".activity.MainActivity")) return;
                Context c=a.getApplicationContext();
                if(c==null) return;
                if(!Bridge.HOST.equals(c.getPackageName())||installed) return;
                try {
                    android.content.pm.PackageInfo info=c.getPackageManager().getPackageInfo(Bridge.HOST,0);
                    if(info.getLongVersionCode()!=9006043L || !"9.6.43".equals(info.versionName)){
                        report(c,"结果 版本不匹配，已跳过 · "+info.getLongVersionCode()); return;
                    }
                    main=new Handler(Looper.getMainLooper());
                    String base=Bridge.HOST+".theme.ui.";
                    ClassLoader cl=a.getClass().getClassLoader();
                    Class<?> tab=cl.loadClass(base+"g0"), bar=cl.loadClass(base+"NavigationTabLayout");
                    code=tab.getMethod("j");
                    view=tab.getMethod("h");
                    at=bar.getMethod("k",int.class);
                    XposedBridge.hookMethod(bar.getDeclaredMethod("q"),new XC_MethodHook(){
                        protected void afterHookedMethod(MethodHookParam call){
                            if(call.hasThrowable()) return;
                            try { watch(c,(LinearLayout)call.thisObject,"底栏重建"); }
                            catch(Throwable e){ fail(c,e); }
                        }
                    });
                    installed=true;
                    XposedHelpers.findAndHookMethod(Instrumentation.class,"callActivityOnResume",Activity.class,new XC_MethodHook(){
                        protected void afterHookedMethod(MethodHookParam p){
                            try{
                                Activity current=(Activity)p.args[0];
                                if(!current.getClass().getName().equals(Bridge.HOST+".activity.MainActivity"))return;
                                View root=current.getWindow().getDecorView();
                                root.post(()->{
                                    try{if(root.isAttachedToWindow())findBars(c,bar,root);}
                                    catch(Throwable e){fail(c,e);}
                                });
                            }catch(Throwable e){fail(c,e);}
                        }
                    });
                    report(c,"结果 1.2.0 已挂接 9.6.43，等待底栏创建");
                } catch(Throwable e){ fail(c,e); }
            }
        });
    }
    private static Intent event(String s){
        return new Intent(Bridge.ACTION).setClassName(Bridge.ID,Bridge.ID+".Bridge")
            .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES|Intent.FLAG_RECEIVER_FOREGROUND)
            .putExtra("event",s);
    }
    private static Bundle options(){
        return BroadcastOptions.makeBasic().setShareIdentityEnabled(true).toBundle();
    }
    private static void report(Context c,String s){
        XposedBridge.log("CloudTrim "+s);
        try{ c.sendBroadcast(event(s),null,options()); }
        catch(Throwable e){ XposedBridge.log("CloudTrim IPC "+e.getClass().getSimpleName()); }
    }
    private static void fail(Context c,Throwable e){
        report(c,"结果 处理失败 · "+e.getClass().getSimpleName());
    }
    private static boolean isFollow(CharSequence s){
        if(s==null || s.length()>40)return false;
        String t=s.toString().trim();
        return t.equals("关注") || t.startsWith("关注，") || t.startsWith("关注,");
    }
    private static boolean hasLabel(View v,int depth){
        if(v==null || depth>8 || v.getVisibility()!=View.VISIBLE)return false;
        if(isFollow(v.getContentDescription()))return true;
        if(v instanceof android.widget.TextView && isFollow(((android.widget.TextView)v).getText()))return true;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++)if(hasLabel(g.getChildAt(i),depth+1))return true;
        }
        return false;
    }
    private static String safe(String s){
        if(s==null || s.isEmpty())return "?";
        return s.length()<=16 && s.matches("[a-zA-Z0-9_一-龥-]+")?s:"*";
    }
    private final WeakHashMap<LinearLayout,java.lang.ref.WeakReference<Watch>> watchers=new WeakHashMap<>();
    private int setting;
    private boolean reading;
    private Handler main;

    private void watch(Context c,LinearLayout bar,String reason){
        java.lang.ref.WeakReference<Watch> ref=watchers.get(bar);
        Watch w=ref==null?null:ref.get();
        if(w==null){
            w=new Watch(c,bar);
            watchers.put(bar,new java.lang.ref.WeakReference<>(w));
            bar.addOnAttachStateChangeListener(w);
        }
        if(bar.isAttachedToWindow())w.start(reason);
    }
    private void findBars(Context c,Class<?> type,View node){
        if(type.isInstance(node)){watch(c,(LinearLayout)node,"回到首页");return;}
        if(node instanceof ViewGroup){
            ViewGroup g=(ViewGroup)node;
            for(int i=0;i<g.getChildCount();i++)findBars(c,type,g.getChildAt(i));
        }
    }
    private void read(Context c,int attempt){
        if(reading || setting!=0)return;
        reading=true;
        try{
            c.sendOrderedBroadcast(event("读取设置 · 1.2.0 · 第 "+attempt+" 次"),null,options(),new BroadcastReceiver(){
                public void onReceive(Context ctx,Intent request){
                    reading=false;
                    int s=getResultCode();
                    if(s!=1 && s!=2 && (s<11 || s>13)){retry(c,attempt);return;}
                    setting=s;
                    if(s==2)report(c,"结果 开关已关闭，保留原样");
                    for(java.lang.ref.WeakReference<Watch> r:new java.util.ArrayList<>(watchers.values())){
                        Watch w=r.get();
                        if(w!=null && w.bar.isAttachedToWindow())w.start("设置就绪");
                    }
                }
            },main,0,null,null);
        }catch(Throwable e){reading=false;retry(c,attempt);}
    }
    private void retry(Context c,int attempt){
        if(attempt<3)main.postDelayed(()->read(c,attempt+1),attempt*800L);
        else report(c,"结果 设置通信失败，返回首页时重试");
    }
    private final class Watch implements View.OnAttachStateChangeListener,ViewTreeObserver.OnPreDrawListener,Guard.Bar {
        final Context c;
        final LinearLayout bar;
        final Guard guard=new Guard();
        ViewTreeObserver observer;
        int generation,index=-1,fixes;
        boolean verify;
        String cause;
        long lastReport;
        Watch(Context context,LinearLayout layout){c=context;bar=layout;}
        public int count(){return bar.getChildCount();}
        public View child(int i){return bar.getChildAt(i);}
        public boolean gone(int i){return child(i).getVisibility()==View.GONE;}
        public void hide(int i){
            child(i).setVisibility(View.GONE);
            if(bar.getWeightSum()>0)bar.setWeightSum(0);
        }
        public void onViewAttachedToWindow(View v){start("底栏挂载");}
        public void onViewDetachedFromWindow(View v){stop();}
        void stop(){
            generation++;
            if(observer!=null && observer.isAlive())observer.removeOnPreDrawListener(this);
            observer=null;
            verify=false;
        }
        void start(String reason){
            try{
                stop();
                if(setting==0){read(c,1);return;}
                if(setting==2 || !bar.isAttachedToWindow())return;
                observer=bar.getViewTreeObserver();
                observer.addOnPreDrawListener(this);
                bind(reason,generation,0);
            }catch(Throwable e){stop();fail(c,e);}
        }
        public boolean onPreDraw(){
            try{
                if(observer==null || !bar.isAttachedToWindow())return true;
                int action=guard.frame(this);
                if(action==Guard.REBIND){
                    bind("按钮更换",++generation,0);
                }else if(action==Guard.REPAIRED){
                    fixes++;verify=true;cause="重新隐藏";
                }
                if(verify && index>=0 && bar.isShown() && bar.getWidth()>0 && !bar.isLayoutRequested()){
                    int visible=0;
                    for(int i=0;i<count();i++){
                        View v=child(i);
                        if(v.isShown() && v.getWidth()>0 && v.getHeight()>0 && v.getAlpha()>0)visible++;
                    }
                    verify=false;
                    long now=SystemClock.uptimeMillis();
                    if(!"重新隐藏".equals(cause) || fixes==1 || now-lastReport>=3000){
                        lastReport=now;
                        report(c,"结果 "+cause+" · 第 "+(index+1)+" 项"+(gone(index)?"已隐藏":"仍显示")+" · 可见 "+visible+"/"+count()+" · 补隐藏 "+fixes+" 次");
                    }
                }
            }catch(Throwable e){stop();fail(c,e);}
            return true;
        }
        void bind(String reason,int token,int pass){
            if(token!=generation || observer==null)return;
            try{
                index=-1;verify=false;
                guard.bind(this,-1);
                int n=count();
                if(n<2)return;
                String[] codes=new String[n], titles=new String[n];
                boolean[] labels=new boolean[n], linked=new boolean[n];
                try{
                    Class<?> p=bar.getClass().getClassLoader().loadClass("hg0.p");
                    String[] a=(String[])p.getMethod("a2").invoke(null);
                    if(a!=null && a.length==n)titles=a;
                }catch(Throwable ignored){}
                StringBuilder log=new StringBuilder(reason);
                for(int i=0;i<n;i++){
                    Object tab=at.invoke(bar,i);
                    if(tab!=null){
                        codes[i]=(String)code.invoke(tab);
                        linked[i]=view.invoke(tab)==child(i);
                    }
                    labels[i]=hasLabel(child(i),0);
                    log.append(" ").append(i+1).append("=").append(safe(codes[i])).append("/").append(safe(titles[i]));
                }
                int target=Rule.select(setting,codes,titles,labels,linked);
                if(target<0){
                    if(pass<2)main.postDelayed(()->bind(reason,token,pass+1),pass==0?350:1100);
                    else report(c,"结果 未匹配 · "+log.substring(0,Math.min(120,log.length())));
                    return;
                }
                index=target;
                guard.bind(this,index);
                if(!gone(index))hide(index);
                cause=reason;verify=true;
                report(c,log.substring(0,Math.min(135,log.length())));
                bar.invalidate();
            }catch(Throwable e){stop();fail(c,e);}
        }
    }
}


