package com.limelight;

import android.os.Bundle;

public class ShortcutEditActivity extends Game {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        getIntent().putExtra(EXTRA_EDIT_SHORTCUTS, true);
        super.onCreate(savedInstanceState);
    }
}
