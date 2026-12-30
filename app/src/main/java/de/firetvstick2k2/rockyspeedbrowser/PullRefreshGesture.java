package de.firetvstick2k2.rockyspeedbrowser;

/** Single-pointer downward pull that must begin at the top of the same stable page. */
final class PullRefreshGesture {
    private final float slop,threshold;
    private static final long ARM_LIMIT_MS=550;
    private boolean eligible,captured;
    private long page,downTime;
    private float startX,startY,distance;
    PullRefreshGesture(float slop,float threshold){this.slop=Math.max(1,slop);this.threshold=Math.max(this.slop+1,threshold);}
    void begin(boolean allowed,long page,float x,float y,long time){
        reset();eligible=allowed;this.page=page;startX=x;startY=y;downTime=time;
    }
    boolean move(boolean allowed,long currentPage,int pointers,float x,float y,long time){
        if(!eligible||!allowed||page!=currentPage||pointers!=1){cancel();return false;}
        float dx=Math.abs(x-startX),dy=y-startY;
        if(!captured&&time-downTime>ARM_LIMIT_MS){cancel();return false;}
        if(dy < -slop || (dx>slop && dx*1.5f>Math.max(0,dy))){cancel();return false;}
        if(!captured&&dy>slop&&dy>=dx*1.5f)captured=true;
        distance=Math.max(0,dy);return captured;
    }
    boolean ready(){return eligible&&captured&&distance>=threshold;}
    boolean release(boolean allowed,long currentPage,int pointers,float x,float y,long time){
        // A release may never arm a previously uncaptured gesture.
        boolean fire=captured&&move(allowed,currentPage,pointers,x,y,time)&&ready();
        reset();return fire;
    }
    void cancel(){eligible=false;captured=false;distance=0;}
    void reset(){cancel();page=0;downTime=0;startX=0;startY=0;}
}
