package com.example.invsort;

import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;

/** Reads whether Shift or Ctrl is held right now. Uses reflection because the key-state call changed shape between versions. */
final class Keys {
    private Keys() {}

    private static Method isKeyDown;
    private static boolean searched;

    private static boolean down(int a, int b) {
        try {
            if (!searched) {
                searched = true;
                for (Method m : InputConstants.class.getMethods()) {
                    if (m.getName().equals("isKeyDown") && m.getParameterCount() == 2) { isKeyDown = m; break; }
                }
            }
            if (isKeyDown == null) return false;
            Object win = Minecraft.getInstance().getWindow();
            Object arg = win;
            if (isKeyDown.getParameterTypes()[0] == long.class) {
                try { arg = win.getClass().getMethod("handle").invoke(win); }
                catch (NoSuchMethodException e) { arg = win.getClass().getMethod("getWindow").invoke(win); }
            }
            return (Boolean) isKeyDown.invoke(null, arg, a) || (Boolean) isKeyDown.invoke(null, arg, b);
        } catch (Throwable t) {
            isKeyDown = null;
            return false; // fall back to the key events the screen receives
        }
    }

    static boolean shift() { return down(InputConstants.KEY_LSHIFT, InputConstants.KEY_RSHIFT); }

    static boolean ctrl() { return down(InputConstants.KEY_LCONTROL, InputConstants.KEY_RCONTROL); }
}
