package com.example.invsort;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;

public class InvSortClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
            AbstractContainerMenu menu = cs.getMenu();

            int rows = menu instanceof ChestMenu chest ? chest.getRowCount() : 0;
            int imageHeight = rows > 0 ? 114 + rows * 18 : 166;
            int x = width / 2 + 88 + 4;           // just right of the 176px-wide panel
            int y = (height - imageHeight) / 2;

            if (InventorySorter.hasSortableContainer(menu)) {
                Screens.getButtons(screen).add(Button.builder(
                        Component.literal("Sort Chest"),
                        b -> InventorySorter.sortContainer(menu))
                        .bounds(x, y, 60, 20).build());
                y += 24;
            }
            Screens.getButtons(screen).add(Button.builder(
                    Component.literal("Sort Inv"),
                    b -> InventorySorter.sortPlayerInventory(menu))
                    .bounds(x, y, 60, 20).build());
        });
    }
}
