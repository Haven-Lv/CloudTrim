package dev.haven.cloudtrim;

import android.content.*;
import java.text.SimpleDateFormat;
import java.util.*;

public final class Bridge extends BroadcastReceiver {
    static final String HOST="com.netease.cloudmusic", ID="dev.haven.cloudtrim", ACTION=ID+".EVENT";
    static SharedPreferences prefs(Context c){ return c.getSharedPreferences("local",0); }
    static String time(){ return new SimpleDateFormat("MM-dd HH:mm:ss",Locale.US).format(new Date()); }
    static void record(Context c,String s){
        SharedPreferences p=prefs(c);
        String text=time()+"  "+s+"\n"+p.getString("log","");
        int end=text.length();
        if(end>12000) end=text.lastIndexOf('\n',12000)+1;
        p.edit().putString("log",text.substring(0,end)).apply();
    }
    public void onReceive(Context c,Intent i){
        if(!ACTION.equals(i.getAction()) || !HOST.equals(getSentFromPackage())) return;
        try {
            if(getSentFromUid()!=c.getPackageManager().getPackageUid(HOST,0)) return;
            String s=i.getStringExtra("event");
            if(s==null || s.length()>150 || s.contains("\n")) return;
            boolean enabled=prefs(c).getBoolean("enabled",true);
            SharedPreferences store=prefs(c);
            if(isOrderedBroadcast()){
                setResultCode(enabled?store.getInt("mode",1):2);
                setResultData(store.getString("chosen","关注"));
            }
            String tabs=i.getStringExtra("tabs");
            if(tabs!=null && tabs.length()<=200 && !tabs.isEmpty())store.edit().putString("tabs",tabs).apply();
            if(s.startsWith("结果 ")){
                SharedPreferences p=prefs(c);
                int mode=i.getIntExtra("confirmedMode",0);
                int visible=i.getIntExtra("visible",0);
                String hidden=i.getStringExtra("hidden");
                if(mode==Rule.SMART && !p.getString("chosen","关注").equals(i.getStringExtra("chosen")))return;
                boolean ok=enabled && mode==p.getInt("mode",1) && visible>0;
                p.edit().putString("last",s.substring(3)).putString("when",time())
                    .putString("hidden",ok?hidden:"").putInt("confirmedMode",ok?mode:0).putInt("visible",visible).apply();
            }
            record(c,s);
        }catch(Exception ignored){}
    }
}
