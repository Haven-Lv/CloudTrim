package dev.haven.cloudtrim;

/** Holds only the current bar's direct child identities. */
final class Guard {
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
