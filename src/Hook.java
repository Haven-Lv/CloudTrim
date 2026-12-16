package dev.haven.cloudtrim;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.LinearLayout;
import java.util.Arrays;
import java.util.WeakHashMap;
import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class Hook implements IXposedHookLoadPackage {

    private Compat.Access access;
    private String version;
    private boolean installed,resumed;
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
                    long build=info.getLongVersionCode();
                    version=info.versionName+" ("+build+")";
                    main=new Handler(Looper.getMainLooper());
                    ClassLoader cl=a.getClass().getClassLoader();
                    Class<?> candidate=null;
                    try{candidate=cl.loadClass(Compat.BAR);}catch(ClassNotFoundException | LinkageError ignored){}
                    final Class<?> bar=candidate!=null && LinearLayout.class.isAssignableFrom(candidate)?candidate:null;
                    Compat.Profile profile=Compat.profile(info.versionName,build);
                    if(profile!=null && bar!=null){
                        try{
                            Compat.Access exact=new Compat.Access(bar,View.class,profile);
                            XposedBridge.hookMethod(exact.rebuild,new XC_MethodHook(){
                                protected void afterHookedMethod(MethodHookParam call){
                                    if(call.hasThrowable())return;
                                    try{watch(c,(LinearLayout)call.thisObject,"底栏重建");}
                                    catch(Throwable e){fail(c,e);}
                                }
                            });
                            access=exact;
                        }catch(Throwable e){report(c,"专用适配不可用，尝试自适应 · "+e.getClass().getSimpleName());}
                    }
                    loadCache(c);
                    installed=true;
                    XposedHelpers.findAndHookMethod(Instrumentation.class,"callActivityOnResume",Activity.class,new XC_MethodHook(){
                        protected void afterHookedMethod(MethodHookParam p){
                            try{
                                Activity current=(Activity)p.args[0];
                                if(!current.getClass().getName().equals(Bridge.HOST+".activity.MainActivity"))return;
                                if(resumed)read(c,1);
                                resumed=true;
                                View root=current.getWindow().getDecorView();
                                root.post(()->locate(c,bar,root,0));
                            }catch(Throwable e){fail(c,e);}
                        }
                    });
                    report(c,"结果 1.6.0 已挂接 "+version+" · "+(access==null?"自适应":"专用适配")+" · 启动配置 · "+modeName(sync.mode));
                    read(c,1);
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
        send(c,s,event(s));
    }
    private static void send(Context c,String s,Intent message){
        XposedBridge.log("CloudTrim "+s);
        try{ c.sendBroadcast(message,null,options()); }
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
    private Guard.Sync sync;
    private String chosen="关注";
    private SharedPreferences cache;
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
    private void locate(Context c,Class<?> type,View root,int pass){
        try{
            if(!root.isAttachedToWindow())return;
            java.util.ArrayList<LinearLayout> found=new java.util.ArrayList<>();
            findBars(type,root,found);
            if(found.size()==1){watch(c,found.get(0),"回到首页");return;}
            if(pass<2)root.postDelayed(()->locate(c,type,root,pass+1),pass==0?400:1400);
            else if(access==null && sync.mode!=2)report(c,"结果 未识别底栏 · "+version+" · 候选 "+found.size());
        }catch(Throwable e){fail(c,e);}
    }
    private void findBars(Class<?> type,View node,java.util.List<LinearLayout> found){
        if(node instanceof LinearLayout && (type!=null?type.isInstance(node):
                node.getClass().getName().startsWith(Compat.UI) && Compat.structure(node,((LinearLayout)node).getChildCount())!=null)){
            found.add((LinearLayout)node);return;
        }
        if(node instanceof ViewGroup){
            ViewGroup g=(ViewGroup)node;
            for(int i=0;i<g.getChildCount();i++)findBars(type,g.getChildAt(i),found);
        }
    }
    private static void collect(View v,int depth,java.util.Set<String> names){
        if(v==null || depth>8 || v.getVisibility()!=View.VISIBLE)return;
        names.add(Compat.label(v.getContentDescription()));
        if(v instanceof android.widget.TextView)names.add(Compat.label(((android.widget.TextView)v).getText()));
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++)collect(group.getChildAt(i),depth+1,names);
        }
    }
    private void loadCache(Context c){
        sync=new Guard.Sync(0);
        try{
            cache=c.getSharedPreferences("dev.haven.cloudtrim.settings",Context.MODE_PRIVATE);
            chosen=cache.getString("chosen","关注");
            sync=new Guard.Sync(cache.getInt("mode",0));
        }catch(Throwable e){cache=null;XposedBridge.log("CloudTrim cache unavailable");}
    }
    private static String modeName(int mode){
        return mode==Rule.SMART?"智能":mode==0?"无缓存":mode==1?"自动":mode==2?"关闭":"手动第"+(mode-10)+"项";
    }
    private void read(Context c,int attempt){
        if(sync.busy)return;
        int id=sync.begin();
        long sent=SystemClock.elapsedRealtime();
        main.postDelayed(()->finish(c,id,attempt,0,sent,null),3000);
        try{
            String pending=cache==null?"":cache.getString("pending","");
            String msg="读取设置 · 1.6.0 · 第 "+attempt+" 次 · "+modeName(sync.mode)+pending;
            c.sendOrderedBroadcast(event(msg),null,options(),new BroadcastReceiver(){
                public void onReceive(Context ctx,Intent request){
                    finish(c,id,attempt,getResultCode(),sent,getResultData());
                }
            },main,0,null,null);
        }catch(Throwable e){finish(c,id,attempt,0,sent,null);}
    }
    private void finish(Context c,int id,int attempt,int value,long sent,String selection){
        if(value==Rule.SMART && (selection==null || selection.isEmpty() || selection.length()>1024))value=0;
        int old=sync.mode;
        if(!sync.finish(id,value))return;
        long ms=SystemClock.elapsedRealtime()-sent;
        try{
            if(!Guard.Sync.valid(value)){
                String fallback=old==0?"无缓存，保留原样":"沿用"+modeName(old);
                String failure="同步失败 "+ms+"ms · "+fallback;
                if(attempt<3)main.postDelayed(()->{
                    if(sync.serial==id)read(c,attempt+1);
                },attempt*800L);
                report(c,"设置"+failure);
                if(cache!=null)cache.edit().putString("pending"," · 上次 "+Bridge.time()+" "+failure).apply();
                return;
            }
            boolean changed=value==Rule.SMART && !chosen.equals(selection);
            if(value==Rule.SMART)chosen=selection;
            if(old!=value || changed){
                for(java.lang.ref.WeakReference<Watch> r:new java.util.ArrayList<>(watchers.values())){
                    Watch w=r.get();
                    if(w!=null && w.bar.isAttachedToWindow())w.start("同步设置");
                }
            }
            report(c,(value==2?"结果 ":"")+"已同步 · "+modeName(value)+" · "+ms+"ms");
            if(cache!=null)cache.edit().putInt("mode",value).putString("chosen",chosen).remove("pending").apply();
        }catch(Throwable e){fail(c,e);}
    }
    private final class Watch implements View.OnAttachStateChangeListener,ViewTreeObserver.OnPreDrawListener,Guard.Bar {
        final Context c;
        final LinearLayout bar;
        final Guard guard=new Guard();
        ViewTreeObserver observer;
        int generation,index=-1,fixes,hiddenCount;
        boolean[] targets;
        String hiddenNames="";
        final java.util.IdentityHashMap<View,Integer> originals=new java.util.IdentityHashMap<>();
        float weight;
        boolean verify;
        String cause;
        long lastReport;
        Watch(Context context,LinearLayout layout){c=context;bar=layout;}
        public int count(){return bar.getChildCount();}
        public View child(int i){return bar.getChildAt(i);}
        public boolean gone(int i){return child(i).getVisibility()==View.GONE;}
        public void hide(int i){
            View v=child(i);
            if(originals.isEmpty())weight=bar.getWeightSum();
            if(!originals.containsKey(v))originals.put(v,v.getVisibility());
            v.setVisibility(View.GONE);
            if(weight>0 && bar.getWeightSum()>0)bar.setWeightSum(0);
        }
        void restore(){
            if(originals.isEmpty())return;
            for(java.util.Map.Entry<View,Integer> pair:originals.entrySet()){
                View v=pair.getKey();
                if(v.getVisibility()==View.GONE)v.setVisibility(pair.getValue());
            }
            if(weight>0 && bar.getWeightSum()==0)bar.setWeightSum(weight);
            originals.clear();
        }
        public void onViewAttachedToWindow(View v){start("底栏挂载");}
        public void onViewDetachedFromWindow(View v){stop();}
        void stop(){
            generation++;
            if(observer!=null && observer.isAlive())observer.removeOnPreDrawListener(this);
            observer=null;
            restore();
            verify=false;
        }
        void start(String reason){
            try{
                stop();
                if(sync.mode==0)return;
                if(sync.mode==2 || !bar.isAttachedToWindow())return;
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
                        boolean allGone=true;
                        for(int i=0;i<count();i++)if(targets[i] && !gone(i))allGone=false;
                        boolean smart=sync.mode==Rule.SMART;
                        String subject=smart?hiddenNames:"第 "+(index+1)+" 项";
                        String result="结果 "+cause+" · "+subject+(allGone?"已隐藏":"仍显示")+" · 可见 "+visible+"/"+count()+" · 补隐藏 "+fixes+" 次";
                        Intent feedback=event(result).putExtra("chosen",chosen);
                        if(smart?Guard.smartConfirmed(hiddenCount,visible,count(),allGone):Guard.confirmed(sync.mode,index,visible,count(),allGone)){
                            feedback.putExtra("confirmedMode",sync.mode).putExtra("visible",visible).putExtra("hidden",hiddenNames);
                        }
                        send(c,result,feedback);
                    }
                }
            }catch(Throwable e){stop();fail(c,e);}
            return true;
        }
        void bind(String reason,int token,int pass){
            if(token!=generation || observer==null)return;
            try{
                restore();
                index=-1;verify=false;
                guard.bind(this,-1);
                int n=count();
                if(n<2 || n>8){
                    if(pass<2)main.postDelayed(()->bind(reason,token,pass+1),500);
                    else report(c,"结果 未识别底栏 · "+version+" · "+n+" 项");
                    return;
                }
                String[] codes=new String[n],titles=new String[n];
                boolean[] labels=new boolean[n],linked=new boolean[n];
                boolean exact=access!=null;
                if(exact){
                    try{
                        if(access.titles!=null){
                            String[] a=(String[])access.titles.invoke(null);
                            if(a!=null && a.length==n)titles=a;
                        }
                        for(int i=0;i<n;i++){
                            Object tab=access.at.invoke(bar,i);
                            if(tab==null || access.view.invoke(tab)!=child(i)){exact=false;break;}
                            codes[i]=(String)access.code.invoke(tab);
                            linked[i]=true;
                            labels[i]=hasLabel(child(i),0);
                        }
                    }catch(Throwable ignored){exact=false;}
                }
                String route="专用";
                if(!exact){
                    String[] detected=Compat.structure(bar,n);
                    route=detected==null?"界面":"结构";
                    codes=detected==null?new String[n]:detected;
                    titles=new String[n];
                    boolean ambiguous=false;
                    for(int i=0;i<n;i++){
                        java.util.Set<String> values=new java.util.HashSet<>();
                        collect(child(i),0,values);
                        values.remove("");
                        if(values.size()>1)ambiguous=true;
                        titles[i]=Rule.name(codes[i],values.size()==1?values.iterator().next():"",false);
                        labels[i]="关注".equals(titles[i]);
                    }
                    if(ambiguous || !Compat.supports(detected,titles) ||
                       (detected==null && !Compat.BAR.equals(bar.getClass().getName()))){
                        if(pass<2)main.postDelayed(()->bind(reason,token,pass+1),pass==0?350:1100);
                        else report(c,"结果 未识别底栏 · "+version+" · "+route+" · "+Arrays.toString(titles));
                        return;
                    }
                    Arrays.fill(linked,true);
                }
                StringBuilder log=new StringBuilder(reason+" · "+route);
                for(int i=0;i<n;i++)log.append(" ").append(i+1).append("=").append(safe(codes[i])).append("/").append(safe(titles[i]));
                String[] names=new String[n];
                java.util.LinkedHashSet<String> tabs=new java.util.LinkedHashSet<>();
                for(int i=0;i<n;i++){
                    names[i]=Rule.name(codes[i],titles[i],labels[i]);
                    if(!names[i].isEmpty())tabs.add(names[i]);
                }
                String layout=String.join("|",tabs);
                targets=new boolean[n];
                int result;
                if(sync.mode==Rule.SMART){
                    result=Rule.smart(chosen,names,linked,targets);
                }else{
                    int target=Rule.select(sync.mode,codes,titles,labels,linked);
                    result=target<0?target:1;
                    if(target>=0)targets[target]=true;
                }
                if(result>0 && sync.mode==Rule.SMART){
                    boolean remaining=false;
                    for(int i=0;i<n;i++)if(!targets[i] && child(i).getVisibility()==View.VISIBLE)remaining=true;
                    if(!remaining)result=-3;
                }
                if(result<0){
                    if(pass<2)main.postDelayed(()->bind(reason,token,pass+1),pass==0?350:1100);
                    else {
                        String why=result==-3?"请至少保留一项":result==-2?"匹配冲突":"未匹配";
                        String msg="结果 "+why+" · "+log.substring(0,Math.min(120,log.length()));
                        send(c,msg,event(msg).putExtra("tabs",layout));
                    }
                    return;
                }
                hiddenCount=result;
                java.util.ArrayList<String> selected=new java.util.ArrayList<>();
                guard.bind(this,targets);
                for(int i=0;i<n;i++)if(targets[i]){
                    if(index<0)index=i;
                    selected.add(names[i].isEmpty()?"第 "+(i+1)+" 项":names[i]);
                    if(!gone(i))hide(i);
                }
                hiddenNames=String.join("、",selected);
                cause=reason;verify=true;
                String msg=log.substring(0,Math.min(135,log.length()));
                send(c,msg,event(msg).putExtra("tabs",layout));
                bar.invalidate();
            }catch(Throwable e){stop();fail(c,e);}
        }
    }
}
