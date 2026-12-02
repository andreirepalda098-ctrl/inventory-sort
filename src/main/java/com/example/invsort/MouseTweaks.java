package com.example.invsort;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;

/**
 * Shift + hold left mouse and drag over slots: each slot you touch is shift-clicked.
 * Runs once per tick and does nothing unless Shift and the left button are both held.
 */
final class MouseTweaks {
    private MouseTweaks() {}

    private static boolean shiftHeld; // from key events, in case polling is unavailable
    private static boolean dragging;
    private static Slot lastSlot;

    static void reset() {
        shiftHeld = false;
        dragging = false;
        lastSlot = null;
    }

    static void setShift(boolean down) {
        shiftHeld = down;
    }

    static void tick(Minecraft mc, AbstractContainerScreen<?> cs) {
        if (!Config.mouseTweaks || !(shiftHeld || Keys.shift()) || !mc.mouseHandler.isLeftPressed()) {
            dragging = false;
            lastSlot = null;
            return;
        }
        Slot s = cs.hoveredSlot;
        if (!dragging) { // the slot you pressed on was already shift-clicked by the normal click
            dragging = true;
            lastSlot = s;
            return;
        }
        if (s == null || s == lastSlot) return;
        lastSlot = s;
        Player p = mc.player;
        AbstractContainerMenu menu = cs.getMenu();
        if (p == null || mc.gameMode == null || menu != p.containerMenu) return;
        if (s instanceof ResultSlot || !s.hasItem() || !menu.getCarried().isEmpty()) return;
        SmartMove.click(menu, s, 0, ContainerInput.QUICK_MOVE);
    }
}
