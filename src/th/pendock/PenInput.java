package th.pendock;

import android.content.Context;
import android.view.InputDevice;
import android.view.MotionEvent;
import java.util.Locale;

final class PenInput {
    private static final String PEN_ONLY_MENU = "pen_only_menu";
    private static final String REQUIRE_NEAR_SCREEN = "require_near_screen";
    private static final String HMOS_SPACE_RING = "hmos_space_ring";
    private static final String TOP_RIGHT_STYLUS_RING = "top_right_stylus_ring";

    static boolean isTopRightStylusRingEnabled(Context context) {
        return context.getSharedPreferences("tools", Context.MODE_PRIVATE)
                .getBoolean(TOP_RIGHT_STYLUS_RING, true);
    }

    static void setTopRightStylusRingEnabled(Context context, boolean enabled) {
        context.getSharedPreferences("tools", Context.MODE_PRIVATE).edit()
                .putBoolean(TOP_RIGHT_STYLUS_RING, enabled).apply();
    }

    static boolean isHmosSpaceRingEnabled(Context context) {
        return context.getSharedPreferences("tools", Context.MODE_PRIVATE)
                .getBoolean(HMOS_SPACE_RING, false);
    }

    static void setHmosSpaceRingEnabled(Context context, boolean enabled) {
        context.getSharedPreferences("tools", Context.MODE_PRIVATE).edit()
                .putBoolean(HMOS_SPACE_RING, enabled).apply();
    }

    static boolean isPenOnlyMenu(Context context) {
        return context.getSharedPreferences("tools", Context.MODE_PRIVATE)
                .getBoolean(PEN_ONLY_MENU, false);
    }

    static void setPenOnlyMenu(Context context, boolean enabled) {
        context.getSharedPreferences("tools", Context.MODE_PRIVATE).edit()
                .putBoolean(PEN_ONLY_MENU, enabled).apply();
    }

    static boolean requiresNearScreen(Context context) {
        return context.getSharedPreferences("tools", Context.MODE_PRIVATE)
                .getBoolean(REQUIRE_NEAR_SCREEN, false);
    }

    static void setRequiresNearScreen(Context context, boolean enabled) {
        context.getSharedPreferences("tools", Context.MODE_PRIVATE).edit()
                .putBoolean(REQUIRE_NEAR_SCREEN, enabled).apply();
    }

    static boolean isButtonPress(MotionEvent event) {
        return event.getActionMasked() == MotionEvent.ACTION_BUTTON_PRESS
                && (event.getActionButton() & (MotionEvent.BUTTON_STYLUS_PRIMARY
                        | MotionEvent.BUTTON_STYLUS_SECONDARY)) != 0;
    }

    static boolean isPen(MotionEvent event, int index) {
        if (event == null || index < 0 || index >= event.getPointerCount()) return false;
        int tool = event.getToolType(index);
        if (tool == MotionEvent.TOOL_TYPE_STYLUS || tool == MotionEvent.TOOL_TYPE_ERASER) return true;
        if (tool == MotionEvent.TOOL_TYPE_UNKNOWN) {
            return event.isFromSource(InputDevice.SOURCE_STYLUS)
                    || event.isFromSource(InputDevice.SOURCE_BLUETOOTH_STYLUS);
        }
        return false;
    }

    static boolean isTouchpad(MotionEvent event) {
        if (event.isFromSource(InputDevice.SOURCE_TOUCHPAD)) return true;
        InputDevice device = event.getDevice();
        if (device == null) return false;
        // Huawei combines the Glide Keyboard and its touchpad into one Android input device.
        String name = device.getName().toLowerCase(Locale.ROOT);
        return name.contains("touchpad") || name.contains("trackpad")
                || name.startsWith("huawei glide keyboard");
    }
}
