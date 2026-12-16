package dev.haven.cloudtrim;

import java.lang.reflect.*;
import java.util.*;

final class Compat {
    static final String UI="com.netease.cloudmusic.theme.ui.";
    static final String BAR=UI+"NavigationTabLayout";
    static final class Profile {
        final String tab,at,rebuild,owner,titles;
        Profile(String tab,String at,String rebuild,String owner,String titles){
            this.tab=UI+tab;this.at=at;this.rebuild=rebuild;this.owner=owner;this.titles=titles;
        }
    }
    static Profile profile(String version,long build){
        if(build==9006043L && "9.6.43".equals(version))return new Profile("g0","k","q","hg0.p","a2");
        if(build==9005005L && "9.5.05".equals(version))return new Profile("p","k","q","nk0.m","q4");
        if(build==9004095L && "9.4.95".equals(version))return new Profile("p","k","q","bk0.m","q4");
        if(build==9004000L && "9.4.0".equals(version))return new Profile("p","j","o","qh0.m","o4");
        return null;
    }
    static final class Access {
        final Method at,code,view,rebuild,titles;
        Access(Class<?> bar,Class<?> viewType,Profile p) throws ReflectiveOperationException {
            ClassLoader loader=bar.getClassLoader();
            Class<?> tab=loader.loadClass(p.tab);
            at=bar.getMethod(p.at,int.class);
            code=tab.getMethod("j");
            view=tab.getMethod("h");
            rebuild=bar.getDeclaredMethod(p.rebuild);
            if(at.getReturnType()!=tab || code.getReturnType()!=String.class ||
                view.getReturnType()!=viewType || rebuild.getReturnType()!=void.class ||
                Modifier.isStatic(rebuild.getModifiers()) || Modifier.isStatic(at.getModifiers()) ||
                Modifier.isStatic(view.getModifiers()) || Modifier.isStatic(code.getModifiers()))
                throw new NoSuchMethodException("navigation");
            Method getter=null;
            try{
                Method m=loader.loadClass(p.owner).getMethod(p.titles);
                if(Modifier.isStatic(m.getModifiers()) && m.getReturnType()==String[].class)getter=m;
            }catch(ReflectiveOperationException | LinkageError ignored){}
            titles=getter;
        }
    }

    // Read fields only. Never call obfuscated methods from an unrecognized build.
    private static Field single(Class<?> owner,Class<?> type){
        Field match=null;
        for(Field f:owner.getDeclaredFields()){
            if(Modifier.isStatic(f.getModifiers()) || f.getType()!=type)continue;
            if(match!=null)return null;
            match=f;
        }
        if(match!=null)match.setAccessible(true);
        return match;
    }
    static String[] structure(Object bar,int size){
        if(size<2 || size>8)return null;
        try{
            Class<?> type=bar.getClass();
            String[] result=null;
            for(Field f:type.getDeclaredFields()){
                if(Modifier.isStatic(f.getModifiers()) || !List.class.isAssignableFrom(f.getType()))continue;
                f.setAccessible(true);
                Object value=f.get(bar);
                if(!(value instanceof ArrayList))continue;
                List<?> tabs=(List<?>)value;
                if(tabs.size()!=size || tabs.get(0)==null)continue;
                Class<?> tab=tabs.get(0).getClass();
                Field parent=single(tab,type),position=single(tab,int.class),code=single(tab,String.class);
                if(parent==null || position==null || code==null)continue;
                String[] found=new String[size];
                Set<String> seen=new HashSet<>();
                for(int i=0;i<size;i++){
                    Object t=tabs.get(i);
                    if(!tab.isInstance(t) || parent.get(t)!=bar || position.getInt(t)!=i)break;
                    String s=(String)code.get(t);
                    if(s==null || !s.matches("[a-zA-Z0-9_]{1,32}") || !seen.add(s))break;
                    found[i]=s;
                }
                if(found[size-1]==null || !seen.contains("mine") || !seen.contains("main"))continue;
                if(result!=null)return null;
                result=found;
            }
            return result;
        }catch(ReflectiveOperationException | RuntimeException | LinkageError e){return null;}
    }
    static String label(CharSequence raw){
        if(raw==null || raw.length()>40)return "";
        String s=raw.toString().trim().split("[，,]",2)[0].trim();
        switch(s){
            case "首页":case "我的":case "关注":case "笔记":case "搜索":case "发现":
            case "播客":case "漫游":case "社区":case "视频":case "动态":case "云村":return s;
            default:return "";
        }
    }
    static boolean supports(String[] codes,String[] labels){
        if(labels.length<2 || labels.length>8 || (codes!=null && codes.length!=labels.length))return false;
        Set<String> seen=new HashSet<>();
        for(int i=0;i<labels.length;i++){
            String name=labels[i];
            if(name==null || name.isEmpty() || !seen.add(name))return false;
            if(codes==null)continue;
            String key=codes[i];
            if("main".equals(key)!="首页".equals(name) || "mine".equals(key)!="我的".equals(name)
                || ("search".equals(key) && !"搜索".equals(name))
                || ("follow".equals(key) && !"关注".equals(name)))return false;
        }
        return seen.contains("首页") && seen.contains("我的");
    }
}
