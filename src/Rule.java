package dev.haven.cloudtrim;

final class Rule {
    // state 1 = automatic, 2 = disabled, 11..13 = explicit position in a three-item bar.
    static int select(int state,String[] codes,String[] titles,boolean[] labels,boolean[] linked){
        int n=codes.length;
        if(n<2)return -1;
        if(state>=11 && state<=13)return n==3?state-11:-1;
        if(state!=1)return -1;
        int best=0,found=-1;
        for(int i=0;i<n;i++){
            String title=titles[i]==null?"":titles[i].trim();
            int score=labels[i] || "关注".equals(title)?3:
                "follow".equals(codes[i])?2:
                n==3 && "social".equals(codes[i]) && title.isEmpty()?1:0;
            if(score>best){best=score;found=i;}
            else if(score>0 && score==best)found=-2;
        }
        return found>=0 && !linked[found]?-2:found;
    }
}
