package com.limelight.binding.input;

import android.view.View;
import android.view.inputmethod.BaseInputConnection;

import com.limelight.nvstream.NvConnection;
import com.limelight.nvstream.input.KeyboardPacket;

public class StreamInputConnection extends BaseInputConnection {
    private final NvConnection conn;

        private static final short VK_BACKSPACE = (short) ((0x80 << 8) | 0x08);
    private static final short VK_DELETE = (short) ((0x80 << 8) | 0x2E);

    public StreamInputConnection(View targetView, boolean fullEditor, NvConnection conn) {
        super(targetView, fullEditor);
        this.conn = conn;
    }

    @Override
    public boolean commitText(CharSequence text, int newCursorPosition) {
        if (text != null && text.length() > 0 && conn != null) {
            conn.sendUtf8Text(text.toString());
        }
        return true;
    }

    @Override
    public boolean setComposingText(CharSequence text, int newCursorPosition) {
        return true;
    }

    @Override
    public boolean finishComposingText() {
        return true;
    }

    @Override
    public boolean deleteSurroundingText(int beforeLength, int afterLength) {
        if (conn != null) {
            for (int i = 0; i < beforeLength; i++) {
                conn.sendKeyboardInput(VK_BACKSPACE, KeyboardPacket.KEY_DOWN, (byte) 0, (byte) 0);
                conn.sendKeyboardInput(VK_BACKSPACE, KeyboardPacket.KEY_UP, (byte) 0, (byte) 0);
            }
            for (int i = 0; i < afterLength; i++) {
                conn.sendKeyboardInput(VK_DELETE, KeyboardPacket.KEY_DOWN, (byte) 0, (byte) 0);
                conn.sendKeyboardInput(VK_DELETE, KeyboardPacket.KEY_UP, (byte) 0, (byte) 0);
            }
        }
        return true;
    }
}
