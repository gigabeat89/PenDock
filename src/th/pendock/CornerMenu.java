package th.pendock;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** Fixed-corner layouts. The window manager supplies the safe display area. */
final class CornerMenu extends DockMenu {
    private final Context context;
    private final boolean preview, penOnly, canFloat, canSplit, bar, panel, sidecar;
    private final List<Shortcuts.Entry> entries;
    private final int sections, gridCount;
    private final Runnable close;
    private final Consumer<Shortcuts.Entry> launch;
    private final ScrollView card;
    private final LinearLayout content;
    private final TextView caption;
    private Appearance.Palette colors;
    private String battery = "—";
    private LinearLayout gauge;
    private float scale, shade;
    private int hue, sideStep;
    private int sceneWidth, sceneHeight;
    private boolean waiting, closing;
    private final Runnable timeout = () -> { if (waiting) dismiss(); };

    static CornerMenu preview(Context context, List<Shortcuts.Entry> entries) {
        return new CornerMenu(context, false, entries, () -> {}, entry -> {}, true, true, null, true);
    }

    CornerMenu(Context context, boolean useHover, List<Shortcuts.Entry> entries, Runnable close,
            Consumer<Shortcuts.Entry> launch, boolean canFloat, boolean canSplit, Bitmap frame, boolean preview) {
        super(context, frame);
        this.context = context;
        this.preview = preview;
        this.canFloat = canFloat;
        this.canSplit = canSplit;
        this.close = close;
        this.launch = launch;
        this.entries = new ArrayList<>(entries);
        // MainActivity puts the most recently added shortcut at the top.
        Collections.reverse(this.entries);
        String style = RingConfig.menuStyle(context);
        bar = RingConfig.MENU_BAR.equals(style);
        sidecar = RingConfig.MENU_SIDECAR.equals(style);
        panel = RingConfig.MENU_PANEL.equals(style);
        sections = RingConfig.sectionStarts(context, entries.size());
        gridCount = panel ? Math.min(entries.size(), Integer.numberOfTrailingZeros(sections)) : 0;
        penOnly = !preview && useHover && PenInput.isPenOnlyMenu(context);
        waiting = !preview && useHover && PenInput.requiresNearScreen(context);
        shade = RingConfig.ringDimAlpha(context);
        setLayoutDirection(LAYOUT_DIRECTION_LTR);
        setFocusableInTouchMode(!preview);
        if (!preview) backdrop.setOnClickListener(v -> dismiss());
        card = new ScrollView(context);
        card.setVerticalScrollBarEnabled(false);
        card.setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);
        card.setClipToOutline(true);
        card.setClickable(true);
        content = Ui.column(context);
        content.setClickable(true);
        card.addView(content, new ScrollView.LayoutParams(-1, -2));
        card.setOnScrollChangeListener((v, x, y, oldX, oldY) -> {
            hideCaption();
            if (sidecar) hideOptions();
        });
        addView(card, new LayoutParams(-2, -2, Gravity.TOP | Gravity.RIGHT));
        caption = Ui.text(context, "", 14, Color.WHITE, false);
        caption.setVisibility(GONE);
        caption.setSingleLine(true);
        caption.setEllipsize(TextUtils.TruncateAt.END);
        addView(caption, new LayoutParams(-2, -2));
        reloadColors();
        if (preview) {
            setDimAlpha(shade);
        } else {
            card.setVisibility(INVISIBLE);
        }
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (hasWindowFocus()) prepareReveal();
    }

    private void prepareReveal() {
        if (preview || closing) return;
        removeCallbacks(timeout);
        if (waiting) postDelayed(timeout, 280);
        else reveal();
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (preview || closing) return;
        removeCallbacks(timeout);
        if (!focused) {
            if (isAttachedToWindow()) post(close);
        } else prepareReveal();
    }

    private void reveal() {
        if (closing || card.getVisibility() == VISIBLE) return;
        waiting = false;
        removeCallbacks(timeout);
        card.setVisibility(VISIBLE);
        if (bar || sidecar) enterCard(card, .88f, Ui.dp(context, 14), 0f, OPEN_DURATION_MS);
        else if (panel) enterCard(card, .80f, 0f, -Ui.dp(context, 7), OPEN_DURATION_MS);
        else enterCard(card, .86f, 0f, -Ui.dp(context, 16), OPEN_DURATION_MS);
        float alpha = hasBlurFrame() ? 1f : shade;
        if (!ValueAnimator.areAnimatorsEnabled()) backdrop.setAlpha(alpha);
        else if (alpha > 0f) backdrop.animate().alpha(alpha).setDuration(FADE_DURATION_MS)
                .setInterpolator(OPEN).start();
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (preview) return;
        card.setPivotX(card.getWidth());
        card.setPivotY(bar || sidecar ? card.getHeight() * .5f : 0f);
    }

    @Override public boolean dispatchHoverEvent(MotionEvent event) {
        if (waiting && PenInput.isPen(event, 0) && event.getActionMasked() != MotionEvent.ACTION_HOVER_EXIT) reveal();
        return super.dispatchHoverEvent(event);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (closing) return true;
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            hideCaption();
            if (penOnly && (PenInput.isTouchpad(event) || !PenInput.isPen(event, 0))) {
                dismiss();
                return true;
            }
            if (waiting && PenInput.isPen(event, 0)) { reveal(); return true; }
        }
        return super.dispatchTouchEvent(event);
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if (penOnly && PenInput.isTouchpad(event)) {
            if (event.getActionMasked() == MotionEvent.ACTION_BUTTON_PRESS) dismiss();
            return true;
        }
        return super.dispatchGenericMotionEvent(event);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (!preview && event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled() && !hideOptions()) {
                dismiss();
            }
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override void dismiss() { finish(close); }
    @Override void selectOption(ToolOption option) { finish(() -> onOption.accept(option)); }

    private void finish(Runnable action) {
        if (preview || closing) return;
        closing = true;
        removeCallbacks(timeout);
        hideOptions();
        hideCaption();
        card.cancelPendingInputEvents();
        card.animate().cancel();
        backdrop.animate().cancel();
        if (card.getVisibility() != VISIBLE || !ValueAnimator.areAnimatorsEnabled()) {
            action.run();
            return;
        }
        if (backdrop.getAlpha() > 0f) backdrop.animate().alpha(0).setInterpolator(CLOSE).setDuration(105).start();
        card.animate().setUpdateListener(null).alpha(0).translationX(bar || sidecar ? dp(7) : 0).translationY(bar || sidecar ? 0 : -dp(7))
                .setInterpolator(CLOSE).setDuration(105).withEndAction(action).start();
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(timeout);
        removeCallbacks(close);
        card.animate().cancel();
        backdrop.animate().cancel();
        super.onDetachedFromWindow();
    }

    @Override void setBattery(String value) {
        battery = value;
        if (gauge == null) return;
        gauge.removeAllViews();
        int h = dp(10);
        gauge.addView(CornerIcons.battery(context, h, battery), new LinearLayout.LayoutParams(h * 2, h));
        TextView level = text(battery, 13, colors.muted, false);
        level.setPadding(dp(5), 0, 0, 0);
        gauge.addView(level);
        gauge.setContentDescription("—".equals(value) ? context.getString(R.string.pen_battery_unknown)
                : context.getString(R.string.pen_battery, value));
    }

    @Override void setDimAlpha(float alpha) {
        shade = alpha;
        if (preview) backdrop.setAlpha(alpha);
    }

    @Override void reloadColors() {
        colors = Appearance.ringPalette(context);
        hue = RingConfig.ringHue(context);
        rebuild();
    }

    @Override void reloadPreviewSize() { rebuild(); }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        // Build children before their first measure pass, including when attached to a focused host.
        int w = MeasureSpec.getSize(widthSpec), h = MeasureSpec.getSize(heightSpec);
        if (w != sceneWidth || h != sceneHeight) {
            sceneWidth = w;
            sceneHeight = h;
            hideOptions();
            rebuild();
        }
        super.onMeasure(widthSpec, heightSpec);
    }

    private int dp(float n) { return Ui.dp(context, n * scale); }

    private void rebuild() {
        if (sceneWidth == 0 || sceneHeight == 0) return;
        hideCaption();
        if (sidecar) hideOptions();
        content.removeAllViews();
        gauge = null;
        scale = RingConfig.ringScale(context);
        int edge = Ui.dp(context, preview ? 9 : 14);
        int top = Ui.dp(context, preview ? 8 : 9);
        int available = Math.max(1, sceneWidth - edge * 2);
        int count = entries.size();
        boolean rail = sidecar && count > 0;
        int natural = rail ? 76 : bar && count > 0 ? 85 + 60 * count : panel ? 362 : 308;
        if (preview) {
            // Reserve headroom so even the largest size is represented without clipping the preview.
            int height = bar && count > 0 ? 85 : (panel ? 115 : 100)
                    + 98 * ((gridCount + 2) / 3) + (count - gridCount) * (panel ? 52 : 48)
                    + 9 * Integer.bitCount(sections);
            if (rail) height = 78 + 52 * count + 14 * Integer.bitCount(sections);
            int previewWidth = rail ? 400 : natural;
            scale *= Math.min(1f, Math.min(available / (float) Ui.dp(context, previewWidth * 1.35f),
                    Math.max(1, sceneHeight - 2 * top) / (float) Ui.dp(context, height * 1.35f)));
        }
        boolean wrap = bar && count > 1 && dp(natural) > available;
        if (wrap) natural = 85 + 60 * ((count + 1) / 2);
        int width = Math.min(available, dp(natural));
        if (!preview && bar && width < dp(natural)) scale *= width / (float) dp(natural);
        LayoutParams params = (LayoutParams) card.getLayoutParams();
        params.width = width;
        params.rightMargin = edge;
        params.topMargin = top;
        params.bottomMargin = edge;
        card.setLayoutParams(params);
        int radius = dp(rail ? 36 : bar ? 23 : 28);
        GradientDrawable glass = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {alpha(colors.core, 247), alpha(colors.petal, 225)});
        glass.setCornerRadius(radius);
        glass.setStroke(Math.max(1, dp(1)), colors.pick(0xbaffffff, 0x44d2e6ff));
        card.setBackground(glass);
        card.setElevation(dp(preview ? 6 : 14));
        int pad = dp(rail ? 9 : bar ? 11 : 14);
        content.setPadding(pad, dp(bar ? 9 : 12), pad, dp(bar ? 9 : 13));
        if (rail) buildSidecar();
        else if (bar && count > 0) buildBar(wrap);
        else {
            buildHeader();
            if (count == 0) {
                TextView empty = text(context.getString(R.string.empty_ring), 15, colors.muted, false);
                empty.setGravity(Gravity.CENTER);
                empty.setPadding(dp(10), dp(24), dp(10), dp(18));
                empty.setSingleLine(false);
                content.addView(empty);
            } else buildRows();
        }
        card.scrollTo(0, 0);
    }

    private void buildHeader() {
        LinearLayout head = row();
        head.setPadding(dp(5), dp(5), dp(5), dp(15));
        int size = dp(panel ? 46 : 40);
        head.addView(CornerIcons.logo(context), new LinearLayout.LayoutParams(size, size));
        LinearLayout info = Ui.column(context);
        info.setPadding(dp(10), 0, 0, 0);
        info.addView(text("PenDock", panel ? 21 : 18, colors.text, true));
        LinearLayout status = row();
        if (card.getLayoutParams().width >= dp(292)) status.addView(text("M-Pencil", 12, colors.muted, false));
        gauge = row();
        gauge.setPadding(status.getChildCount() == 0 ? 0 : dp(8), 0, 0, 0);
        status.addView(gauge);
        setBattery(battery);
        info.addView(status);
        head.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(closeButton(this::dismiss));
        content.addView(head);
        divider();
    }

    private void buildRows() {
        int count = entries.size();
        for (int start = 0; start < gridCount; start += 3) {
            LinearLayout row = row();
            for (int i = start; i < Math.min(start + 3, gridCount); i++) {
                row.addView(shortcut(entries.get(i), true), new LinearLayout.LayoutParams(0, dp(98), 1));
            }
            row.setWeightSum(3f);
            content.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }
        for (int i = gridCount; i < count; i++) {
            if (RingConfig.startsSection(sections, i)) divider();
            content.addView(shortcut(entries.get(i), false), new LinearLayout.LayoutParams(-1, dp(panel ? 51 : 47)));
        }
    }

    private void buildBar(boolean wrap) {
        int columns = wrap ? (entries.size() + 1) / 2 : entries.size();
        LinearLayout strip = row();
        LinearLayout rows = Ui.column(context);
        for (int i = 0; i < entries.size(); i += columns) {
            if (RingConfig.startsSection(sections, i)) divider(rows);
            LinearLayout line = row();
            for (int j = i + columns - 1; j >= i; j--) {
                View item = j >= entries.size() ? new View(context) : shortcut(entries.get(j), true);
                line.addView(item, new LinearLayout.LayoutParams(0, dp(60), 1));
                // The bar runs right to left, so the divider follows the first icon of a group.
                if (j > i && RingConfig.startsSection(sections, j)) {
                    View rule = new View(context);
                    rule.setBackgroundColor(colors.pick(0x38163256, 0x50e1efff));
                    line.addView(rule, new LinearLayout.LayoutParams(Math.max(1, dp(1)), dp(31)));
                }
            }
            rows.addView(line);
        }
        strip.addView(rows, new LinearLayout.LayoutParams(0, -2, 1));
        View separator = new View(context);
        separator.setBackgroundColor(colors.ringBorder);
        LinearLayout.LayoutParams divider = new LinearLayout.LayoutParams(Math.max(1, dp(1)), dp(31));
        divider.setMargins(dp(6), 0, dp(6), 0);
        strip.addView(separator, divider);
        strip.addView(closeButton(this::dismiss));
        content.addView(strip);
    }

    private void buildSidecar() {
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        int example = 0;
        LayoutParams rail = (LayoutParams) card.getLayoutParams();
        int ruleHeight = Math.max(1, dp(1)) + 2 * dp(4);
        int available = sceneHeight - rail.topMargin - rail.bottomMargin - dp(40)
                - content.getPaddingTop() - content.getPaddingBottom()
                - ruleHeight * (1 + Integer.bitCount(sections));
        // Compress gaps before resorting to scrolling on shorter screens.
        sideStep = Math.max(dp(40), Math.min(dp(52), available / entries.size()));
        for (int i = 0; i < entries.size(); i++) {
            Shortcuts.Entry entry = entries.get(i);
            if (entry.tool == Shortcuts.Tool.TRANSLATE
                    || (!supportsOptions(entries.get(example).tool) && supportsOptions(entry.tool))) example = i;
            if (RingConfig.startsSection(sections, i)) divider();
            View item = shortcut(entry, true);
            content.addView(item, new LinearLayout.LayoutParams(-1, sideStep));
        }
        divider();
        View closeButton = closeButton(this::dismiss);
        content.addView(closeButton, new LinearLayout.LayoutParams(dp(40), dp(40)));
        if (preview) {
            Shortcuts.Entry entry = entries.get(example);
            View anchor = content.findViewWithTag(entry.id);
            // Build both preview pieces in the same measure pass. A posted addView can
            // restart measurement indefinitely in a weighted two-pane settings screen.
            int rules = Integer.bitCount(sections & ((1 << (example + 1)) - 1));
            int center = rail.topMargin + content.getPaddingTop() + sideStep * example + sideStep / 2 + rules * ruleHeight;
            buildSideDetail(anchor, entry, center);
        }
    }

    private void addSideIcon(LinearLayout button, Shortcuts.Entry entry) {
        if (entry.tool == null) {
            int size = dp(34);
            button.addView(CornerIcons.shortcut(context, entry, size, false, false, colors, hue),
                    new LinearLayout.LayoutParams(size, size));
            button.setBackground(states());
            return;
        }
        int[] gradient = CornerIcons.toolGradient(entry.tool, hue);
        GradientDrawable mark = Ui.shape(context, gradient[1], 3);
        mark.setSize(Math.max(1, dp(3)), dp(19));
        mark.setColor(new android.content.res.ColorStateList(
                new int[][]{{android.R.attr.state_selected}, {}},
                new int[]{gradient[1], Color.TRANSPARENT}));
        button.setForegroundGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        button.setForeground(mark);
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_selected},
                CornerIcons.roundedGradient(gradient[0], gradient[1], dp(16)));
        bg.addState(new int[]{android.R.attr.state_pressed}, Ui.shape(context, colors.petalSelected, 15));
        bg.addState(new int[]{android.R.attr.state_focused}, Ui.shape(context, colors.petalSelected, 15));
        ImageView icon = new ImageView(context);
        icon.setImageResource(entry.tool.icon);
        icon.setBackground(bg);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int inset = Math.min(dp(12), (sideStep - dp(25)) / 2);
        icon.setPadding(inset, inset, inset, inset);
        icon.setImageTintList(new android.content.res.ColorStateList(
                new int[][]{{android.R.attr.state_selected}, {}},
                new int[]{Color.WHITE, hue >= 0 ? colors.accent : colors.pick(0xff344b6c, 0xffe6efff)}));
        button.addView(icon, new LinearLayout.LayoutParams(dp(50), Math.min(dp(48), sideStep - dp(2))));
    }

    private boolean showSideDetail(View anchor, Shortcuts.Entry entry) {
        if (closing || !anchor.isAttachedToWindow() || anchor.getParent() != content) return false;
        if (anchor.isSelected()) return true;
        hideOptions();
        int center = card.getTop() + anchor.getTop() - card.getScrollY() + anchor.getHeight() / 2;
        return buildSideDetail(anchor, entry, center);
    }

    private boolean buildSideDetail(View anchor, Shortcuts.Entry entry, int center) {
        LayoutParams rail = (LayoutParams) card.getLayoutParams();
        int margin = rail.topMargin;
        int right = sceneWidth - rail.rightMargin - rail.width - dp(17);
        int width = Math.min(dp(306), right - margin);
        // A modal fallback would intercept the next tap on the hovered shortcut.
        if (width < dp(150)) return false;
        int pad = Math.min(dp(19), width / 14);
        int tint = colors.accent;
        if (entry.tool != null) {
            int[] gradient = CornerIcons.toolGradient(entry.tool, hue);
            tint = colors.pick(gradient[1], gradient[0]);
        }
        ScrollView detail = new ScrollView(context);
        detail.setElevation(dp(preview ? 5 : 14));
        int wash = Appearance.Palette.mix(colors.core, tint, .12f);
        GradientDrawable glass = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{alpha(wash, 248), alpha(colors.petal, 230)});
        glass.setCornerRadius(dp(27));
        glass.setStroke(Math.max(1, dp(1)), colors.pick(0xcaffffff, 0x50d2e6ff));
        detail.setBackground(glass);
        detail.setClipToOutline(true);
        detail.setClickable(!preview);
        LinearLayout body = Ui.column(context);
        body.setPadding(pad, pad, pad, pad);
        detail.addView(body, new ScrollView.LayoutParams(-1, -2));
        LinearLayout header = row();
        int iconSize = Math.min(dp(48), width / 5);
        header.addView(CornerIcons.shortcut(context, entry, iconSize, true, false, colors, hue),
                new LinearLayout.LayoutParams(iconSize, iconSize));
        LinearLayout title = Ui.column(context);
        title.setPadding(dp(10), 0, 0, 0);
        title.addView(text("PenDock", 12, colors.muted, true));
        TextView name = text(label(entry), 18, colors.text, true);
        name.setSingleLine(false);
        name.setMaxLines(2);
        title.addView(name);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        header.addView(closeButton(this::hideOptions));
        body.addView(header);
        LinearLayout actions = row();
        actions.setPadding(0, dp(15), 0, 0);
        body.addView(actions);
        if (supportsOptions(entry.tool) && (preview || onOption != null)) {
            int count = entry.tool == Shortcuts.Tool.CIRCLE_SEARCH ? 4 : entry.tool == Shortcuts.Tool.EXTRACT_TEXT ? 2 : 3;
            if (width - pad * 2 < count * dp(60)) actions.setOrientation(LinearLayout.VERTICAL);
            addToolOptions(entry.tool, actions, colors, scale, tint);
        } else {
            TextView open = text(context.getString(R.string.menu_open), 15, colors.text, true);
            open.setGravity(Gravity.CENTER);
            open.setBackground(states());
            if (!preview) open.setOnClickListener(v -> finish(() -> launch.accept(entry)));
            actions.addView(open, new LinearLayout.LayoutParams(-1, dp(46)));
        }
        detail.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(Math.max(1, sceneHeight - margin * 2), MeasureSpec.AT_MOST));
        LayoutParams lp = new LayoutParams(width, detail.getMeasuredHeight(), Gravity.TOP | Gravity.LEFT);
        lp.leftMargin = right - width;
        lp.topMargin = Math.max(margin, Math.min(center - lp.height / 2, sceneHeight - margin - lp.height));
        detail.setPivotX(width);
        detail.setPivotY(Math.max(0, Math.min(lp.height, center - lp.topMargin)));
        attachOptions(detail, anchor, lp);
        if (!preview) enterCard(detail, .91f, dp(8), 0, 280);
        return true;
    }

    private View shortcut(Shortcuts.Entry entry, boolean tile) {
        String label = label(entry);
        LinearLayout button = row();
        button.setTag(entry.id);
        button.setContentDescription(label);
        if (!sidecar) button.setBackground(states());
        boolean enabled = (entry.tool != Shortcuts.Tool.FLOAT_WINDOW || canFloat)
                && (entry.tool != Shortcuts.Tool.SPLIT_SCREEN || canSplit);
        boolean showMore = !tile && supportsOptions(entry.tool);
        if (tile) {
            button.setGravity(Gravity.CENTER);
            button.setOrientation(LinearLayout.VERTICAL);
        } else button.setPadding(dp(12), 0, showMore ? 0 : dp(10), 0);
        int size = dp(tile ? (bar ? 45 : 49) : entry.tool == null ? 30 : 24);
        if (sidecar) {
            addSideIcon(button, entry);
        } else {
            button.addView(CornerIcons.shortcut(context, entry, size, tile, panel && !tile, colors, hue),
                    new LinearLayout.LayoutParams(size, size));
        }
        if (!bar && !sidecar) {
            TextView name = text(label, tile ? 14 : 16, colors.text, false);
            if (tile) {
                name.setPadding(dp(2), dp(6), dp(2), 0);
                name.setGravity(Gravity.CENTER);
                name.setSingleLine(false);
                name.setMaxLines(2);
            } else name.setPadding(dp(14), 0, dp(4), 0);
            button.addView(name, tile ? new LinearLayout.LayoutParams(-1, -2)
                    : new LinearLayout.LayoutParams(0, -2, 1));
            if (showMore) {
                TextView more = text("⋯", 18, colors.muted, false);
                more.setGravity(Gravity.CENTER);
                if (preview) {
                    more.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
                } else {
                    more.setContentDescription(context.getString(R.string.menu_more_named, label));
                    more.setBackground(states());
                    more.setFocusable(true);
                    more.setOnClickListener(v -> openShortcutOptions(button, entry));
                    more.setOnLongClickListener(v -> openShortcutOptions(button, entry));
                }
                button.addView(more, new LinearLayout.LayoutParams(dp(48), -1));
            }
        }
        if (!enabled) {
            button.setAlpha(.44f);
            button.setContentDescription(context.getString(entry.tool == Shortcuts.Tool.FLOAT_WINDOW
                    ? R.string.float_unavailable_description : R.string.split_unavailable_description));
        }
        button.setOnHoverListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_HOVER_EXIT) hideCaption();
            else if (bar && !hasOptions()) showCaption(v, label);
            else if (sidecar && !preview && enabled && e.getActionMasked() == MotionEvent.ACTION_HOVER_ENTER) {
                // Finish dispatch to the existing children before swapping the detail card.
                v.post(() -> showSideDetail(v, entry));
            }
            return false;
        });
        if (!preview) {
            button.setFocusable(enabled);
            button.setOnClickListener(v -> { if (enabled) finish(() -> launch.accept(entry)); });
            if (sidecar || supportsOptions(entry.tool)) {
                button.setOnLongClickListener(v -> openShortcutOptions(v, entry));
            }
            button.setEnabled(enabled);
        }
        return button;
    }

    private boolean openShortcutOptions(View anchor, Shortcuts.Entry entry) {
        hideCaption();
        if (sidecar && showSideDetail(anchor, entry)) return true;
        return !closing && showOptions(entry.tool, anchor, bar, card);
    }

    private void showCaption(View anchor, String label) {
        if (caption.getVisibility() == VISIBLE && label.contentEquals(caption.getText())) return;
        caption.setText(label);
        caption.setTextSize(14 * scale);
        caption.setPadding(dp(12), dp(6), dp(12), dp(6));
        caption.setBackground(Ui.shape(context, 0xee101d35, 12));
        caption.measure(MeasureSpec.makeMeasureSpec(getWidth() - dp(10), MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(getHeight(), MeasureSpec.AT_MOST));
        int[] a = new int[2], root = new int[2];
        anchor.getLocationOnScreen(a);
        getLocationOnScreen(root);
        LayoutParams lp = new LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT);
        lp.topMargin = card.getBottom() + dp(6);
        lp.leftMargin = Math.max(0, Math.min(a[0] - root[0] + (anchor.getWidth() - caption.getMeasuredWidth()) / 2,
                getWidth() - caption.getMeasuredWidth() - dp(4)));
        caption.setLayoutParams(lp);
        caption.setVisibility(VISIBLE);
    }

    private void hideCaption() { caption.setVisibility(GONE); }

    private View closeButton(Runnable action) {
        int size = dp(36);
        ImageView button = new ImageView(context);
        button.setImageResource(R.drawable.ic_menu_close);
        button.setColorFilter(colors.muted);
        button.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int inset = dp(8);
        button.setPadding(inset, inset, inset, inset);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
        lp.setMarginStart(dp(5));
        button.setLayoutParams(lp);
        button.setContentDescription(context.getString(R.string.close));
        StateListDrawable circle = new StateListDrawable();
        for (int state : new int[]{android.R.attr.state_pressed, android.R.attr.state_hovered, android.R.attr.state_focused}) {
            circle.addState(new int[]{state}, Ui.shape(context, colors.petalSelected, 32));
        }
        circle.addState(new int[]{}, Ui.shape(context, colors.pick(0x16314774, 0x1cf2f7ff), 32));
        button.setBackground(circle);
        if (!preview) {
            button.setFocusable(true);
            button.setOnClickListener(v -> action.run());
        }
        return button;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private void divider() {
        divider(content);
    }

    private void divider(LinearLayout parent) {
        View line = new View(context);
        line.setBackgroundColor(colors.pick(0x22163256, 0x32e1efff));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        lp.setMargins(dp(6), dp(4), dp(6), dp(4));
        parent.addView(line, lp);
    }

    private StateListDrawable states() {
        StateListDrawable bg = new StateListDrawable();
        for (int state : new int[] {android.R.attr.state_pressed, android.R.attr.state_hovered, android.R.attr.state_focused}) {
            bg.addState(new int[]{state}, Ui.shape(context, colors.petalSelected, 15));
        }
        bg.addState(new int[]{android.R.attr.state_selected}, Ui.shape(context, colors.petalSelected, 15));
        bg.addState(new int[]{}, Ui.shape(context, 0, 15));
        return bg;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView label = Ui.text(context, value, size, color, bold);
        label.setTextSize(size * scale);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        return label;
    }

    private String label(Shortcuts.Entry entry) {
        return entry.tool == null ? entry.label : context.getString(entry.tool.label);
    }

    private static int alpha(int color, int alpha) { return (color & 0xffffff) | (alpha << 24); }
}
