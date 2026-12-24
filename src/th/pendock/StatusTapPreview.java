package th.pendock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

/** A non-interactive status bar for the menu preview and the gesture guide. */
final class StatusTapPreview extends View {
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dash = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Appearance.Palette colors;
    private final float dp;
    private final String label;

    StatusTapPreview(Context context) {
        super(context);
        colors = Ui.colors(context);
        dp = getResources().getDisplayMetrics().density;
        label = context.getString(R.string.status_preview_label);
        ink.setTextAlign(Paint.Align.CENTER);
        ink.setTypeface(Typeface.DEFAULT_BOLD);
        dash.setColor(colors.accent);
        dash.setStyle(Paint.Style.STROKE);
        dash.setStrokeWidth(1.4f * dp);
        dash.setStrokeCap(Paint.Cap.ROUND);
        dash.setPathEffect(new DashPathEffect(new float[]{4 * dp, 3.5f * dp}, 0));
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), y = getHeight() / 2f;
        float edge = w * PenInput.STATUS_EDGE;
        float inner = w * (.5f - PenInput.STATUS_HALF_CENTER);
        ink.setColor(colors.text);
        ink.setTextSize(Math.min(12 * dp, edge * .34f));
        canvas.drawText("9:41", edge / 2, y - (ink.ascent() + ink.descent()) / 2, ink);
        float pill = Math.min(20 * dp, w * .06f);
        canvas.drawRoundRect(w / 2 - pill, y - 3 * dp, w / 2 + pill, y + 3 * dp, 3 * dp, 3 * dp, ink);

        // Fit Wi-Fi and battery symbols even on a narrow phone preview.
        float unit = Math.min(dp, edge / 48);
        canvas.save();
        canvas.translate(w - edge / 2, y);
        canvas.scale(unit, unit);
        canvas.drawArc(-19, -5, -1, 13, 225, 90, true, ink);
        canvas.drawRoundRect(1, -4.5f, 17, 4.5f, 2, 2, ink);
        canvas.drawRoundRect(18, -2, 19.5f, 2, .75f, .75f, ink);
        canvas.restore();

        ink.setTextSize(13 * dp);
        String text = ink.measureText(label) + 12 * dp <= inner - edge ? label : "×2";
        drawZone(canvas, edge, inner, y, text);
        drawZone(canvas, w - inner, w - edge, y, text);
    }

    private void drawZone(Canvas canvas, float left, float right, float y, String text) {
        float top = 5 * dp, bottom = getHeight() - top, radius = 7 * dp;
        ink.setColor(colors.accentWash);
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, ink);
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, dash);
        ink.setColor(colors.accent);
        canvas.drawText(text, (left + right) / 2, y - (ink.ascent() + ink.descent()) / 2, ink);
    }
}
