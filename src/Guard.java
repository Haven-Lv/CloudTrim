package dev.haven.cloudtrim;

/** Holds only the current bar's direct child identities. */
final class Guard {
    // Reject late replies from superseded requests. Zero means no confirmed mode.
    static final class Sync {
        int mode, serial;
        boolean busy;
        static boolean valid(int value){return value==1 || value==2 || value==Rule.SMART || (value>=11 && value<=13);}
        Sync(int cached){mode=valid(cached)?cached:0;}
        int begin(){busy=true;return ++serial;}
        boolean finish(int id,int value){
            if(!busy || id!=serial)return false;
            busy=false;
            if(valid(value))mode=value;
            return true;
        }
    }
    static boolean confirmed(int mode,int index,int visible,int total,boolean gone){
        if(!gone || total<2 || visible!=total-1 || index<0 || index>=total)return false;
        return mode==1 || (total==3 && mode==11+index);
    }
    static boolean smartConfirmed(int hidden,int visible,int total,boolean gone){
        return gone && hidden>0 && visible>0 && hidden+visible==total;
    }
    interface Bar {
        int count();
        Object child(int i);
        boolean gone(int i);
        void hide(int i);
    }
    private Object[] children;
    private boolean[] targets;
    static final int REBIND=1, UNCHANGED=2, REPAIRED=3;
    void bind(Bar bar,int target){
        boolean[] selected=new boolean[bar.count()];
        if(target>=0)selected[target]=true;
        bind(bar,selected);
    }
    void bind(Bar bar,boolean[] selected){
        children=new Object[bar.count()];
        for(int i=0;i<children.length;i++)children[i]=bar.child(i);
        targets=selected.clone();
    }
    int frame(Bar bar){
        if(children==null || bar.count()!=children.length)return REBIND;
        for(int i=0;i<children.length;i++)if(children[i]!=bar.child(i))return REBIND;
        int result=UNCHANGED;
        for(int i=0;i<targets.length;i++)if(targets[i] && !bar.gone(i)){
            bar.hide(i);
            result=REPAIRED;
        }
        return result;
    }
}
