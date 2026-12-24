package th.pendock;

import android.content.Context;
import android.content.SharedPreferences;

final class RingConfig {
    static final int MIN_RING_SIZE_PERCENT = 70;
    static final int MAX_RING_SIZE_PERCENT = 135;

    static final String MENU_RING = "ring";
    static final String MENU_PANEL = "panel";
    static final String MENU_LIST = "list";
    static final String MENU_SIDECAR = "sidecar";
    static final String MENU_BAR = "bar";

    static final String STYLE_PETALS = "petals";
    static final String STYLE_ORBIT = "orbit";
    static final String STYLE_HALO = "halo";
    static final String STYLE_HEXA = "hexa";
    static final String STYLE_DIAL = "dial";
    static final String STYLE_PRISM = "prism";
    static final String STYLE_MINIMAL = "minimal";

    static final String THEME_APP = "app";
    static final String THEME_LIGHT = "light";
    static final String THEME_DARK = "dark";

    static final int HUE_DEFAULT = -1;

    static final String LAUNCH_FLOATING = "floating";
    static final String LAUNCH_SPLIT = "split";
    static final String LAUNCH_FULLSCREEN = "fullscreen";

    static final String WINDOW_COMPACT = "compact";
    static final String WINDOW_NORMAL = "normal";
    static final String WINDOW_LARGE = "large";

    private static final String LEGACY_RING_SIZE = "ring_size";
    private static final String RING_SIZE_PERCENT = "ring_size_percent";
    private static final String MENU_STYLE = "menu_style";
    private static final String LAST_PANEL_STYLE = "last_panel_style";
    private static final String MENU_SECTIONS = "menu_sections";
    private static final String RING_STYLE = "ring_style";
    private static final String RING_THEME = "ring_theme";
    private static final String RING_HUE = "ring_color_hue";
    private static final String RING_DIM = "ring_dim_percent";
    private static final String RING_BLUR = "ring_blur_dp";
    private static final String LAUNCH_MODE = "launch_mode";
    private static final String WINDOW_SIZE = "floating_window_size";
    private static final String AUTO_START = "auto_start_boot";
    private static final String CIRCLE_BAIDU = "circle_use_baidu";
    private static final String CIRCLE_SHARE = "circle_show_share";
    private static final String CIRCLE_COPY = "circle_show_copy";
    private static final String CIRCLE_SAVE = "circle_show_save";
    static final int MAX_DIM_PERCENT = 70;
    static final int MAX_BLUR_DP = 40;

