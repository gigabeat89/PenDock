package th.pendock;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewPropertyAnimator;
import android.view.WindowManager;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.function.Consumer;

/** Common host for a full-screen menu or its embedded, non-launching preview. */
abstract class DockMenu extends FrameLayout {
    static final int OPEN_DURATION_MS = 440;
    static final int FADE_DURATION_MS = 190;
    static final PathInterpolator SPRING = openingSpring();
    static final PathInterpolator OPEN = new PathInterpolator(.18f, .68f, .22f, 1f);
    static final PathInterpolator CLOSE = new PathInterpolator(.35f, 0f, .85f, .52f);
    final View backdrop;
    private Bitmap blurFrame;
    private View options, optionAnchor;
    Consumer<ToolOption> onOption;

    DockMenu(Context context, Bitmap frame) {
        super(context);
        int blurDp = RingConfig.ringBlurDp(context);
        if (frame != null && blurDp > 0 && Build.VERSION.SDK_INT >= 31) {
            blurFrame = frame;
            Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
            Rect dest = new Rect();
            int[] origin = new int[2];
            Rect display = context.getSystemService(WindowManager.class).getCurrentWindowMetrics().getBounds();
            int shade = Color.argb(Math.round(RingConfig.ringDimAlpha(context) * 255f), 0, 0, 0);
            backdrop = new View(context) {
                @Override protected void onDraw(Canvas canvas) {
                    if (blurFrame == null || blurFrame.isRecycled()) return;
                    getLocationOnScreen(origin);
                    dest.set(-origin[0], -origin[1], display.width() - origin[0], display.height() - origin[1]);
                    canvas.drawBitmap(blurFrame, null, dest, paint);
                    // Composite the shade before blur so hover updates cannot re-blend it separately.
                    canvas.drawColor(shade);
                }
            };
            int radius = Ui.dp(context, blurDp);
            backdrop.setRenderEffect(RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP));
        } else {
            if (frame != null) frame.recycle();
            backdrop = new View(context);
            backdrop.setBackgroundColor(Color.BLACK);
        }
        backdrop.setAlpha(0);
        backdrop.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(backdrop, new LayoutParams(-1, -1));
    }

    final boolean hasBlurFrame() { return blurFrame != null; }

    private static PathInterpolator openingSpring() {
        // Keep the initial sweep, then settle after one soft overshoot and a smaller recoil.
        Path path = new Path();
        path.moveTo(0f, 0f);
        path.cubicTo(.095f, .42f, .19f, 1.07f, .38f, 1.07f);
        path.cubicTo(.51f, 1.07f, .58f, .976f, .70f, .976f);
        path.cubicTo(.81f, .976f, .88f, 1f, 1f, 1f);
        return new PathInterpolator(path);
    }

    static float openingAlpha(float progress) {
        // The artwork stays opaque as the spring crosses its resting position.
        float remaining = Math.max(0f, 1f - 1.25f * progress);
        return 1f - remaining * remaining;
    }

    static ViewPropertyAnimator springIn(View view, int duration) {
        view.setAlpha(0f);
        return view.animate().scaleX(1f).scaleY(1f).setDuration(duration).setInterpolator(SPRING)
                .setUpdateListener(a -> view.setAlpha(openingAlpha(a.getAnimatedFraction()))).withLayer();
    }

    // Transform one layer so icons, labels and their hit targets move together.
    static void enterCard(View card, float scale, float x, float y, int duration) {
        if (!ValueAnimator.areAnimatorsEnabled()) return;
        card.setScaleX(scale);
        card.setScaleY(scale);
        card.setTranslationX(x);
        card.setTranslationY(y);
        springIn(card, duration).translationX(0f).translationY(0f).start();
    }

    abstract void setBattery(String battery);
    abstract void reloadPreviewSize();
    abstract void reloadColors();
    abstract void setDimAlpha(float alpha);
    abstract void dismiss();
    abstract void selectOption(ToolOption option);

    final boolean hasOptions() { return options != null; }
    final boolean hideOptions() {
        if (options == null) return false;
        if (optionAnchor != null) optionAnchor.setSelected(false);
        optionAnchor = null;
        removeView(options);
        options = null;
        return true;
    }

    static boolean supportsOptions(Shortcuts.Tool tool) {
        return tool == Shortcuts.Tool.TRANSLATE || tool == Shortcuts.Tool.CIRCLE_SEARCH
                || tool == Shortcuts.Tool.EXTRACT_TEXT || tool == Shortcuts.Tool.LASER_POINTER;
    }

    /** Keep the submenu in this overlay so it cannot steal window focus from the menu. */
    final boolean showOptions(Shortcuts.Tool tool, View anchor, boolean below, View container) {
        if (!supportsOptions(tool) || onOption == null || hasOptions() || !isAttachedToWindow()) return false;
        Context context = getContext();
        Appearance.Palette colors = Appearance.ringPalette(context);
        float scale = RingConfig.ringScale(context);
        int pad = Ui.dp(context, 9 * scale);
        FrameLayout scrim = new FrameLayout(context);
        scrim.setElevation(Ui.dp(context, 28));
        scrim.setOnClickListener(v -> hideOptions());
        ScrollView card = new ScrollView(context);
        card.setElevation(Ui.dp(context, 9));
        card.setBackground(Ui.border(context, colors.core, 20, colors.ringBorder));
        card.setClipToOutline(true);
        LinearLayout list = Ui.column(context);
        list.setPadding(pad, pad, pad, pad);
        card.addView(list);
        TextView title = Ui.text(context, context.getString(tool.label), 15, colors.text, true);
        title.setTextSize(15 * scale);
        title.setPadding(pad, pad, pad, pad);
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        android.widget.ImageView close = new android.widget.ImageView(context);
        close.setImageResource(R.drawable.ic_menu_close);
        close.setPadding(pad, pad, pad, pad);
        close.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        close.setColorFilter(colors.muted);
        close.setBackground(Ui.pressable(context, colors.rail, 30, 0));
        close.setContentDescription(context.getString(R.string.close));
        close.setOnClickListener(v -> hideOptions());
        header.addView(close, new LinearLayout.LayoutParams(4 * pad, 4 * pad));
        list.addView(header);
        View line = new View(context);
        line.setBackgroundColor(colors.ringBorder);
        LinearLayout.LayoutParams rule = new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(context, .8f)));
        rule.setMargins(pad, pad / 2, pad, pad / 2);
        list.addView(line, rule);
        addToolOptions(tool, list, colors, scale, colors.accent);
        int width = Math.min(Ui.dp(context, 215 * scale), Math.max(1, getWidth() - 2 * pad));
        card.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(Math.max(1, getHeight() - 2 * pad), MeasureSpec.AT_MOST));
        // getGlobalVisibleRect includes the translated and scaled Ring artwork.
        Rect pos = new Rect(), bounds = new Rect();
        if (!anchor.getGlobalVisibleRect(pos) || !container.getGlobalVisibleRect(bounds)) return false;
        int[] origin = new int[2];
        getLocationInWindow(origin);
        pos.offset(-origin[0], -origin[1]);
        bounds.offset(-origin[0], -origin[1]);
        int x = bounds.left - pad - width;
        int right = bounds.right + pad;
        boolean preferRight = pos.centerX() > bounds.centerX();
        if (!below && (x < pad || preferRight) && right + width + pad <= getWidth()) x = right;
        if (below) x = pos.right - width;
        int y = below ? bounds.bottom + pad : pos.top;
        LayoutParams lp = new LayoutParams(width, card.getMeasuredHeight(), Gravity.TOP | Gravity.LEFT);
        lp.leftMargin = Math.max(pad, Math.min(x, getWidth() - width - pad));
        lp.topMargin = Math.max(pad, Math.min(y, getHeight() - lp.height - pad));
        scrim.addView(card, lp);
        attachOptions(scrim, anchor, new LayoutParams(-1, -1));
        card.setPivotX(Math.max(0, Math.min(width, pos.centerX() - lp.leftMargin)));
        card.setPivotY(Math.max(0, Math.min(lp.height, pos.centerY() - lp.topMargin)));
        enterCard(card, .86f, 0f, 0f, 310);
        return true;
    }

    final void attachOptions(View view, View anchor, LayoutParams params) {
        optionAnchor = anchor;
        anchor.setSelected(true);
        options = view;
        addView(view, params);
    }

    final void addToolOptions(Shortcuts.Tool tool, LinearLayout list, Appearance.Palette colors,
            float scale, int tint) {
        switch (tool) {
            case TRANSLATE:
                addOption(list, ToolOption.TRANSLATE_BOX, R.string.translate_mode_box, colors, scale, tint);
                addOption(list, ToolOption.TRANSLATE_POINT, R.string.translate_mode_point, colors, scale, tint);
                addOption(list, ToolOption.TRANSLATE_FULL, R.string.translate_mode_full, colors, scale, tint);
                break;
            case CIRCLE_SEARCH:
                addOption(list, ToolOption.SEARCH, R.string.menu_search, colors, scale, tint);
                addOption(list, ToolOption.SHARE, R.string.circle_action_share, colors, scale, tint);
                addOption(list, ToolOption.COPY, R.string.circle_action_copy, colors, scale, tint);
                addOption(list, ToolOption.SAVE, R.string.circle_action_save, colors, scale, tint);
                break;
            case EXTRACT_TEXT:
                addOption(list, ToolOption.EXTRACT_BOX, R.string.translate_mode_box, colors, scale, tint);
                addOption(list, ToolOption.EXTRACT_FULL, R.string.translate_mode_full, colors, scale, tint);
                break;
            case LASER_POINTER:
                addOption(list, ToolOption.LASER_RED, R.string.ink_red, colors, scale, tint);
                addOption(list, ToolOption.LASER_GREEN, R.string.menu_green, colors, scale, tint);
                addOption(list, ToolOption.LASER_BLUE, R.string.ink_blue, colors, scale, tint);
                break;
            default: break;
        }
    }

    private void addOption(LinearLayout list, ToolOption option, int label,
            Appearance.Palette colors, float scale, int tint) {
        Context context = getContext();
        TextView row = Ui.text(context, context.getString(label), 15, colors.text, false);
        row.setTag(option);
        row.setTextSize(15 * scale);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinHeight(Ui.dp(context, Math.max(42, 46 * scale)));
        int pad = Ui.dp(context, 10 * scale);
        row.setPadding(pad, 0, pad, 0);
        int dot = option == ToolOption.LASER_RED ? 0xffff4848
                : option == ToolOption.LASER_GREEN ? 0xff10ba70
                : option == ToolOption.LASER_BLUE ? 0xff3479ff : 0;
        if (dot != 0) {
            android.graphics.drawable.GradientDrawable swatch = Ui.shape(context, dot, 16);
            swatch.setBounds(0, 0, pad * 2, pad * 2);
            row.setCompoundDrawables(swatch, null, null, null);
            row.setCompoundDrawablePadding(pad);
        } else {
            int icon;
            switch (option) {
                case TRANSLATE_BOX: case EXTRACT_BOX: icon = R.drawable.ic_menu_box; break;
                case TRANSLATE_POINT: icon = R.drawable.ic_menu_point; break;
                case TRANSLATE_FULL: case EXTRACT_FULL: icon = R.drawable.ic_menu_full; break;
                case SEARCH: icon = R.drawable.ic_circle_search; break;
                case SHARE: icon = R.drawable.ic_share; break;
                case COPY: icon = R.drawable.ic_copy; break;
                case SAVE: icon = R.drawable.ic_save; break;
                default: throw new IllegalStateException("Unknown tool option " + option);
            }
            android.graphics.drawable.Drawable glyph = context.getDrawable(icon).mutate();
            glyph.setBounds(0, 0, pad * 2, pad * 2);
            glyph.setTint(tint);
            row.setCompoundDrawables(glyph, null, null, null);
            row.setCompoundDrawablePadding(pad);
        }
        boolean tile = list.getOrientation() == LinearLayout.HORIZONTAL;
        if (tile) {
            row.setTextSize(12 * scale);
            row.setGravity(Gravity.CENTER);
            row.setMinHeight(Ui.dp(context, 78 * scale));
            row.setPadding(pad / 3, pad, pad / 3, pad);
            row.setCompoundDrawables(null, row.getCompoundDrawables()[0], null, null);
            row.setBackground(Ui.pressable(context, colors.pick(0xcfffffff, 0x22ffffff), 15, colors.ringBorder));
        } else row.setBackground(Ui.pressable(context, Color.TRANSPARENT, 12, 0));
        row.setOnHoverListener((v, e) -> {
            row.setTextColor(e.getActionMasked() == android.view.MotionEvent.ACTION_HOVER_EXIT
                    ? colors.text : colors.accent);
            return false;
        });
        if (onOption != null) {
            row.setFocusable(true);
            row.setOnClickListener(v -> { hideOptions(); selectOption(option); });
        }
        LinearLayout.LayoutParams lp = tile ? new LinearLayout.LayoutParams(0, -1, 1)
                : new LinearLayout.LayoutParams(-1, -2);
        if (tile && list.getChildCount() > 0) lp.leftMargin = Ui.dp(context, 7 * scale);
        list.addView(row, lp);
    }

    @Override protected void onDetachedFromWindow() {
        if (blurFrame != null) {
            blurFrame.recycle();
            blurFrame = null;
        }
        super.onDetachedFromWindow();
    }
}
