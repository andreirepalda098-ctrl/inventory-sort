package com.example.invsort;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;

/**
 * One key moves or drops items. What it does depends only on where the mouse is:
 *   mouse over your inventory -> your inventory is the source (put into the chest / drop)
 *   mouse over the chest      -> the chest is the source (take into your inventory / drop)
 * Modifiers:
 *   none  = every stack, hotbar left alone
 *   Shift = every stack, hotbar included
 *   Ctrl  = only the item type under the mouse (add Shift to include the hotbar)
 * Runs only when you press the key, so it costs nothing while idle.
 */
final class SmartMove {
    private SmartMove() {}

    static void run(AbstractContainerMenu menu, Slot hovered, boolean shift, boolean ctrl, boolean drop) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.gameMode == null || hovered == null) return;
        if (menu != player.containerMenu || !menu.getCarried().isEmpty()) return; // never act while holding an item

        boolean chest = InventorySorter.hasSortableContainer(menu);
        if (!drop && !chest) return; // moving needs a chest or shulker to move to

        boolean mine = isMine(hovered, player);
        if (mine && hovered.getContainerSlot() > 35) return; // armor and offhand slots
        if (!mine && !chest) return;                         // crafting grid and the like

        Item only = null;
        if (ctrl) {
            if (!hovered.hasItem()) return;
            only = hovered.getItem().getItem();
        }

        // Collect first, then act, so the slot list never changes under us.
        List<Slot> slots = new ArrayList<>(54);
        for (Slot s : menu.slots) {
            if (isMine(s, player) != mine || !s.hasItem()) continue;
            if (mine) {
                int i = s.getContainerSlot();
                if (i > 35 || (i < 9 && !shift)) continue; // 0-8 hotbar, 9-35 main inventory
            }
            if (only != null && s.getItem().getItem() != only) continue;
            slots.add(s);
        }
        for (Slot s : slots) {
            if (drop) click(menu, s, 1, ContainerInput.THROW); // button 1 = the whole stack
            else click(menu, s, 0, ContainerInput.QUICK_MOVE);
        }
    }

    static boolean isMine(Slot s, Player p) {
        return s.container == p.getInventory();
    }

    /** Single place to fix if Mojang renames the click API. */
    static void click(AbstractContainerMenu menu, Slot slot, int button, ContainerInput type) {
        Minecraft mc = Minecraft.getInstance();
        mc.gameMode.handleContainerInput(menu.containerId, slot.index, button, type, mc.player);
    }
}