    private RingConfig() { }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("tools", Context.MODE_PRIVATE);
    }

    static String menuStyle(Context context) {
        return validMenuStyle(prefs(context).getString(MENU_STYLE, MENU_RING));
    }

    static void setMenuStyle(Context context, String style) {
        String next = validMenuStyle(style);
        SharedPreferences.Editor edit = prefs(context).edit().putString(MENU_STYLE, next);
        // Remember the old flat layout on the first switch to Ring after upgrading.
        String panel = MENU_RING.equals(next) ? menuStyle(context) : next;
        if (!MENU_RING.equals(panel)) edit.putString(LAST_PANEL_STYLE, panel);
        edit.apply();
    }

    static String lastPanelStyle(Context context) {
        String style = prefs(context).getString(LAST_PANEL_STYLE, MENU_PANEL);
        return MENU_RING.equals(validMenuStyle(style)) ? MENU_PANEL : style;
    }

    private static String validMenuStyle(String style) {
        if (MENU_PANEL.equals(style) || MENU_LIST.equals(style) || MENU_BAR.equals(style)
                || MENU_SIDECAR.equals(style)) return style;
        return MENU_RING;
    }

    private static String layoutKey(String key, String style) {
        return MENU_RING.equals(style) ? key : key + "_" + style;
    }

    // Bit i starts a group before display slot i. Dividers stay in place during a reorder.
    static int sectionStarts(Context context, int count) {
        String style = menuStyle(context);
        if (MENU_RING.equals(style) || count < 2) return 0;
        int defaults = MENU_BAR.equals(style) ? 0 : MENU_SIDECAR.equals(style) ? (1 << 3) | (1 << 6) : 1 << 6;
        int visible = (1 << Math.min(count, Shortcuts.LIMIT)) - 1;
        return prefs(context).getInt(layoutKey(MENU_SECTIONS, style), defaults) & visible & ~1;
    }

    static boolean startsSection(int starts, int index) {
        return (starts & (1 << index)) != 0;
    }

    static void toggleSection(Context context, int index, int count) {
        String style = menuStyle(context);
        if (MENU_RING.equals(style) || index <= 0 || index >= count || index >= Shortcuts.LIMIT) return;
        prefs(context).edit().putInt(layoutKey(MENU_SECTIONS, style),
                sectionStarts(context, Shortcuts.LIMIT) ^ (1 << index)).apply();
    }

    static void resetSections(Context context) {
        prefs(context).edit().remove(layoutKey(MENU_SECTIONS, menuStyle(context))).apply();
    }

    static int ringSizePercent(Context context) {
        SharedPreferences settings = prefs(context);
        String layout = menuStyle(context);
        String key = layoutKey(RING_SIZE_PERCENT, layout);
        if (!MENU_RING.equals(layout) || settings.contains(key)) {
            return clampRingSize(settings.getInt(key, 100));
        }
        String legacySize = settings.getString(LEGACY_RING_SIZE, "normal");
        if ("small".equals(legacySize)) return 84;
        if ("large".equals(legacySize)) return 118;
        return 100;
    }

    static void setRingSizePercent(Context context, int percent) {
        String key = layoutKey(RING_SIZE_PERCENT, menuStyle(context));
        prefs(context).edit().putInt(key, clampRingSize(percent)).apply();
    }

    static float ringScale(Context context) {
        return ringSizePercent(context) / 100f;
    }

    private static int clampRingSize(int percent) {
        return Math.max(MIN_RING_SIZE_PERCENT, Math.min(MAX_RING_SIZE_PERCENT, percent));
    }

    static String ringStyle(Context context) {
        String value = prefs(context).getString(RING_STYLE, STYLE_PETALS);
        if (STYLE_ORBIT.equals(value) || STYLE_HALO.equals(value)
                || STYLE_HEXA.equals(value) || STYLE_DIAL.equals(value)
                || STYLE_MINIMAL.equals(value) || STYLE_PRISM.equals(value)) {
            return value;
        }
        return STYLE_PETALS;
    }

    static void setRingStyle(Context context, String style) {
        prefs(context).edit().putString(RING_STYLE, style).apply();
    }

    static String ringTheme(Context context) {
        String value = prefs(context).getString(RING_THEME, THEME_APP);
        if (THEME_LIGHT.equals(value) || THEME_DARK.equals(value)) return value;
        return THEME_APP;
    }

    static void setRingTheme(Context context, String theme) {
        prefs(context).edit().putString(RING_THEME, theme).apply();
    }

    static boolean isRingDark(Context context) {
        String mode = ringTheme(context);
        if (THEME_DARK.equals(mode)) return true;
        if (THEME_LIGHT.equals(mode)) return false;
        String appTheme = Appearance.theme(context);
        if (Appearance.DARK.equals(appTheme)) return true;
        if (Appearance.LIGHT.equals(appTheme)) return false;
        Context app = context.getApplicationContext();
        int uiMode = (app == null ? context.getResources().getConfiguration()
                : app.getResources().getConfiguration()).uiMode;
        return (uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    static int ringHue(Context context) {
        int hue = prefs(context).getInt(layoutKey(RING_HUE, menuStyle(context)), HUE_DEFAULT);
        if (hue < 0) return HUE_DEFAULT;
        return hue % 360;
    }

    static void setRingHue(Context context, int hue) {
        int stored = hue < 0 ? HUE_DEFAULT : (hue % 360);
        prefs(context).edit().putInt(layoutKey(RING_HUE, menuStyle(context)), stored).apply();
    }

    static int ringAccentLight(int hue) {
        if (hue < 0) return 0xff3454d1;
        return android.graphics.Color.HSVToColor(new float[] {hue % 360, 0.78f, 0.80f});
    }

    static int ringAccentDark(int hue) {
        if (hue < 0) return 0xffaabaff;
        return android.graphics.Color.HSVToColor(new float[] {hue % 360, 0.50f, 0.96f});
    }

    static int ringPreviewColor(int hue) {
        if (hue < 0) return 0xffeef2f8;
        return android.graphics.Color.HSVToColor(new float[] {hue % 360, 0.82f, 0.88f});
    }

    static int ringDimPercent(Context context) {
        int value = prefs(context).getInt(RING_DIM, 0);
        return Math.max(0, Math.min(MAX_DIM_PERCENT, value));
    }

    static void setRingDimPercent(Context context, int percent) {
        int clamped = Math.max(0, Math.min(MAX_DIM_PERCENT, percent));
        prefs(context).edit().putInt(RING_DIM, clamped).apply();
    }

    static float ringDimAlpha(Context context) {
        return ringDimPercent(context) / 100f;
    }

    static int ringBlurDp(Context context) {
        int value = prefs(context).getInt(RING_BLUR, 0);
        return Math.max(0, Math.min(MAX_BLUR_DP, value));
    }

    static void setRingBlurDp(Context context, int dp) {
        int clamped = Math.max(0, Math.min(MAX_BLUR_DP, dp));
        prefs(context).edit().putInt(RING_BLUR, clamped).apply();
    }

    static String launchMode(Context context) {
        String value = prefs(context).getString(LAUNCH_MODE, LAUNCH_FLOATING);
        if (LAUNCH_FULLSCREEN.equals(value) || LAUNCH_SPLIT.equals(value)) return value;
        return LAUNCH_FLOATING;
    }

    static void setLaunchMode(Context context, String mode) {
        prefs(context).edit().putString(LAUNCH_MODE, mode).apply();
    }

    static boolean isFloatingLaunch(Context context) {
        return LAUNCH_FLOATING.equals(launchMode(context));
    }

    static boolean isSplitLaunch(Context context) {
        return LAUNCH_SPLIT.equals(launchMode(context));
    }

    static String windowSize(Context context) {
        String value = prefs(context).getString(WINDOW_SIZE, WINDOW_LARGE);
        if (WINDOW_COMPACT.equals(value) || WINDOW_NORMAL.equals(value)) return value;
        return WINDOW_LARGE;
    }

    static void setWindowSize(Context context, String size) {
        prefs(context).edit().putString(WINDOW_SIZE, size).apply();
    }

    static int floatingWidth(Context context, int displayWidth) {
        String size = windowSize(context);
        if (WINDOW_COMPACT.equals(size)) return Math.min(Ui.dp(context, 380), displayWidth * 65 / 100);
        if (WINDOW_LARGE.equals(size)) return Math.min(Ui.dp(context, 600), displayWidth * 85 / 100);
        return Math.min(Ui.dp(context, 460), displayWidth * 3 / 4);
    }

    static int floatingHeight(Context context, int displayHeight) {
        String size = windowSize(context);
        if (WINDOW_COMPACT.equals(size)) return Math.min(Ui.dp(context, 520), displayHeight * 72 / 100);
        if (WINDOW_LARGE.equals(size)) return Math.min(Ui.dp(context, 760), displayHeight * 88 / 100);
        return Math.min(Ui.dp(context, 620), displayHeight * 4 / 5);
    }

    static boolean isAutoStart(Context context) {
        return prefs(context).getBoolean(AUTO_START, true);
    }

    static void setAutoStart(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(AUTO_START, enabled).apply();
    }

    static boolean usesBaiduSearch(Context context) {
        return prefs(context).getBoolean(CIRCLE_BAIDU, false);
    }

    static void setUsesBaiduSearch(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(CIRCLE_BAIDU, enabled).apply();
    }

    static boolean isCircleShareShown(Context context) {
        return prefs(context).getBoolean(CIRCLE_SHARE, true);
    }

    static void setCircleShareShown(Context context, boolean shown) {
        prefs(context).edit().putBoolean(CIRCLE_SHARE, shown).apply();
    }

    static boolean isCircleCopyShown(Context context) {
        return prefs(context).getBoolean(CIRCLE_COPY, true);
    }

    static void setCircleCopyShown(Context context, boolean shown) {
        prefs(context).edit().putBoolean(CIRCLE_COPY, shown).apply();
    }

    static boolean isCircleSaveShown(Context context) {
        return prefs(context).getBoolean(CIRCLE_SAVE, true);
    }

    static void setCircleSaveShown(Context context, boolean shown) {
        prefs(context).edit().putBoolean(CIRCLE_SAVE, shown).apply();
    }
}
