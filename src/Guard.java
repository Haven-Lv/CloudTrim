package dev.haven.cloudtrim;

/** Holds only the current bar's direct child identities. */
final class Guard {
    // Reject late replies from superseded requests. Zero means no confirmed mode.
    static final class Sync {
        int mode, serial;
        boolean busy;
        static boolean valid(int value){return value==1 || value==2 || (value>=11 && value<=13);}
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
    interface Bar {
        int count();
        Object child(int i);
        boolean gone(int i);
        void hide(int i);
    }
    private Object[] children;
    private int index=-1;
    static final int REBIND=1, UNCHANGED=2, REPAIRED=3;
    void bind(Bar bar,int target){
        children=new Object[bar.count()];
        for(int i=0;i<children.length;i++)children[i]=bar.child(i);
        index=target;
    }
    int frame(Bar bar){
        if(children==null || bar.count()!=children.length)return REBIND;
        for(int i=0;i<children.length;i++)if(children[i]!=bar.child(i))return REBIND;
        if(index<0 || bar.gone(index))return UNCHANGED;
        bar.hide(index);
        return REPAIRED;
    }
}
