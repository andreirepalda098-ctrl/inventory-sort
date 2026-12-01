package com.example.invsort;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Sorts by merging stacks, then selection-sorting with normal click packets (server-safe). */
public final class InventorySorter {
    private InventorySorter() {}

    public static boolean hasSortableContainer(AbstractContainerMenu menu) {
        return menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu;
    }

    public static void sortPlayerInventory(AbstractContainerMenu menu) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        List<Slot> slots = new ArrayList<>();
        for (Slot s : menu.slots) {
            if (s.container == player.getInventory()
                    && s.getContainerSlot() >= 9 && s.getContainerSlot() <= 35) {
                slots.add(s);
            }
        }
        sort(menu, slots);
    }

    public static void sortContainer(AbstractContainerMenu menu) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !hasSortableContainer(menu)) return;
        List<Slot> slots = new ArrayList<>();
        for (Slot s : menu.slots) {
            if (s.container != player.getInventory()) slots.add(s);
        }
        sort(menu, slots);
    }

    private static void sort(AbstractContainerMenu menu, List<Slot> slots) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null) return;
        if (menu != mc.player.containerMenu) return;
        if (!menu.getCarried().isEmpty()) return; // don't sort while holding an item

        // Left-clicking with or onto a bundle moves items into it, so leave bundles where they are.
        slots.removeIf(s -> s.getItem().has(DataComponents.BUNDLE_CONTENTS));

        // Phase 1: merge partial stacks toward the front.
        for (int i = 0; i < slots.size(); i++) {
            Slot a = slots.get(i);
            for (int j = i + 1; j < slots.size(); j++) {
                ItemStack sa = a.getItem();
                if (sa.isEmpty() || sa.getCount() >= sa.getMaxStackSize()) break;
                Slot b = slots.get(j);
                ItemStack sb = b.getItem();
                if (sb.isEmpty() || !ItemStack.isSameItemSameComponents(sa, sb)) continue;
                click(menu, b);                              // pick up
                click(menu, a);                              // merge
                if (!menu.getCarried().isEmpty()) click(menu, b); // return leftover
            }
        }

        // Phase 2: selection sort by item id; empty slots go last.
        for (int t = 0; t < slots.size(); t++) {
            int best = t;
            for (int k = t + 1; k < slots.size(); k++) {
                if (compare(slots.get(k).getItem(), slots.get(best).getItem()) < 0) best = k;
            }
            if (best == t) continue;
            Slot target = slots.get(t);
            Slot source = slots.get(best);
            boolean targetHadItem = target.hasItem();
            click(menu, source);
            click(menu, target);
            if (targetHadItem) click(menu, source);
        }
    }

    private static int compare(ItemStack a, ItemStack b) {
        if (a.isEmpty() && b.isEmpty()) return 0;
        if (a.isEmpty()) return 1;
        if (b.isEmpty()) return -1;
        return BuiltInRegistries.ITEM.getKey(a.getItem())
                .compareTo(BuiltInRegistries.ITEM.getKey(b.getItem()));
    }

    /** Single place to fix if Mojang renames the click API. */
    private static void click(AbstractContainerMenu menu, Slot slot) {
        Minecraft mc = Minecraft.getInstance();
        mc.gameMode.handleContainerInput(menu.containerId, slot.index, 0, ContainerInput.PICKUP, mc.player);
    }
}
