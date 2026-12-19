package com.limelight.binding.input.advance_setting;

import android.os.Build;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;

import com.limelight.Game;
import com.limelight.binding.input.touch.RelativeTouchContext;
import com.limelight.binding.input.touch.TouchContext;

public class TouchController{

    final private Game game;
    final private ControllerManager controllerManager;
    final private View touchView;
    private double xFactor;
    private double yFactor;
    private final View.OnTouchListener recordingTouchListener = new View.OnTouchListener() {
        @Override
        public boolean onTouch(View v, MotionEvent event) {
            controllerManager.getElementController().getOperationRecorder().recordViewTouchEvent(event);
            return game.onTouch(v, event);
        }
    };

    public TouchController(Game game, ControllerManager controllerManager, View touchView) {
        this.game = game;
        this.controllerManager = controllerManager;
        this.touchView = touchView;
        touchView.setOnTouchListener(recordingTouchListener);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            touchView.requestUnbufferedDispatch(
                    InputDevice.SOURCE_CLASS_BUTTON |
                            InputDevice.SOURCE_CLASS_JOYSTICK |
                            InputDevice.SOURCE_CLASS_POINTER |
                            InputDevice.SOURCE_CLASS_POSITION |
                            InputDevice.SOURCE_CLASS_TRACKBALL
            );
        }

    }

    public void adjustTouchSense(int sense){
        for (TouchContext aTouchContext : game.getRelativeTouchContextMap()) {
            ((RelativeTouchContext) aTouchContext).adjustMsense(sense * 0.01);
        }
    }
    public void setTouchMode(boolean enableRelativeTouch){
        game.setTouchMode(enableRelativeTouch);
    }

    public void enableTouch(boolean enable){
        if (enable) {
            touchView.setOnTouchListener(recordingTouchListener);
        } else {
            touchView.setOnTouchListener(new View.OnTouchListener() {
                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    return true;
                }
            });
        }
    }

    public View getTouchView() {
        return touchView;
    }

    public void mouseMove(float deltaX, float deltaY, double sense){
        float preDeltaX = deltaX;
        float preDeltaY = deltaY;
        xFactor = Game.REFERENCE_HORIZ_RES / (double)touchView.getWidth() * sense;
        yFactor = Game.REFERENCE_VERT_RES / (double)touchView.getHeight() * sense;

        deltaX = (int) Math.round((double) Math.abs(deltaX) * xFactor);
        deltaY = (int) Math.round((double) Math.abs(deltaY) * yFactor);

        if (preDeltaX < 0) {
            deltaX = -deltaX;
        }
        if (preDeltaY < 0) {
            deltaY = -deltaY;
        }
        game.mouseMove((int) deltaX,(int) deltaY);
    }

}
