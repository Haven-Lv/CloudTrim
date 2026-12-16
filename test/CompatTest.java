package dev.haven.cloudtrim;

import java.util.ArrayList;
import java.util.Arrays;

public final class CompatTest {
    static int tests;
    private static void check(boolean ok){
        if(!ok)throw new AssertionError("Compatibility case "+(tests+1));
        tests++;
    }
    static final class Layout {
        final ArrayList<Item> unknown=new ArrayList<>();
        final ArrayList<Item> other=new ArrayList<>();
        Layout(String... items){
            for(String item:items)unknown.add(new Item(this,unknown.size(),item));
        }
    }
    static final class Item {
        private Layout x;
        private int y;
        private String z;
        Item(Layout parent,int index,String code){x=parent;y=index;z=code;}
    }
    public static void main(String[] args){
        String[] versions={"9.4.0","9.4.95","9.5.05","9.6.43"};
        int[] builds={9004000,9004095,9005005,9006043};
        for(int i=0;i<builds.length;i++){
            Compat.Profile p=Compat.profile(versions[i],builds[i]);
            check(p!=null && p.tab.endsWith(i==3?".g0":".p"));
            check(p.at.equals(i==0?"j":"k") && p.rebuild.equals(i==0?"o":"q"));
            check(Compat.profile(versions[i],builds[i]+1)==null);
        }
        check(Compat.profile("9.6.44",9006043)==null);
        check(Compat.profile(null,0)==null);
        String[] codes={"main","search","social","mine"};
        String[] titles={"首页","搜索","笔记","我的"};
        Layout bar=new Layout(codes);
        check(Arrays.equals(Compat.structure(bar,4),codes));
        check(Compat.structure(bar,3)==null);
        bar.other.addAll(bar.unknown);
        check(Compat.structure(bar,4)==null);
        bar.other.clear();
        bar.unknown.get(1).y=3;
        check(Compat.structure(bar,4)==null);
        bar.unknown.get(1).y=1;
        bar.unknown.get(1).x=null;
        check(Compat.structure(bar,4)==null);
        check(Compat.structure(new Layout("main","main","mine"),3)==null);
        check(Compat.structure(new Layout("main","social"),2)==null);
        check(Compat.supports(codes,titles));
        check(Compat.supports(null,titles));
        check(Compat.supports(null,new String[]{"首页","关注","我的"}));
        check(!Compat.supports(codes,new String[]{"首页","关注","搜索","我的"}));
        check(!Compat.supports(null,new String[]{"首页","关注","关注","我的"}));
        check(!Compat.supports(null,new String[]{"首页","","我的"}));
        check(!Compat.supports(null,new String[]{"首页","关注","歌单"}));
        check(Compat.label("关注，未选中").equals("关注"));
        check(Compat.label("关注我的人").isEmpty());
        check(Compat.label("笔记").equals("笔记"));
        check(Compat.label(null).isEmpty());
        System.out.println(tests+" compatibility checks passed");
    }
}
