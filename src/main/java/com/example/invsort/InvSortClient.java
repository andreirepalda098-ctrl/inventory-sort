package com.example.invsort;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;

public class InvSortClient implements ClientModInitializer {
    private static final int BTN_W = 66, BTN_H = 16, BTN_STEP = 18;

    // GLFW modifier bits (same values as GLFW_MOD_SHIFT / GLFW_MOD_CONTROL); avoids a compile-time LWJGL dependency.
    private static final int MOD_SHIFT = 0x0001, MOD_CONTROL = 0x0002;

    static KeyMapping sortKey, moveKey, dropKey, hubKey;

    @Override
    public void onInitializeClient() {
        Config.load();

        sortKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.invsort.sort", InputConstants.KEY_R, KeyMapping.Category.INVENTORY));
        // Same id as before, so an existing bind for it is kept.
        moveKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.invsort.move_matching", InputConstants.KEY_M, KeyMapping.Category.INVENTORY));
        dropKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.invsort.drop", InputConstants.KEY_X, KeyMapping.Category.INVENTORY));
        hubKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.invsort.hub", InputConstants.KEY_K, KeyMapping.Category.INVENTORY));

        ClientTickEvents.END_CLIENT_TICK.register(AutoRefill::tick);
        // In game (no screen open) the hub key opens the hub. Inside inventories it is handled below.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (hubKey.consumeClick()) mc.setScreenAndShow(new InvSortHub(null));
        });

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
            // The creative screen uses its own menu, so sorting cannot work there.
            if (screen instanceof CreativeModeInventoryScreen) return;
            AbstractContainerMenu menu = cs.getMenu();
            boolean chest = InventorySorter.hasSortableContainer(menu);

            List<Button> buttons = new ArrayList<>();
            if (Config.showButtons) {
                if (chest) buttons.add(button("Sort Chest", () -> InventorySorter.sortContainer(menu)));
                buttons.add(button("Sort Inv", () -> InventorySorter.sortPlayerInventory(menu)));
                buttons.add(toggle(InvSortClient::modeText, Config::cycleSortMode));
                if (chest) {
                    buttons.add(button("Move Match", () -> InventorySorter.moveMatching(menu)));
                    buttons.add(button("Put All", () -> InventorySorter.putAll(menu)));
                    buttons.add(button("Take All", () -> InventorySorter.takeAll(menu)));
                }
            }
            buttons.add(button("Hub", () -> openHub(screen)));

            MouseTweaks.reset();

            // R sorts. Move key (M) and drop key (X) act on whichever side the mouse is over:
            // plain = all except hotbar, Shift = hotbar too, Ctrl = only the item under the mouse.
            ScreenKeyboardEvents.afterKeyPress(screen).register((s, event) -> {
                trackShift(event, true);
                if (s.getFocused() instanceof EditBox) return;
                if (sortKey.matches(event)) {
                    if (chest) InventorySorter.sortContainer(menu);
                    else InventorySorter.sortPlayerInventory(menu);
                } else if (moveKey.matches(event)) {
                    SmartMove.run(menu, cs.hoveredSlot, shift(event), ctrl(event), false);
                } else if (dropKey.matches(event)) {
                    SmartMove.run(menu, cs.hoveredSlot, shift(event), ctrl(event), true);
                } else if (hubKey.matches(event)) {
                    openHub(screen);
                }
            });
            ScreenKeyboardEvents.afterKeyRelease(screen).register((s, event) -> trackShift(event, false));

            // Mouse wheel over a slot moves one item (chest or shulker only).
            ScreenMouseEvents.allowMouseScroll(screen).register((s, mouseX, mouseY, horizontal, vertical) ->
                    !MouseTweaks.onScroll(client, cs, vertical));

            int[] last = {place(cs, buttons)};
            Screens.getWidgets(screen).addAll(buttons);
            // The panel moves when the recipe book is toggled, so follow it. One int compare per tick.
            ScreenEvents.afterTick(screen).register(s -> {
                int pos = cs.leftPos * 4096 + cs.topPos;
                if (pos != last[0]) last[0] = place(cs, buttons);
                MouseTweaks.tick(client, cs);
            });
        });
    }

    private static boolean shift(KeyEvent e) { return (e.modifiers() & MOD_SHIFT) != 0; }

    private static boolean ctrl(KeyEvent e) { return (e.modifiers() & MOD_CONTROL) != 0; }

    private static void trackShift(KeyEvent e, boolean down) {
        if (e.key() == InputConstants.KEY_LSHIFT || e.key() == InputConstants.KEY_RSHIFT) MouseTweaks.setShift(down);
    }

    private static void openHub(Screen back) {
        Minecraft.getInstance().setScreenAndShow(new InvSortHub(back));
    }

    private static String modeText() { return "Sort: " + Config.MODES[Config.sortMode]; }

    private static Button button(String label, Runnable action) {
        return Button.builder(Component.literal(label), b -> action.run())
                .bounds(0, 0, BTN_W, BTN_H).build();
    }

    /** A button whose label changes when clicked. */
    private static Button toggle(Supplier<String> label, Runnable action) {
        return Button.builder(Component.literal(label.get()), b -> {
            action.run();
            b.setMessage(Component.literal(label.get()));
        }).bounds(0, 0, BTN_W, BTN_H).build();
    }

    /** Stacks the buttons just right of the panel, whatever its size. Returns the position it used. */
    private static int place(AbstractContainerScreen<?> screen, List<Button> buttons) {
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).setPosition(screen.leftPos + screen.imageWidth + 4, screen.topPos + i * BTN_STEP);
        }
        return screen.leftPos * 4096 + screen.topPos;
    }
}
