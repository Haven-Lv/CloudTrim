package dev.haven.cloudtrim;

final class Rule {
    static final int SMART=3;
    static String name(String code,String title,boolean follow){
        String t=title==null?"":title.trim();
        if("main".equals(code))t=t.replaceFirst("(true|false)$","");
        if(t.isEmpty()){
            if(follow || "follow".equals(code))return "关注";
            if("main".equals(code))return "首页";
            if("search".equals(code))return "搜索";
            if("mine".equals(code))return "我的";
        }
        return t.matches("[一-龥A-Za-z0-9_· -]{1,16}")?t:"";
    }
    static boolean contains(String list,String name){
        return !name.isEmpty() && ("|"+list+"|").contains("|"+name+"|");
    }
    static int smart(String selected,String[] names,boolean[] linked,boolean[] targets){
        java.util.Arrays.fill(targets,false);
        int count=0;
        java.util.HashSet<String> seen=new java.util.HashSet<>();
        for(int i=0;i<names.length;i++){
            if(!contains(selected,names[i]))continue;
            if(!linked[i] || !seen.add(names[i]))return -2;
            count++;
        }
        if(count==0)return -1;
        if(count==names.length)return -3;
        for(int i=0;i<names.length;i++)targets[i]=contains(selected,names[i]);
        return count;
    }
    // state 1 = automatic, 2 = disabled, 11..13 = explicit position in a three-item bar.
    static int select(int state,String[] codes,String[] titles,boolean[] labels,boolean[] linked){
        int n=codes.length;
        if(n<2)return -1;
        if(state>=11 && state<=13)return n==3?state-11:-1;
        if(state!=1)return -1;
        int best=0,found=-1;
        for(int i=0;i<n;i++){
            String title=titles[i]==null?"":titles[i].trim();
            if("笔记".equals(title))continue;
            int score=(labels[i] || "关注".equals(title))?3:("follow".equals(codes[i])?2:0);
            if(score>best){best=score;found=i;}
            else if(score>0 && score==best)found=-2;
        }
        return found>=0 && !linked[found]?-2:found;
    }
}
