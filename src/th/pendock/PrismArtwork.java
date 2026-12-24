package th.pendock;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.SweepGradient;

/** Dial in a fixed coordinate system. Cache all shaders across hover frames. */
final class PrismArtwork {
    static final float RADIUS = 186f;
    static final float ORBIT = 130f / RADIUS;
    static final float HUB = 100f / RADIUS;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path dial = new Path();
    private final float[] ticks = new float[120 * 4];
    private final Shader rim, face, hub;
    private final Shader[] glows;
    private final int[] accents;
    private final int idle;

    PrismArtwork(Shortcuts.Tool[] tools, Appearance.Palette colors, int hue) {
        dial.addCircle(0, 0, RADIUS, Path.Direction.CW);
        idle = hue < 0 ? 0xff92deff : RingConfig.ringAccentDark(hue);
        int tint = hue < 0 ? 221 : hue;
        int top = Color.HSVToColor(242, new float[]{tint, .68f, colors.dark ? .25f : .43f});
        int bottom = Color.HSVToColor(237, new float[]{(tint + 14) % 360, .61f, colors.dark ? .09f : .21f});
        face = new LinearGradient(-70, -180, 80, 175, top, bottom, Shader.TileMode.CLAMP);
        hub = new RadialGradient(0, -76, 157, colors.dark ? 0xff25324a : 0xff354e77,
                colors.dark ? 0xff080e1d : 0xff111a37, Shader.TileMode.CLAMP);
        rim = new SweepGradient(0, 0, new int[]{0xff65e7ff, 0xffad82fa, 0xffff81be,
                0xffffc58d, 0xffb5edff, 0xff70ffe3, 0xff65e7ff}, null);
        for (int i = 0; i < ticks.length; i += 4) {
            double angle = i * (2 * Math.PI / ticks.length);
            float x = (float) Math.cos(angle), y = (float) Math.sin(angle);
            float start = i % 20 == 0 ? 166 : 169;
            ticks[i] = x * start;
            ticks[i + 1] = y * start;
            ticks[i + 2] = x * 173;
            ticks[i + 3] = y * 173;
        }
        accents = new int[tools.length];
        glows = new Shader[tools.length];
        for (int i = 0; i < tools.length; i++) {
            int color = tools[i] == null ? idle : CornerIcons.toolGradient(tools[i], hue)[0];
            accents[i] = color;
            glows[i] = new RadialGradient(0, 0, 65, color, color & 0xffffff, Shader.TileMode.CLAMP);
        }
    }

    int accent(int index) { return index < 0 ? idle : accents[index]; }

    void draw(Canvas canvas, float middle, float radius, float[] dx, float[] dy, float[] highlights) {
        int save = canvas.save();
        canvas.translate(middle, middle);
        canvas.scale(radius / RADIUS, radius / RADIUS);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);
        paint.setShader(face);
        paint.setShadowLayer(13, 0, 5, 0x55061637);
        canvas.drawCircle(0, 0, RADIUS, paint);
        paint.clearShadowLayer();
        paint.setStyle(Paint.Style.STROKE);
        paint.setShader(null);
        paint.setStrokeWidth(1);
        paint.setColor(0x50ffffff);
        canvas.drawCircle(0, 0, RADIUS, paint);
        paint.setColor(Color.WHITE);
        paint.setShader(rim);
        paint.setStrokeWidth(1.7f);
        canvas.drawCircle(0, 0, 179, paint);
        paint.setShader(null);
        paint.setColor(0xadffffff);
        paint.setStrokeWidth(1);
        canvas.drawLines(ticks, paint);
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < dx.length; i++) {
            float focus = highlights[i];
            float x = dx[i] * RADIUS * ORBIT, y = dy[i] * RADIUS * ORBIT;
            paint.setColor(0x0dffffff);
            canvas.drawCircle(x, y, 31, paint);
            if (focus <= 0) continue;
            int layer = canvas.save();
            canvas.clipPath(dial);
            canvas.translate(x * 1.08f, y * 1.08f);
            paint.setShader(glows[i]);
            paint.setAlpha(Math.round(225 * focus));
            canvas.drawCircle(0, 0, 65, paint);
            paint.setShader(null);
            canvas.restoreToCount(layer);
            paint.setColor(0xfff4fcff);
            paint.setAlpha(Math.round(255 * focus));
            canvas.drawCircle(x, y, 31 + 2 * focus, paint);
        }
        paint.setColor(0x2cffffff);
        canvas.drawCircle(0, 0, 100, paint);
        paint.setColor(Color.WHITE);
        paint.setShader(hub);
        canvas.drawCircle(0, 0, 92, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f);
        paint.setColor(0x36ffffff);
        canvas.drawCircle(0, 0, 92, paint);
        canvas.restoreToCount(save);
    }
}
