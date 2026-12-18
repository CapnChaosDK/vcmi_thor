package eu.vcmi.vcmi;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

import static eu.vcmi.vcmi.ThorDeckDrawing.*;

/** Two non-interactive casualty columns above the native dialog actions. */
final class ThorResultDeck
{
    static void draw(Canvas canvas, Paint paint, ThorSkin skin, RectF frame, float bottom,
                     ThorBrowserState page, String outcome, ThorBattleDashboard.Artwork artwork)
    {
        float w = frame.width(), h = frame.height(), gap = w * .014f;
        float top = frame.top + h * (page.pageCount > 1 ? .17f : .133f);
        float banner = h * .14f;
        float left = frame.left + w * .04f;
        float right = frame.right - w * .04f;
        TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        text.setColor(TEXT);
        float size = h * .048f;
        StaticLayout message;
        do
        {
            text.setTextSize(size);
            message = StaticLayout.Builder.obtain(outcome, 0, outcome.length(), text,
                    Math.max(1, (int) (right - left))).setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setIncludePad(false).build();
            size *= .9f;
        } while (message.getHeight() > banner && size > 1);
        canvas.save();
        canvas.clipRect(left, top, right, top + banner);
        canvas.translate(left, top + (banner - message.getHeight()) / 2);
        message.draw(canvas);
        canvas.restore();
        top += banner + gap;
        float width = (right - left - gap) / 2;
        float header = h * .09f;
        float available = bottom - gap - top - header;
        if (available <= 0) return;
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setStyle(Paint.Style.FILL);
        for (int side = 0; side < 2; ++side)
        {
            float x = left + side * (width + gap);
            skin.panel(canvas, new RectF(x, top, x + width, bottom - gap), 0x980c0805);
            skin.panel(canvas, new RectF(x, top, x + width, top + header),
                    side == 0 ? 0xb87e2618 : 0xc0184268);
            paint.setColor(TEXT);
            paint.setFakeBoldText(true);
            drawFittedText(canvas, paint, page.labels[side], x + width / 2, top + header / 2,
                    width - 2 * gap, h * .037f);
            paint.setFakeBoldText(false);
            int rows = 3;
            while (rows > 0 && page.labels[2 * rows + side].isEmpty()) --rows;
            if (rows == 0)
                drawFittedText(canvas, paint, "—", x + width / 2, top + header + available / 2, width, h * .04f);
            for (int row = 0; row < rows; ++row)
            {
                int index = 2 + 2 * row + side;
                float cy = top + header + (row + .5f) * available / rows;
                float icon = Math.min(width * .32f, available / rows * .78f);
                float start = x + gap;
                if (page.targets[index] > 0 && artwork.draw(canvas,
                        ThorVisualAssetKey.forCreature(page.targets[index] - 1),
                        new RectF(start, cy - icon / 2, start + icon, cy + icon / 2)))
                    start += icon + gap;
                float room = x + width - gap - start;
                drawFittedText(canvas, paint, page.labels[index], start + room / 2, cy, room, h * .04f);
            }
        }
    }
}
