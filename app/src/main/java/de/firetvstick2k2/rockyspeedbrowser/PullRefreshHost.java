package de.firetvstick2k2.rockyspeedbrowser;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/** Native lightweight pull indicator; does not inject JS or replay WebView touch events. */
final class PullRefreshHost extends FrameLayout {
    private final PullRefreshGesture gesture;
    private final BooleanSupplier allowed;
    private final LongSupplier page;
    private final Runnable refresh;
    private final TextView indicator;
    private boolean intercepted;

    PullRefreshHost(Context context,View content,BooleanSupplier allowed,LongSupplier page,Runnable refresh){
        super(context);this.allowed=allowed;this.page=page;this.refresh=refresh;
        gesture=new PullRefreshGesture(ViewConfiguration.get(context).getScaledTouchSlop(),dp(76));
        addView(content,new FrameLayout.LayoutParams(-1,-1));
        indicator=new TextView(context);indicator.setTextSize(15);indicator.setTextColor(0xffeef6ff);
        indicator.setGravity(Gravity.CENTER);indicator.setPadding(dp(13),dp(10),dp(13),dp(10));
        GradientDrawable bg=new GradientDrawable();bg.setColor(0xff071a31);bg.setStroke(dp(1),0xff20bfff);bg.setCornerRadius(dp(18));indicator.setBackground(bg);
        indicator.setElevation(dp(4));indicator.setClickable(false);indicator.setFocusable(false);
        indicator.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LayoutParams p=new LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);p.topMargin=dp(8);
        addView(indicator,p);indicator.setVisibility(GONE);
    }
    private int dp(int value){return (int)(getResources().getDisplayMetrics().density*value+.5f);}
    private void updateIndicator(){
        indicator.setText(gesture.ready()?"↻  Loslassen zum Aktualisieren":"↓  Zum Aktualisieren ziehen");
        indicator.setVisibility(VISIBLE);
    }
    private boolean update(MotionEvent ev){
        if(ev.getPointerCount()!=1){gesture.cancel();return false;}
        return gesture.move(allowed.getAsBoolean(),page.getAsLong(),ev.getPointerCount(),ev.getX(),ev.getY(),ev.getEventTime());
    }
    @Override public boolean onInterceptTouchEvent(MotionEvent ev){
        switch(ev.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                resetGesture();gesture.begin(allowed.getAsBoolean()&&ev.getPointerCount()==1,page.getAsLong(),ev.getX(),ev.getY(),ev.getEventTime());return false;
            case MotionEvent.ACTION_MOVE:
                if(update(ev)){intercepted=true;updateIndicator();return true;}return false;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_POINTER_UP:
            case MotionEvent.ACTION_CANCEL:
                cancelGesture();return false;
            default:return false;
        }
    }
    @Override public boolean onTouchEvent(MotionEvent ev){
        if(!intercepted)return super.onTouchEvent(ev);
        switch(ev.getActionMasked()){
            case MotionEvent.ACTION_MOVE:
                if(update(ev))updateIndicator();else cancelGesture();break;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_POINTER_UP:
            case MotionEvent.ACTION_CANCEL:
                cancelGesture();break;
            case MotionEvent.ACTION_UP:
                boolean fire=gesture.release(allowed.getAsBoolean(),page.getAsLong(),ev.getPointerCount(),ev.getX(),ev.getY(),ev.getEventTime());
                resetGesture();if(fire)refresh.run();break;
        }
        // Once intercepted, finish consuming that gesture even when cancelled.
        return true;
    }
    @Override public boolean dispatchTouchEvent(MotionEvent ev){
        int action=ev.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN)resetGesture();
        boolean handled=super.dispatchTouchEvent(ev);
        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL)resetGesture();
        return handled;
    }
    @Override public void requestDisallowInterceptTouchEvent(boolean disallow){
        // Respect inner web controls, nested scrollers and text selection.
        if(disallow&&!intercepted)cancelGesture();
        super.requestDisallowInterceptTouchEvent(disallow);
    }
    void cancelGesture(){gesture.cancel();indicator.setVisibility(GONE);}
    private void resetGesture(){gesture.reset();intercepted=false;indicator.setVisibility(GONE);}
}
