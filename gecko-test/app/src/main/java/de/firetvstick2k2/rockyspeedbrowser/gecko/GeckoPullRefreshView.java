package de.firetvstick2k2.rockyspeedbrowser.gecko;

import android.content.Context;
import android.view.MotionEvent;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoView;
import org.mozilla.geckoview.PanZoomController;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Consult APZ on DOWN, forward each motion event exactly once, reload only on deliberate release.
 * We do not replace the site's touch handlers or force overscroll when CSS disallows it.
 */
final class GeckoPullRefreshView extends GeckoView {
    private final GeckoPullGesture gesture;
    private final BooleanSupplier eligible;
    private final Consumer<Boolean> hint;
    private final Runnable refreshPage;
    private boolean hintVisible;
    GeckoPullRefreshView(Context context,BooleanSupplier eligible,Consumer<Boolean> hint,Runnable refreshPage){
        super(context);this.eligible=eligible;this.hint=hint;this.refreshPage=refreshPage;
        gesture=new GeckoPullGesture(getResources().getDisplayMetrics().density);
    }
    void cancelPull(){gesture.cancel();updateHint();}
    private void updateHint(){
        boolean next=gesture.ready()&&eligible.getAsBoolean();
        if(next!=hintVisible){hintVisible=next;hint.accept(next);}
    }
    @Override public boolean onTouchEvent(MotionEvent event){
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            cancelPull();
            if(!eligible.getAsBoolean()||event.getPointerCount()!=1||event.getToolType(0)!=MotionEvent.TOOL_TYPE_FINGER)
                return super.onTouchEvent(event);
            long token=gesture.begin(event.getX(),event.getY(),event.getEventTime());
            GeckoSession session=getSession();
            // The async detail dispatch already delivers DOWN to Gecko.
            // Never send that same event a second time.
            try{
                super.onTouchEventForDetailResult(event).accept(result->{
                    if(!gesture.current(token))return;
                    boolean safe=result!=null&&getSession()==session&&eligible.getAsBoolean()
                        &&(result.handledResult()==PanZoomController.INPUT_RESULT_HANDLED
                            ||result.handledResult()==PanZoomController.INPUT_RESULT_UNHANDLED)
                        &&(result.scrollableDirections()&PanZoomController.SCROLLABLE_FLAG_TOP)==0
                        &&(result.overscrollDirections()&PanZoomController.OVERSCROLL_FLAG_VERTICAL)!=0;
                    gesture.detail(token,safe);updateHint();
                },error->{if(gesture.current(token))cancelPull();});
            }catch(RuntimeException error){cancelPull();}
            return true;
        }
        if(!eligible.getAsBoolean()||event.getPointerCount()!=1||action==MotionEvent.ACTION_POINTER_DOWN
            ||action==MotionEvent.ACTION_POINTER_UP||action==MotionEvent.ACTION_CANCEL)cancelPull();
        if(action==MotionEvent.ACTION_MOVE){gesture.move(event.getX(),event.getY());updateHint();}
        if(action==MotionEvent.ACTION_UP){
            boolean reload=gesture.finish(event.getX(),event.getY(),event.getEventTime());
            updateHint();
            boolean handled=super.onTouchEvent(event);
            if(reload&&eligible.getAsBoolean())refreshPage.run();
            return handled;
        }
        return super.onTouchEvent(event);
    }
}
