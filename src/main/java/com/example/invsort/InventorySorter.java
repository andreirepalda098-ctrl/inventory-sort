package com.example.invsort;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Sorts and moves items with normal click packets (server-safe). Only runs when you press a button or key. */
public final class InventorySorter {
    private InventorySorter() {}

    /** Total count per item in the panel being sorted. Only used by the Count mode, only during a sort. */
    private static Map<Item, Integer> totals = new HashMap<>();

    public static boolean hasSortableContainer(AbstractContainerMenu menu) {
        return menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu;
    }

    // ---------------------------------------------------------------- slot lists

    /** Main inventory only (not the hotbar). */
    private static List<Slot> playerSlots(AbstractContainerMenu menu, Player player) {
        List<Slot> slots = new ArrayList<>(27);
        for (Slot s : menu.slots) {
            if (s.container == player.getInventory()
                    && s.getContainerSlot() >= 9 && s.getContainerSlot() <= 35) {
                slots.add(s);
            }
        }
        return slots;
    }

    private static List<Slot> containerSlots(AbstractContainerMenu menu, Player player) {
        List<Slot> slots = new ArrayList<>(54);
        for (Slot s : menu.slots) {
            if (s.container != player.getInventory()) slots.add(s);
        }
        return slots;
    }

    private static boolean ready(AbstractContainerMenu menu) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null) return false;
        if (menu != mc.player.containerMenu) return false;
        return menu.getCarried().isEmpty(); // never act while holding an item
    }

    // ---------------------------------------------------------------- sorting

    public static void sortPlayerInventory(AbstractContainerMenu menu) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        sort(menu, playerSlots(menu, player));
    }

    public static void sortContainer(AbstractContainerMenu menu) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !hasSortableContainer(menu)) return;
        sort(menu, containerSlots(menu, player));
    }

    private static void sort(AbstractContainerMenu menu, List<Slot> slots) {
        if (!ready(menu)) return;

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
                click(menu, b);                                   // pick up
                click(menu, a);                                   // merge
                if (!menu.getCarried().isEmpty()) click(menu, b); // return leftover
            }
        }

        if (Config.sortMode == 2) {
            totals = new HashMap<>();
            for (Slot s : slots) {
                ItemStack st = s.getItem();
                if (!st.isEmpty()) totals.merge(st.getItem(), st.getCount(), Integer::sum);
            }
        }

        // Phase 2: selection sort; empty slots go last. Items that compare equal are never swapped,
        // so two stacks of the same item can never merge by accident.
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
        totals = new HashMap<>(); // do not keep references to items between sorts
    }

    private static int compare(ItemStack a, ItemStack b) {
        if (a.isEmpty() && b.isEmpty()) return 0;
        if (a.isEmpty()) return 1;
        if (b.isEmpty()) return -1;
        int c = 0;
        if (Config.sortMode == 1) {
            c = Integer.compare(category(a), category(b));
        } else if (Config.sortMode == 2) {
            c = Integer.compare(totals.getOrDefault(b.getItem(), 0), totals.getOrDefault(a.getItem(), 0));
        }
        if (c != 0) return c;
        return BuiltInRegistries.ITEM.getKey(a.getItem())
                .compareTo(BuiltInRegistries.ITEM.getKey(b.getItem()));
    }

    /** Tools, weapons and armor first, then food, then blocks, then everything else. */
    private static int category(ItemStack s) {
        if (s.isDamageableItem()) return 0;
        if (s.has(DataComponents.FOOD)) return 1;
        if (s.getItem() instanceof BlockItem) return 2;
        return 3;
    }

    // ---------------------------------------------------------------- moving

    /** Shift-clicks every main-inventory stack whose item is already in the container. */
    public static void moveMatching(AbstractContainerMenu menu) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !hasSortableContainer(menu) || !ready(menu)) return;
        Set<Item> inside = new HashSet<>();
        for (Slot s : containerSlots(menu, player)) {
            if (s.hasItem()) inside.add(s.getItem().getItem());
        }
        if (inside.isEmpty()) return;
        for (Slot s : playerSlots(menu, player)) {
            if (s.hasItem() && inside.contains(s.getItem().getItem())) quickMove(menu, s);
        }
    }

    /** Shift-clicks the whole main inventory into the container. */
    public static void putAll(AbstractContainerMenu menu) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !hasSortableContainer(menu) || !ready(menu)) return;
        for (Slot s : playerSlots(menu, player)) {
            if (s.hasItem()) quickMove(menu, s);
        }
    }

    /** Shift-clicks everything in the container into your inventory. */
    public static void takeAll(AbstractContainerMenu menu) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !hasSortableContainer(menu) || !ready(menu)) return;
        for (Slot s : containerSlots(menu, player)) {
            if (s.hasItem()) quickMove(menu, s);
        }
    }

    // ---------------------------------------------------------------- clicks

    /** Single place to fix if Mojang renames the click API. */
    private static void click(AbstractContainerMenu menu, Slot slot) {
        Minecraft mc = Minecraft.getInstance();
        mc.gameMode.handleContainerInput(menu.containerId, slot.index, 0, ContainerInput.PICKUP, mc.player);
    }

    private static void quickMove(AbstractContainerMenu menu, Slot slot) {
        Minecraft mc = Minecraft.getInstance();
        mc.gameMode.handleContainerInput(menu.containerId, slot.index, 0, ContainerInput.QUICK_MOVE, mc.player);
    }
}
