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
            if(isOrderedBroadcast()) setResultCode(enabled?prefs(c).getInt("mode",1):2);
            if(s.startsWith("结果 ")) prefs(c).edit().putString("last",time()+"\n"+s.substring(3)).apply();
            record(c,s);
        }catch(Exception ignored){}
    }
}

