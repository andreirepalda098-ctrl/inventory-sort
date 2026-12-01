package com.example.invsort;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Two small mouse helpers, both off with one setting:
 *  - Shift + hold left mouse and drag over slots: each slot you touch is shift-clicked.
 *  - Scroll wheel over a slot (chest or shulker open): up sends one item to the other side,
 *    down pulls one matching item from the other side.
 * Nothing runs unless the mouse button is held or the wheel is turned.
 */
final class MouseTweaks {
    private MouseTweaks() {}

    private static boolean shiftHeld;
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

    /** Called once per tick while a container screen is open. */
    static void tick(Minecraft mc, AbstractContainerScreen<?> cs) {
        if (!Config.mouseTweaks || !shiftHeld || !mc.mouseHandler.isLeftPressed()) {
            dragging = false;
            lastSlot = null;
            return;
        }
        Slot s = cs.hoveredSlot;
        if (!dragging) { // the first slot was already shift-clicked by the normal click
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

    /** Returns true when the scroll was used, so the screen should not also handle it. */
    static boolean onScroll(Minecraft mc, AbstractContainerScreen<?> cs, double amount) {
        if (!Config.mouseTweaks || amount == 0) return false;
        Player p = mc.player;
        AbstractContainerMenu menu = cs.getMenu();
        Slot hovered = cs.hoveredSlot;
        if (p == null || mc.gameMode == null || hovered == null || !hovered.hasItem()) return false;
        if (!InventorySorter.hasSortableContainer(menu) || menu != p.containerMenu) return false;
        if (!menu.getCarried().isEmpty()) return false;
        boolean mine = SmartMove.isMine(hovered, p);
        if (mine && hovered.getContainerSlot() > 35) return false;

        if (amount > 0) {
            moveOne(menu, p, hovered, !mine);          // send one to the other side
        } else {
            Slot src = findSame(menu, p, hovered.getItem(), !mine);
            if (src != null) moveOne(menu, p, src, mine); // pull one to this side
        }
        return true;
    }

    private static Slot findSame(AbstractContainerMenu menu, Player p, ItemStack like, boolean mine) {
        for (Slot s : menu.slots) {
            if (SmartMove.isMine(s, p) != mine) continue;
            if (mine && s.getContainerSlot() > 35) continue;
            if (s.hasItem() && ItemStack.isSameItemSameComponents(like, s.getItem())) return s;
        }
        return null;
    }

    /** Moves exactly one item from src to the player side or the chest side. */
    private static void moveOne(AbstractContainerMenu menu, Player p, Slot src, boolean toPlayer) {
        ItemStack st = src.getItem();
        Slot dest = null;
        for (Slot s : menu.slots) {
            if (SmartMove.isMine(s, p) != toPlayer) continue;
            if (toPlayer && s.getContainerSlot() > 35) continue;
            ItemStack d = s.getItem();
            if (d.isEmpty()) {
                if (dest == null && s.mayPlace(st)) dest = s; // remember, but keep looking for a stack to top up
            } else if (d.getCount() < s.getMaxStackSize(d) && ItemStack.isSameItemSameComponents(st, d)) {
                dest = s;
                break;
            }
        }
        if (dest == null) return;
        SmartMove.click(menu, src, 0, ContainerInput.PICKUP);  // pick the stack up
        SmartMove.click(menu, dest, 1, ContainerInput.PICKUP); // right-click places one
        SmartMove.click(menu, src, 0, ContainerInput.PICKUP);  // put the rest back
    }
}
