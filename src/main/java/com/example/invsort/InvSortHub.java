package com.example.invsort;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** The Inventory Sort hub: sort order, auto-refill, buttons, mouse tweaks and all four binds in one place. */
public class InvSortHub extends Screen {
    private final Screen parent; // the screen to go back to, or null when opened in game
    private KeyMapping capturing;
    private Button orderBtn, refillBtn, buttonsBtn, mouseBtn, sortKeyBtn, moveKeyBtn, dropKeyBtn, hubKeyBtn;

    public InvSortHub(Screen parent) {
        super(Component.literal("Inventory Sort"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = Math.max(4, (this.height - 220) / 2);

        Button title = Button.builder(Component.literal("Inventory Sort"), b -> {})
                .bounds(cx - 120, y, 240, 20).build();
        title.active = false;
        addRenderableWidget(title);

        orderBtn = addRenderableWidget(Button.builder(Component.empty(), b -> {
            Config.cycleSortMode(); refresh();
        }).bounds(cx - 120, y + 26, 118, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Sort inventory now"), b -> {
            if (this.minecraft.player != null)
                InventorySorter.sortPlayerInventory(this.minecraft.player.containerMenu);
        }).bounds(cx + 2, y + 26, 118, 20).build());

        refillBtn = addRenderableWidget(Button.builder(Component.empty(), b -> {
            Config.autoRefill = !Config.autoRefill; Config.save(); refresh();
        }).bounds(cx - 120, y + 50, 118, 20).build());
        buttonsBtn = addRenderableWidget(Button.builder(Component.empty(), b -> {
            Config.showButtons = !Config.showButtons; Config.save(); refresh();
        }).bounds(cx + 2, y + 50, 118, 20).build());

        mouseBtn = addRenderableWidget(Button.builder(Component.empty(), b -> {
            Config.mouseTweaks = !Config.mouseTweaks; Config.save(); refresh();
        }).bounds(cx - 120, y + 74, 240, 20).build());

        sortKeyBtn = addRenderableWidget(Button.builder(Component.empty(), b -> startCapture(InvSortClient.sortKey))
                .bounds(cx - 120, y + 98, 240, 20).build());
        moveKeyBtn = addRenderableWidget(Button.builder(Component.empty(), b -> startCapture(InvSortClient.moveKey))
                .bounds(cx - 120, y + 122, 240, 20).build());
        dropKeyBtn = addRenderableWidget(Button.builder(Component.empty(), b -> startCapture(InvSortClient.dropKey))
                .bounds(cx - 120, y + 146, 240, 20).build());
        hubKeyBtn = addRenderableWidget(Button.builder(Component.empty(), b -> startCapture(InvSortClient.hubKey))
                .bounds(cx - 120, y + 170, 240, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(cx - 120, y + 198, 240, 20).build());
        refresh();
    }

    private void startCapture(KeyMapping key) {
        capturing = key;
        refresh();
    }

    private void refresh() {
        orderBtn.setMessage(Component.literal("Sort order: " + Config.MODES[Config.sortMode]));
        refillBtn.setMessage(Component.literal("Auto-refill: " + (Config.autoRefill ? "ON" : "OFF")));
        buttonsBtn.setMessage(Component.literal("Buttons: " + (Config.showButtons ? "ON" : "OFF")));
        mouseBtn.setMessage(Component.literal("Mouse tweaks (shift-drag, scroll): " + (Config.mouseTweaks ? "ON" : "OFF")));
        sortKeyBtn.setMessage(Component.literal(keyLabel("Sort key", InvSortClient.sortKey)));
        moveKeyBtn.setMessage(Component.literal(keyLabel("Move key", InvSortClient.moveKey)));
        dropKeyBtn.setMessage(Component.literal(keyLabel("Drop key", InvSortClient.dropKey)));
        hubKeyBtn.setMessage(Component.literal(keyLabel("Hub key", InvSortClient.hubKey)));
    }

    private String keyLabel(String name, KeyMapping key) {
        if (capturing == key) return name + ": > press a key <  (Esc = cancel)";
        return name + ": " + key.getTranslatedKeyMessage().getString() + "  (click to change)";
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (capturing != null) {
            if (event.key() != InputConstants.KEY_ESCAPE) {
                try {
                    capturing.setKey(keyFor(event.key()));
                    KeyMapping.resetMapping();
                    this.minecraft.options.save();
                } catch (Throwable t) {
                    System.err.println("[invsort] could not rebind: " + t);
                }
            }
            capturing = null;
            refresh();
            return true;
        }
        if (InvSortClient.hubKey.matches(event)) { onClose(); return true; } // same key closes it
        return super.keyPressed(event);
    }

    /** The keyboard key type is named KEYSYM or KEYBOARD depending on the version, so look it up by name. */
    private static InputConstants.Key keyFor(int code) throws Exception {
        Class<?> type = InputConstants.Type.class;
        Object keyboard;
        try { keyboard = type.getField("KEYSYM").get(null); }
        catch (NoSuchFieldException e) { keyboard = type.getField("KEYBOARD").get(null); }
        return (InputConstants.Key) type.getMethod("getOrCreate", int.class).invoke(keyboard, code);
    }

    @Override
    public void onClose() {
        Config.save();
        if (parent != null) this.minecraft.setScreenAndShow(parent);
        else super.onClose();
    }
}
