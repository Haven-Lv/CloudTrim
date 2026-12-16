package dev.haven.cloudtrim;
public class RuleTest {
    static int n;
    static void check(int expected,int state,String title,boolean label,boolean linked,String... codes){
        int len=codes.length;
        String[] titles=new String[len];
        boolean[] labels=new boolean[len],links=new boolean[len];
        java.util.Arrays.fill(links,linked);
        if(len>1){titles[1]=title;labels[1]=label;}
        int idx=Rule.select(state,codes,titles,labels,links);
        if(idx!=expected)throw new AssertionError(n+" : "+idx+" != "+expected);
        n++;
    }
    public static void main(String[] args){
        check(1,1,"关注",false,true,"main","social","mine");
        check(-1,1,null,false,true,"main","social","mine");
        check(-1,1,"社区",false,true,"main","social","mine");
        check(-1,1,null,false,true,"main","social","voice","mine");
        check(1,1,null,true,true,"main","other","mine");
        check(1,1,"关注",false,true,"main","other","mine");
        check(2,1,null,false,true,"main","social","follow");
        check(0,1,null,false,true,"follow","mine");
        check(-1,2,"关注",true,true,"main","follow","mine");
        check(-1,0,null,false,true,"main","follow","mine");
        check(-1,1,null,false,true,"follow");
        check(-1,1,null,false,true);
        check(-2,1,null,false,false,"main","follow","mine");
        check(-2,1,null,false,true,"main","follow","follow");
        check(-1,1,null,false,true,null,"following","关注");
        for(int i=11;i<=13;i++)check(i-11,i,null,false,false,"a","b","c");
        check(-1,12,null,false,true,"main","mine");
        check(-1,12,null,false,true,"main","social","voice","mine");
        check(-1,1,"笔记",true,true,"main","social","mine");
        String[] four={"首页","搜索","笔记","我的"};
        boolean[] links={true,true,true,true}, targets=new boolean[4];
        if(!Rule.name("main","首页true",false).equals("首页"))throw new AssertionError();
        if(Rule.smart("关注",four,links,targets)!=-1)throw new AssertionError();
        if(Rule.smart("笔记",four,links,targets)!=1 || !targets[2] || targets[1])throw new AssertionError();
        if(Rule.smart("搜索|笔记",four,links,targets)!=2 || !targets[1] || !targets[2] || targets[0] || targets[3])throw new AssertionError();
        if(Rule.smart("首页|搜索|笔记|我的",four,links,targets)!=-3 || targets[1])throw new AssertionError();
        if(Rule.smart("笔记",new String[]{"首页","笔记","笔记","我的"},links,targets)!=-2)throw new AssertionError();
        links[2]=false;
        if(Rule.smart("搜索|笔记",four,links,targets)!=-2 || targets[1])throw new AssertionError();
        for(String title:new String[]{"关注","笔记"}){
            if(Rule.smart("关注|笔记",new String[]{"首页",title,"我的"},new boolean[]{true,true,true},new boolean[3])!=1)throw new AssertionError();
        }
        System.out.println("Smart selection passed");
        System.out.println(n+" tests passed");
    }
}
