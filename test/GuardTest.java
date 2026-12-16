package dev.haven.cloudtrim;
public class GuardTest implements Guard.Bar {
    static class Item {boolean gone;}
    Item home=new Item(),social=new Item(),mine=new Item();
    Item[] items={home,social,mine};
    int changes;
    public int count(){return items.length;}
    public Object child(int i){return items[i];}
    public boolean gone(int i){return items[i].gone;}
    public void hide(int i){items[i].gone=true;changes++;}
    void expect(boolean ok){if(!ok)throw new AssertionError();}
    void syncCases(){
        Guard.Sync s=new Guard.Sync(1);
        int first=s.begin();
        expect(s.busy && s.mode==1);
        expect(s.finish(first,0) && !s.busy && s.mode==1);
        int retry=s.begin();
        expect(!s.finish(first,2) && s.busy && s.mode==1);
        expect(s.finish(retry,12) && s.mode==12);
        expect(!s.finish(retry,1) && s.mode==12);
        s=new Guard.Sync(s.mode);
        expect(s.mode==12 && s.finish(s.begin(),-1) && s.mode==12);
        expect(s.finish(s.begin(),13) && s.mode==13);
        expect(s.finish(s.begin(),2) && s.mode==2);
        s=new Guard.Sync(s.mode);
        expect(s.mode==2 && s.finish(s.begin(),0) && s.mode==2);
        expect(s.finish(s.begin(),1) && s.mode==1);
        s=new Guard.Sync(14);
        expect(s.mode==0 && s.finish(s.begin(),0) && s.mode==0);
        expect(s.finish(s.begin(),11) && s.mode==11);
        System.out.println("Sync passed: cache, timeout, stale reply, manual position, disabled, empty cache");
    }
    void run(){
        syncCases();
        expect(Guard.confirmed(1,1,2,3,true));
        expect(Guard.confirmed(12,1,2,3,true));
        expect(!Guard.confirmed(1,1,2,3,false));
        expect(!Guard.confirmed(1,1,3,3,true));
        expect(!Guard.confirmed(1,1,0,3,true));
        expect(!Guard.confirmed(2,1,2,3,true));
        expect(!Guard.confirmed(13,1,2,3,true));
        expect(!Guard.confirmed(1,-1,2,3,true));
        expect(new Guard.Sync(Rule.SMART).mode==Rule.SMART);
        expect(Guard.smartConfirmed(2,2,4,true));
        expect(!Guard.smartConfirmed(2,3,4,true));
        expect(!Guard.smartConfirmed(2,2,4,false));
        expect(!Guard.smartConfirmed(4,0,4,true));
        Guard g=new Guard();
        items=new Item[]{home,new Item(),social,mine};
        g.bind(this,new boolean[]{false,true,true,false});
        expect(g.frame(this)==Guard.REPAIRED && gone(1) && gone(2) && !gone(0) && !gone(3));
        social.gone=false;
        expect(g.frame(this)==Guard.REPAIRED && gone(2));
        items=new Item[]{home,social,mine};social.gone=false;changes=0;
        g=new Guard();
        expect(g.frame(this)==Guard.REBIND);
        g.bind(this,1);
        expect(g.frame(this)==Guard.REPAIRED && social.gone);
        for(int i=0;i<100000;i++)expect(g.frame(this)==Guard.UNCHANGED);
        expect(changes==1);
        for(int i=0;i<100;i++){
            social.gone=false;
            expect(g.frame(this)==Guard.REPAIRED && social.gone && !mine.gone && !home.gone);
        }
        items[1]=new Item();
        expect(g.frame(this)==Guard.REBIND && !gone(1));
        g.bind(this,1);
        expect(g.frame(this)==Guard.REPAIRED);
        items=new Item[]{home,mine,social};
        expect(g.frame(this)==Guard.REBIND && !mine.gone);
        g.bind(this,2);
        items=new Item[]{home,mine};
        expect(g.frame(this)==Guard.REBIND);
        g.bind(this,-1);
        expect(g.frame(this)==Guard.UNCHANGED && !mine.gone && !home.gone);
        items=new Item[0];
        expect(g.frame(this)==Guard.REBIND);
        System.out.println("Guard passed: 100000 stable frames, 100 reappearances, replacement, reorder, removal, no target, empty bar");
    }
    public static void main(String[] args){new GuardTest().run();}
}
