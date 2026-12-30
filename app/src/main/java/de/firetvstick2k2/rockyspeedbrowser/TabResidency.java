package de.firetvstick2k2.rockyspeedbrowser;

/** Limits live renderers independently of the much larger address/title tab list. */
final class TabResidency {
    static final int MAX_RESIDENT=12;
    private TabResidency(){}
    static int count(boolean[] loaded){
        int count=0;for(boolean value:loaded)if(value)count++;return count;
    }
    /** For a new renderer, pick the least recently used loaded inactive tab. Never choose current or protected tabs. */
    static int victim(long[] lastUsed,boolean[] loaded,int active,int protectedIndex){
        if(lastUsed.length!=loaded.length||count(loaded)<MAX_RESIDENT)return -1;
        int selected=-1;
        for(int i=0;i<loaded.length;i++){
            if(!loaded[i]||i==active||i==protectedIndex)continue;
            if(selected<0||lastUsed[i]<lastUsed[selected])selected=i;
        }
        return selected;
    }
}
