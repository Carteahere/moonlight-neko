package com.limelight.ui;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.SurfaceTexture;
import android.text.InputType;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.TextureView;
import android.view.View;
import android.view.ViewParent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.FrameLayout;

import com.limelight.binding.input.StreamInputConnection;
import com.limelight.nvstream.NvConnection;

public class StreamView extends FrameLayout
        implements SurfaceHolder.Callback, TextureView.SurfaceTextureListener {

    public interface SurfaceListener {
        void onStreamSurfaceAvailable(Surface surface, int width, int height);
        void onStreamSurfaceSizeChanged(Surface surface, int width, int height);
        void onStreamSurfaceDestroyed(Surface surface);
    }

    private double desiredAspectRatio;
    private InputCallbacks inputCallbacks;
    private SurfaceListener surfaceListener;
    private NvConnection nvConnection;

    public void setNvConnection(NvConnection conn) {
        this.nvConnection = conn;
    }

    private final SurfaceView surfaceChild;
    private final TextureView textureChild;
    private boolean useTextureView = false;

    private Surface outputSurface;
    private float videoZoom = 1f;
    private float videoRotation = 0f;

    public void setDesiredAspectRatio(double aspectRatio) {
        this.desiredAspectRatio = aspectRatio;
    }

    public void setInputCallbacks(InputCallbacks callbacks) {
        this.inputCallbacks = callbacks;
    }

    public void setSurfaceListener(SurfaceListener listener) {
        this.surfaceListener = listener;
    }

    public void setUseTextureView(boolean useTexture) {
        this.useTextureView = useTexture;
        surfaceChild.setVisibility(useTexture ? View.GONE : View.VISIBLE);
        textureChild.setVisibility(useTexture ? View.VISIBLE : View.GONE);
    }

    public boolean isUsingTextureView() {
        return useTextureView;
    }

    public View getRenderView() {
        return useTextureView ? textureChild : surfaceChild;
    }

    public boolean isSurfaceValid() {
        if (useTextureView) {
            return outputSurface != null && outputSurface.isValid();
        }
        return surfaceChild.getHolder().getSurface() != null
                && surfaceChild.getHolder().getSurface().isValid();
    }

    public void setVideoTransform(float zoom, float rotation) {
        videoZoom = Math.max(0.2f, Math.min(4f, zoom));
        videoRotation = rotation;
        applyTransform();
    }

    public StreamView(Context context) {
        super(context);
        surfaceChild = new SurfaceView(context);
        textureChild = new TextureView(context);
        init();
    }

    public StreamView(Context context, AttributeSet attrs) {
        super(context, attrs);
        surfaceChild = new SurfaceView(context);
        textureChild = new TextureView(context);
        init();
    }

    public StreamView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        surfaceChild = new SurfaceView(context);
        textureChild = new TextureView(context);
        init();
    }

    @TargetApi(21)
    public StreamView(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        surfaceChild = new SurfaceView(context);
        textureChild = new TextureView(context);
        init();
    }

    private void init() {
        setClipChildren(false);
        setClipToPadding(false);
        addView(surfaceChild, new LayoutParams(LayoutParams.MATCH_PARENT,
                LayoutParams.MATCH_PARENT));
        surfaceChild.getHolder().addCallback(this);

        addView(textureChild, new LayoutParams(LayoutParams.MATCH_PARENT,
                LayoutParams.MATCH_PARENT));
        textureChild.setSurfaceTextureListener(this);
        textureChild.setVisibility(View.GONE);
    }

    private void applyTransform() {
        if (useTextureView) {
            applyTextureTransform();
        }
        else {
            applySurfaceZoom();
        }
    }

    private void applySurfaceZoom() {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        LayoutParams params = (LayoutParams) surfaceChild.getLayoutParams();
        params.gravity = android.view.Gravity.CENTER;
        if (Math.abs(videoZoom - 1f) < 0.01f) {
            params.width = LayoutParams.MATCH_PARENT;
            params.height = LayoutParams.MATCH_PARENT;
        }
        else {
            params.width = Math.round(width * videoZoom);
            params.height = Math.round(height * videoZoom);
        }
        surfaceChild.setLayoutParams(params);
    }

    private void applyTextureTransform() {
        if (textureChild == null) {
            return;
        }
        int width = textureChild.getWidth();
        int height = textureChild.getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }

        ViewParent parent = getParent();
        float parentWidth = width;
        float parentHeight = height;
        if (parent instanceof View) {
            parentWidth = ((View) parent).getWidth();
            parentHeight = ((View) parent).getHeight();
        }

        double radians = Math.toRadians(videoRotation);
        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);

        float boxWidth = Math.abs(cos) * width + Math.abs(sin) * height;
        float boxHeight = Math.abs(sin) * width + Math.abs(cos) * height;
        float fit = Math.min(1f, Math.min(parentWidth / boxWidth, parentHeight / boxHeight));
        float scale = videoZoom * fit;

        textureChild.setPivotX(width / 2f);
        textureChild.setPivotY(height / 2f);
        textureChild.setScaleX(scale);
        textureChild.setScaleY(scale);
        textureChild.setRotation(videoRotation);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (desiredAspectRatio == 0) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            return;
        }

        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int heightSize = MeasureSpec.getSize(heightMeasureSpec);

        int measuredHeight, measuredWidth;
        if (widthSize > heightSize * desiredAspectRatio) {
            measuredHeight = heightSize;
            measuredWidth = (int) (measuredHeight * desiredAspectRatio);
        } else {
            measuredWidth = widthSize;
            measuredHeight = (int) (measuredWidth / desiredAspectRatio);
        }

        setMeasuredDimension(measuredWidth, measuredHeight);
        int childWidthSpec = MeasureSpec.makeMeasureSpec(measuredWidth, MeasureSpec.EXACTLY);
        int childHeightSpec = MeasureSpec.makeMeasureSpec(measuredHeight, MeasureSpec.EXACTLY);
        measureChildren(childWidthSpec, childHeightSpec);
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        if (!useTextureView && surfaceListener != null) {
            surfaceListener.onStreamSurfaceAvailable(holder.getSurface(),
                    holder.getSurfaceFrame().width(), holder.getSurfaceFrame().height());
        }
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        if (!useTextureView && surfaceListener != null) {
            surfaceListener.onStreamSurfaceSizeChanged(holder.getSurface(), width, height);
        }
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        if (!useTextureView && surfaceListener != null) {
            surfaceListener.onStreamSurfaceDestroyed(holder.getSurface());
        }
    }

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture surfaceTexture, int width, int height) {
        outputSurface = new Surface(surfaceTexture);
        if (useTextureView && surfaceListener != null) {
            surfaceListener.onStreamSurfaceAvailable(outputSurface, width, height);
        }
    }

    @Override
    public void onSurfaceTextureSizeChanged(SurfaceTexture surfaceTexture, int width, int height) {
        if (useTextureView && surfaceListener != null && outputSurface != null) {
            surfaceListener.onStreamSurfaceSizeChanged(outputSurface, width, height);
        }
    }

    @Override
    public boolean onSurfaceTextureDestroyed(SurfaceTexture surfaceTexture) {
        if (useTextureView && surfaceListener != null && outputSurface != null) {
            surfaceListener.onStreamSurfaceDestroyed(outputSurface);
        }
        if (outputSurface != null) {
            outputSurface.release();
            outputSurface = null;
        }
        return true;
    }

    @Override
    public void onSurfaceTextureUpdated(SurfaceTexture surfaceTexture) {
    }

    /**
     * Route IME commitText() (voice dictation, swipe typing, autocomplete) to the host.
     * Regular key events still flow through onKeyPreIme() as before.
     */
    @Override
    public InputConnection onCreateInputConnection(EditorInfo outAttrs) {
        outAttrs.inputType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_AUTO_CORRECT;
        outAttrs.imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_ACTION_NONE;
        return new StreamInputConnection(this, false, nvConnection);
    }

    @Override
    public boolean onKeyPreIme(int keyCode, KeyEvent event) {
        if (inputCallbacks != null) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                if (inputCallbacks.handleKeyDown(event)) {
                    return true;
                }
            }
            else if (event.getAction() == KeyEvent.ACTION_UP) {
                if (inputCallbacks.handleKeyUp(event)) {
                    return true;
                }
            }
        }

        return super.onKeyPreIme(keyCode, event);
    }

    public interface InputCallbacks {
        boolean handleKeyUp(KeyEvent event);
        boolean handleKeyDown(KeyEvent event);
    }
}
