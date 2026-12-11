package com.limelight.binding.input;

import com.limelight.GameMenu;

import java.util.List;

public interface GameInputDevice {

    List<GameMenu.MenuOption> getGameMenuOptions();
}
