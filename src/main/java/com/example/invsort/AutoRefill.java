package com.example.invsort;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * When the stack in your selected hotbar slot runs out (last block placed, last food eaten, tool broken),
 * pulls the same item from your main inventory into that slot. One cheap check per tick, no allocation.
 */
final class AutoRefill {
    private AutoRefill() {}

    private static Item prevItem;
    private static int prevSlot = -1;

    static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (!Config.autoRefill || p == null || mc.gameMode == null || !mc.mouseHandler.isMouseGrabbed()) {
            prevItem = null;
            return;
        }
        Inventory inv = p.getInventory();
        int sel = inv.getSelectedSlot();
        ItemStack cur = inv.getItem(sel);
        if (!cur.isEmpty()) {
            prevItem = cur.getItem();
            prevSlot = sel;
            return;
        }
        if (prevItem == null || prevSlot != sel) {
            prevItem = null;
            return;
        }
        Item want = prevItem;
        prevItem = null;
        for (int i = 9; i < 36; i++) { // main inventory
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.getItem() == want) {
                // swap that slot with the hotbar slot (button = hotbar index)
                mc.gameMode.handleContainerInput(p.inventoryMenu.containerId, i, sel, ContainerInput.SWAP, p);
                return;
            }
        }
    }
}
