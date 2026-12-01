package com.example.invsort;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;

public class InvSortClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
            // The creative screen uses its own menu, so sorting cannot work there.
            if (screen instanceof CreativeModeInventoryScreen) return;
            AbstractContainerMenu menu = cs.getMenu();

            List<Button> buttons = new ArrayList<>();
            if (InventorySorter.hasSortableContainer(menu)) {
                buttons.add(Button.builder(
                        Component.literal("Sort Chest"),
                        b -> InventorySorter.sortContainer(menu))
                        .bounds(0, 0, 60, 20).build());
            }
            buttons.add(Button.builder(
                    Component.literal("Sort Inv"),
                    b -> InventorySorter.sortPlayerInventory(menu))
                    .bounds(0, 0, 60, 20).build());

            place(cs, buttons);
            Screens.getWidgets(screen).addAll(buttons);
            // The panel moves when the recipe book is toggled, so follow it.
            ScreenEvents.afterTick(screen).register(s -> place(cs, buttons));
        });
    }

    /** Stacks the buttons just right of the panel, whatever its size. */
    private static void place(AbstractContainerScreen<?> screen, List<Button> buttons) {
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).setPosition(screen.leftPos + screen.imageWidth + 4, screen.topPos + i * 24);
        }
    }
}
