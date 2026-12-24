package th.pendock;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

/** Icon artwork shared by the corner menu layouts. */
final class CornerIcons {
    private CornerIcons() { }

    static View shortcut(Context context, Shortcuts.Entry entry, int sizePx, boolean tile,
            boolean monochrome, Appearance.Palette colors, int hue) {
        FrameLayout icon = new FrameLayout(context);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        ImageView image = new ImageView(context);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int glyphSize;
        if (entry.tool == null) {
            // App icons already contain their own artwork and branding.
            image.setImageDrawable(copyAppIcon(context, entry, sizePx));
            glyphSize = sizePx;
        } else {
            int[] gradient = toolGradient(entry.tool, hue);
            image.setImageResource(entry.tool.icon);
            if (tile) {
                icon.setBackground(roundedGradient(gradient[0], gradient[1], sizePx * .32f));
                glyphSize = Math.round(sizePx * .56f);
                image.setImageTintList(ColorStateList.valueOf(Color.WHITE));
            } else {
                glyphSize = sizePx;
                int tint = hue >= 0 ? colors.accent
                        : monochrome ? colors.text : colors.pick(gradient[1], gradient[0]);
                image.setImageTintList(ColorStateList.valueOf(tint));
            }
        }
        icon.addView(image, new FrameLayout.LayoutParams(glyphSize, glyphSize, Gravity.CENTER));
        return icon;
    }

    static Drawable copyAppIcon(Context context, Shortcuts.Entry entry, int sizePx) {
        Drawable source = entry.icon;
        if (source == null) source = context.getPackageManager().getDefaultActivityIcon();
        Drawable.ConstantState state = source.getConstantState();
        if (state != null) return state.newDrawable(context.getResources(), context.getTheme()).mutate();

        // A drawable without a constant state must not be shared between ImageViews.
        Bitmap bitmap = Bitmap.createBitmap(Math.max(1, sizePx), Math.max(1, sizePx), Bitmap.Config.ARGB_8888);
        Rect previous = new Rect(source.getBounds());
        try {
            int sourceW = source.getIntrinsicWidth();
            int sourceH = source.getIntrinsicHeight();
            int width = sizePx;
            int height = sizePx;
            if (sourceW > 0 && sourceH > 0) {
                float scale = sizePx / (float) Math.max(sourceW, sourceH);
                width = Math.round(sourceW * scale);
                height = Math.round(sourceH * scale);
            }
            int left = (sizePx - width) / 2;
            int top = (sizePx - height) / 2;
            source.setBounds(left, top, left + width, top + height);
            source.draw(new Canvas(bitmap));
        } finally {
            source.setBounds(previous);
        }
        return new BitmapDrawable(context.getResources(), bitmap);
    }

    static int[] toolGradient(Shortcuts.Tool tool, int hue) {
        if (hue >= 0) {
            return new int[] {
                    Color.HSVToColor(new float[] {hue % 360, .56f, .98f}),
                    Color.HSVToColor(new float[] {hue % 360, .86f, .83f})
            };
        }
        switch (tool) {
            case SCREENSHOT: return new int[] {0xff52acf9, 0xff1970ec};
            case CIRCLE_SEARCH: return new int[] {0xffb086ff, 0xff7645ed};
            case TRANSLATE: return new int[] {0xff38ccbc, 0xff049e9b};
            case EXTRACT_TEXT: return new int[] {0xffffb74d, 0xfffa812e};
            case PIN_SCREEN: return new int[] {0xffff8196, 0xffef4772};
            case COLOR_PICKER: return new int[] {0xff718eff, 0xff4559e3};
            case FLOAT_WINDOW:
            case SPLIT_SCREEN: return new int[] {0xff75bdff, 0xff1f7beb};
            case LASER_POINTER: return new int[] {0xffff9c99, 0xfff25453};
            case LOCK: return new int[] {0xffa4b7d9, 0xff57647f};
            default: return new int[] {0xff65b8ff, 0xff2763ed};
        }
    }

    static GradientDrawable roundedGradient(int start, int end, float radius) {
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {start, end});
        background.setCornerRadius(radius);
        return background;
    }

    static View logo(Context context) {
        ImageView logo = new ImageView(context);
        logo.setImageResource(R.drawable.ic_launcher_ring);
        logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return logo;
    }

    static View battery(Context context, int sizePx, String value) {
        int percent = batteryPercent(value);
        Appearance.Palette palette = Appearance.ringPalette(context);
        int color = percent < 0 ? palette.muted : percent <= 20
                ? palette.pick(0xffef4444, 0xffff8686) : palette.pick(0xff13ac75, 0xff5fe5ab);
        View gauge = new View(context) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override protected void onDraw(Canvas canvas) {
                float width = getWidth();
                float height = getHeight();
                if (width < 1 || height < 1) return;
                float stroke = Math.max(1f, height * .10f);
                float bodyRight = width - height * .26f;
                float left = stroke / 2f;
                float top = stroke / 2f;
                float bottom = height - stroke / 2f;
                float radius = height * .22f;
                paint.setColor(color);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(stroke);
                canvas.drawRoundRect(left, top, bodyRight, bottom, radius, radius, paint);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawRoundRect(bodyRight + stroke, height * .30f, width, height * .70f,
                        radius * .4f, radius * .4f, paint);
                if (percent > 0) {
                    float innerLeft = left + stroke * 1.5f;
                    float innerRight = bodyRight - stroke * 1.5f;
                    float fillRight = innerLeft + (innerRight - innerLeft) * percent / 100f;
                    float fillRadius = Math.min(radius * .55f, (fillRight - innerLeft) / 2f);
                    canvas.drawRoundRect(innerLeft, top + stroke * 1.5f,
                            fillRight, bottom - stroke * 1.5f, fillRadius, fillRadius, paint);
                }
            }
        };
        gauge.setMinimumHeight(sizePx);
        gauge.setMinimumWidth(sizePx * 2);
        gauge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return gauge;
    }

    private static int batteryPercent(String value) {
        if (value == null) return -1;
        int percent = 0;
        boolean found = false;
        for (int i = 0; i < value.length(); i++) {
            int digit = Character.digit(value.charAt(i), 10);
            if (digit < 0) continue;
            found = true;
            percent = Math.min(100, percent * 10 + digit);
        }
        return found ? percent : -1;
    }
}
