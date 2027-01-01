package de.firetvstick2k2.rockyspeedbrowser.gecko;

/** One gesture, one refresh. Unknown or stale APZ replies never authorize a reload. */
final class GeckoPullGesture {
    private final float threshold,slop;
    private long epoch,time;
    private float startX,startY,dx,dy;
    private boolean tracking,allowed;
    GeckoPullGesture(float density){threshold=92*density;slop=20*density;}
    long begin(float x,float y,long now){
        epoch++;time=now;startX=x;startY=y;dx=0;dy=0;tracking=true;allowed=false;return epoch;
    }
    void detail(long token,boolean canOverscroll){
        if(tracking&&token==epoch){if(canOverscroll)allowed=true;else cancel();}
    }
    void move(float x,float y){
        if(!tracking)return;dx=x-startX;dy=y-startY;
        if(dy < -slop||Math.abs(dx)>Math.max(slop*1.5f,Math.max(0,dy)*0.7f))cancel();
    }
    boolean ready(){return tracking&&allowed&&dy>=threshold&&dy>=Math.abs(dx)*1.5f;}
    boolean finish(float x,float y,long now){
        move(x,y);boolean refresh=ready()&&now>=time&&now-time<=2500;
        cancel();return refresh;
    }
    void cancel(){epoch++;tracking=false;allowed=false;}
    boolean current(long token){return tracking&&epoch==token;}
}
