package com.example.pawinder_11.ui.swipe;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import androidx.cardview.widget.CardView;

/** Horizontal drags belong to the card; vertical drags and taps belong to its children. */
public class SwipeCardView extends CardView {
    @FunctionalInterface
    public interface OnSwipeListener {
        void onSwipe(boolean right);
    }

    private final int touchSlop;
    private OnSwipeListener swipeListener;
    private float downX;
    private float downY;
    private boolean horizontal;
    private boolean vertical;
    private boolean swipeEnabled = true;

    public SwipeCardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    public void setOnSwipeListener(OnSwipeListener listener) {
        swipeListener = listener;
    }

    public void setSwipeEnabled(boolean enabled) {
        swipeEnabled = enabled;
    }

    private void begin(MotionEvent event) {
        downX = event.getRawX();
        downY = event.getRawY();
        horizontal = false;
        vertical = false;
    }

    private boolean recognizeHorizontal(MotionEvent event) {
        if (horizontal) return true;
        if (vertical || event.getPointerCount() != 1) return false;
        float dx = Math.abs(event.getRawX() - downX);
        float dy = Math.abs(event.getRawY() - downY);
        if (dx > touchSlop && dx > dy) {
            horizontal = true;
            animate().cancel();
            setAlpha(1f);
            getParent().requestDisallowInterceptTouchEvent(true);
            return true;
        }
        if (dy > touchSlop && dy >= dx) vertical = true;
        return false;
    }

    private void moveCard(MotionEvent event) {
        float dx = event.getRawX() - downX;
        setTranslationX(dx);
        setRotation(Math.max(-20f, Math.min(20f, dx * 20f / Math.max(1, getWidth()))));
    }

    @Override
    public void requestDisallowInterceptTouchEvent(boolean disallowIntercept) {
        // ScrollView may request this on DOWN while finishing a fling. Decide the
        // new gesture direction first; once vertical, let the child scroll normally.
        if (disallowIntercept && !horizontal && !vertical) return;
        super.requestDisallowInterceptTouchEvent(disallowIntercept);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        if (!swipeEnabled) return true;
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            begin(event);
            return false;
        }
        if (event.getActionMasked() == MotionEvent.ACTION_MOVE && recognizeHorizontal(event)) {
            moveCard(event);
            return true;
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!swipeEnabled) return true;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                begin(event);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (recognizeHorizontal(event)) moveCard(event);
                return true;
            case MotionEvent.ACTION_UP:
                float dx = event.getRawX() - downX;
                float dy = event.getRawY() - downY;
                boolean dragged = horizontal;
                horizontal = false;
                float threshold =
                        Math.max(
                                touchSlop * 2f,
                                Math.min(
                                        getWidth() * 0.25f,
                                        getResources().getDisplayMetrics().density * 96f));
                if (dragged && Math.abs(dx) >= threshold && swipeListener != null) {
                    swipeListener.onSwipe(dx > 0);
                } else if (dragged) {
                    settle();
                } else if (!vertical && Math.abs(dx) <= touchSlop && Math.abs(dy) <= touchSlop) {
                    performClick();
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_POINTER_DOWN:
                if (horizontal) settle();
                horizontal = false;
                vertical = true;
                return true;
            default:
                return true;
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private void settle() {
        animate().translationX(0f).rotation(0f).setDuration(150).start();
    }
}
