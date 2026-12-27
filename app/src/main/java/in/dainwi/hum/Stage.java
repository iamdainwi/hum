package in.dainwi.hum;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;

/** Holds the library, with the page of the current song sliding up over it. */
final class Stage extends FrameLayout {
    static final TimeInterpolator EASE = new PathInterpolator(0.2f, 0f, 0f, 1f);

    private final LibraryPage library;
    private final View song;
    private final VelocityTracker speed = VelocityTracker.obtain();
    private final float density;
    private final int slop;

    private ValueAnimator motion;
    private float open;

    private Pull pull;
    private boolean spent;
    private int finger;
    private float downX;
    private float downY;
    private float startY;
    private float pulled;

    Stage(Context context, LibraryPage library, View song) {
        super(context);
        this.library = library;
        this.song = song;
        density = context.getResources().getDisplayMetrics().density;
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
        addView(library);
        addView(song);
        place(0);
    }

    /** True when the song's page is open or on its way there. */
    boolean isSongOpen() {
        return songOpen;
    }

    private boolean songOpen;

    void show(boolean songPage, boolean smoothly) {
        ValueAnimator old = motion;
        motion = null;
        if (old != null) old.cancel();
        pull = null;
        songOpen = songPage;
        final float target = songPage ? 1 : 0;
        if (!smoothly || open == target) {
            place(target);
            return;
        }
        motion = ValueAnimator.ofFloat(open, target);
        motion.setDuration((long) (140 + 160 * Math.abs(target - open)));
        motion.setInterpolator(EASE);
        motion.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator animation) {
                place((Float) animation.getAnimatedValue());
            }
        });
        motion.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (motion != animation) return;
                motion = null;
                place(target);
            }
        });
        motion.start();
    }

    private void place(float to) {
        open = to;
        library.setVisibility(to < 1 ? VISIBLE : INVISIBLE);
        song.setVisibility(to > 0 ? VISIBLE : INVISIBLE);
        song.setTranslationY((1 - to) * getHeight());
    }

    @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (changed) place(open);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            if (motion != null) motion.end();
            speed.clear();
            pull = null;
            spent = false;
            finger = event.getPointerId(0);
            downX = event.getX();
            downY = event.getY();
        }
        speed.addMovement(event);
        return super.dispatchTouchEvent(event);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent event) {
        return event.getActionMasked() == MotionEvent.ACTION_MOVE && startsPull(event);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        int index = event.findPointerIndex(finger);
        if (index < 0) {
            // Another finger is still down, but the one that was pulling has gone.
            settle(0);
        } else if (action == MotionEvent.ACTION_MOVE) {
            if (pull != null || startsPull(event)) {
                pulled = event.getY(index) - startY;
                place(pull.openness(pulled));
            }
        } else if (action == MotionEvent.ACTION_UP) {
            speed.computeCurrentVelocity(1000);
            settle(speed.getYVelocity(finger));
        } else if (action == MotionEvent.ACTION_CANCEL) {
            settle(0);
        }
        return true;
    }

    private void settle(float velocity) {
        spent = true;
        if (pull != null) show(pull.endsOpen(pulled, velocity), true);
    }

    /** Up from the bar at the bottom opens the song. Down from anywhere on its page closes it. */
    private boolean startsPull(MotionEvent event) {
        int index = event.findPointerIndex(finger);
        if (spent || index < 0) return false;
        float dx = event.getX(index) - downX;
        float dy = event.getY(index) - downY;
        if (Math.abs(dy) < slop || Math.abs(dy) < Math.abs(dx)) return false;
        if (songOpen ? dy < 0 : dy > 0 || !library.isOnBar(downY)) return false;
        startY = event.getY(index);
        pulled = 0;
        pull = new Pull(songOpen, getHeight(), 600 * density);
        return true;
    }
}
