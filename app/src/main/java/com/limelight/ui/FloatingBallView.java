package com.limelight.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Movie;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.preference.PreferenceManager;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

import java.io.File;

public class FloatingBallView extends View {

    private static final String PREF_POSITION_X = "floating_ball_position_x";
    private static final String PREF_POSITION_Y = "floating_ball_position_y";

    public interface OnBallClickListener {
        void onClick(FloatingBallView view);
    }

    private OnBallClickListener ballClickListener;
    private int ballSize = 56;
    private Bitmap ballBitmap;
    private Movie ballMovie;
    private long movieStartTime = 0;
    private String loadedPath = null;

    private final Paint circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clipPath = new Path();

    private final int touchSlop;
    private float downRawX;
    private float downRawY;
    private float startX;
    private float startY;
    private boolean dragging;
    private boolean positionInitialized;
    private ValueAnimator snapAnimator;

    public FloatingBallView(Context context) {
        this(context, null);
    }

    public FloatingBallView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public FloatingBallView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();

        circlePaint.setColor(0xA6222222);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(Math.max(1, context.getResources().getDisplayMetrics().density));
        borderPaint.setColor(0x80FFFFFF);
        iconPaint.setColor(Color.WHITE);
        iconPaint.setStrokeWidth(Math.max(2, 3 * context.getResources().getDisplayMetrics().density));
        iconPaint.setStrokeCap(Paint.Cap.ROUND);
        setClickable(true);
    }

    public void setOnBallClickListener(OnBallClickListener listener) {
        this.ballClickListener = listener;
    }

    public void setBallSize(int size) {
        size = Math.max(24, Math.min(300, size));
        if (size == ballSize && getLayoutParams() != null
                && getLayoutParams().width == size) {
            return;
        }
        ballSize = size;
        ViewGroup.LayoutParams params = getLayoutParams();
        if (params != null) {
            params.width = size;
            params.height = size;
            setLayoutParams(params);
        }
        invalidate();
    }

    public void setBallImage(String path) {
        if (path == null) {
            path = "";
        }
        if (path.equals(loadedPath)) {
            return;
        }
        loadedPath = path;
        ballBitmap = null;
        ballMovie = null;
        movieStartTime = 0;

        if (!path.isEmpty()) {
            File file = new File(path);
            if (file.exists()) {
                if (path.toLowerCase().endsWith(".gif")) {
                    ballMovie = Movie.decodeFile(path);
                }
                else {
                    ballBitmap = BitmapFactory.decodeFile(path);
                }
            }
            if (ballMovie == null && ballBitmap == null && path.toLowerCase().endsWith(".gif")) {
                ballBitmap = BitmapFactory.decodeFile(path);
            }
        }
        invalidate();
    }

    public boolean isOnLeftHalf() {
        View parent = (View) getParent();
        if (parent == null || parent.getWidth() == 0) {
            return true;
        }
        return getX() + getWidth() / 2f < parent.getWidth() / 2f;
    }

    private final View.OnLayoutChangeListener parentLayoutChangeListener = new View.OnLayoutChangeListener() {
        @Override
        public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                   int oldLeft, int oldTop, int oldRight, int oldBottom) {
            handleParentSizeChanged(oldRight - oldLeft, oldBottom - oldTop,
                    right - left, bottom - top);
        }
    };

    private View parentView;

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        parentView = (View) getParent();
        if (parentView != null) {
            parentView.removeOnLayoutChangeListener(parentLayoutChangeListener);
            parentView.addOnLayoutChangeListener(parentLayoutChangeListener);
        }
        post(new Runnable() {
            @Override
            public void run() {
                placeInitially();
            }
        });
    }

    @Override
    protected void onDetachedFromWindow() {
        if (snapAnimator != null) {
            snapAnimator.cancel();
            snapAnimator = null;
        }
        if (parentView != null) {
            parentView.removeOnLayoutChangeListener(parentLayoutChangeListener);
            parentView = null;
        }
        positionInitialized = false;
        super.onDetachedFromWindow();
    }

    private void handleParentSizeChanged(int oldWidth, int oldHeight, int newWidth, int newHeight) {
        if (newWidth <= 0 || newHeight <= 0) {
            return;
        }
        if (!positionInitialized) {
            placeInitially();
            return;
        }
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        if (oldWidth <= 0 || oldHeight <= 0) {
            clampPosition();
            savePosition(getX(), getY());
            return;
        }
        if (oldWidth == newWidth && oldHeight == newHeight) {
            return;
        }

        // Keep the ball at the same relative position when the screen/window size
        // changes (for example, when entering a stream from landscape or when the
        // system bars are shown/hidden).
        float oldMaxX = Math.max(0, oldWidth - getWidth());
        float oldMaxY = Math.max(0, oldHeight - getHeight());
        float newMaxX = Math.max(0, newWidth - getWidth());
        float newMaxY = Math.max(0, newHeight - getHeight());
        float normalizedX = oldMaxX > 0 ? Math.max(0, Math.min(1, getX() / oldMaxX)) : 0f;
        float normalizedY = oldMaxY > 0 ? Math.max(0, Math.min(1, getY() / oldMaxY)) : 0f;

        if (snapAnimator != null) {
            snapAnimator.cancel();
        }
        setX(Math.max(0, Math.min(newMaxX, normalizedX * newMaxX)));
        setY(Math.max(0, Math.min(newMaxY, normalizedY * newMaxY)));
        savePosition(getX(), getY());
    }

    private void placeInitially() {
        if (positionInitialized) {
            return;
        }
        View parent = (View) getParent();
        if (parent == null || parent.getWidth() == 0 || getWidth() == 0) {
            return;
        }

        float maxX = Math.max(0, parent.getWidth() - getWidth());
        float maxY = Math.max(0, parent.getHeight() - getHeight());
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getContext());
        float savedX = prefs.getFloat(PREF_POSITION_X, Float.NaN);
        float savedY = prefs.getFloat(PREF_POSITION_Y, Float.NaN);
        if (!Float.isNaN(savedX) && !Float.isNaN(savedY)) {
            setX(Math.max(0, Math.min(maxX, savedX * maxX)));
            setY(Math.max(0, Math.min(maxY, savedY * maxY)));
        }
        else {
            setX(maxX);
            setY(maxY / 2f);
        }
        positionInitialized = true;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (!positionInitialized) {
            post(new Runnable() {
                @Override
                public void run() {
                    placeInitially();
                }
            });
        }
        else {
            clampPosition();
            snapToEdge();
        }
    }

    private void clampPosition() {
        View parent = (View) getParent();
        if (parent == null) {
            return;
        }
        float maxX = Math.max(0, parent.getWidth() - getWidth());
        float maxY = Math.max(0, parent.getHeight() - getHeight());
        setX(Math.max(0, Math.min(maxX, getX())));
        setY(Math.max(0, Math.min(maxY, getY())));
    }

    private void snapToEdge() {
        View parent = (View) getParent();
        if (parent == null || parent.getWidth() == 0) {
            return;
        }
        float maxX = Math.max(0, parent.getWidth() - getWidth());
        float targetX = isOnLeftHalf() ? 0 : maxX;
        float targetY = Math.max(0, Math.min(parent.getHeight() - getHeight(), getY()));

        if (snapAnimator != null) {
            snapAnimator.cancel();
        }
        snapAnimator = ValueAnimator.ofFloat(getX(), targetX);
        snapAnimator.setDuration(180);
        snapAnimator.setInterpolator(new DecelerateInterpolator());
        snapAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                setX((Float) animation.getAnimatedValue());
            }
        });
        snapAnimator.start();
        setY(targetY);
        savePosition(targetX, targetY);
    }

    private void savePosition(float x, float y) {
        View parent = (View) getParent();
        if (parent == null) {
            return;
        }
        float maxX = Math.max(0, parent.getWidth() - getWidth());
        float maxY = Math.max(0, parent.getHeight() - getHeight());
        float normalizedX = maxX > 0 ? Math.max(0, Math.min(1, x / maxX)) : 0f;
        float normalizedY = maxY > 0 ? Math.max(0, Math.min(1, y / maxY)) : 0f;
        PreferenceManager.getDefaultSharedPreferences(getContext())
                .edit()
                .putFloat(PREF_POSITION_X, normalizedX)
                .putFloat(PREF_POSITION_Y, normalizedY)
                .apply();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (snapAnimator != null) {
                    snapAnimator.cancel();
                }
                downRawX = event.getRawX();
                downRawY = event.getRawY();
                startX = getX();
                startY = getY();
                dragging = false;
                return true;

            case MotionEvent.ACTION_MOVE:
                float dx = event.getRawX() - downRawX;
                float dy = event.getRawY() - downRawY;
                if (!dragging && Math.hypot(dx, dy) > touchSlop) {
                    dragging = true;
                }
                if (dragging) {
                    View parent = (View) getParent();
                    if (parent != null) {
                        float maxX = Math.max(0, parent.getWidth() - getWidth());
                        float maxY = Math.max(0, parent.getHeight() - getHeight());
                        setX(Math.max(0, Math.min(maxX, startX + dx)));
                        setY(Math.max(0, Math.min(maxY, startY + dy)));
                    }
                }
                return true;

            case MotionEvent.ACTION_UP:
                if (dragging) {
                    snapToEdge();
                }
                else {
                    performClick();
                }
                dragging = false;
                return true;

            case MotionEvent.ACTION_CANCEL:
                if (dragging) {
                    snapToEdge();
                }
                dragging = false;
                return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        super.performClick();
        if (ballClickListener != null) {
            ballClickListener.onClick(this);
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float radius = Math.min(getWidth(), getHeight()) / 2f;
        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;

        clipPath.reset();
        clipPath.addCircle(centerX, centerY, radius, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clipPath);

        if (ballMovie != null) {
            long now = SystemClock.uptimeMillis();
            if (movieStartTime == 0) {
                movieStartTime = now;
            }
            int duration = ballMovie.duration();
            if (duration == 0) {
                duration = 1000;
            }
            int time = (int) ((now - movieStartTime) % duration);
            ballMovie.setTime(time);
            float scale = Math.max((float) getWidth() / ballMovie.width(),
                    (float) getHeight() / ballMovie.height());
            canvas.save();
            canvas.translate((getWidth() - ballMovie.width() * scale) / 2f,
                    (getHeight() - ballMovie.height() * scale) / 2f);
            canvas.scale(scale, scale);
            ballMovie.draw(canvas, 0, 0);
            canvas.restore();
            postInvalidateOnAnimation();
        }
        else if (ballBitmap != null && !ballBitmap.isRecycled()) {
            float scale = Math.max((float) getWidth() / ballBitmap.getWidth(),
                    (float) getHeight() / ballBitmap.getHeight());
            float drawWidth = ballBitmap.getWidth() * scale;
            float drawHeight = ballBitmap.getHeight() * scale;
            RectF dest = new RectF((getWidth() - drawWidth) / 2f, (getHeight() - drawHeight) / 2f,
                    (getWidth() + drawWidth) / 2f, (getHeight() + drawHeight) / 2f);
            canvas.drawBitmap(ballBitmap, null, dest, null);
        }
        else {
            canvas.drawCircle(centerX, centerY, radius, circlePaint);
            float lineWidth = radius * 0.9f;
            float left = centerX - lineWidth / 2f;
            float right = centerX + lineWidth / 2f;
            float spacing = radius * 0.28f;
            canvas.drawLine(left, centerY - spacing, right, centerY - spacing, iconPaint);
            canvas.drawLine(left, centerY, right, centerY, iconPaint);
            canvas.drawLine(left, centerY + spacing, right, centerY + spacing, iconPaint);
        }

        canvas.restore();
        if (ballMovie == null && (ballBitmap == null || ballBitmap.isRecycled())) {
            canvas.drawCircle(centerX, centerY, radius - borderPaint.getStrokeWidth() / 2f,
                    borderPaint);
        }
    }
}
