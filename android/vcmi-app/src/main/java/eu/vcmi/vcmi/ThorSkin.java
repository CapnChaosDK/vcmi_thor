package eu.vcmi.vcmi;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;

import static eu.vcmi.vcmi.ThorDeckDrawing.*;

/** View-local rendering only. IDs mirror the installed resource list in ThorVisualAssetPublisher. */
final class ThorSkin
{
    private final ThorVisualAssetCache<Bitmap> assets;
    private final Paint brush = new Paint();
    private Bitmap tile;
    private BitmapShader texture;

    ThorSkin(ThorVisualAssetCache<Bitmap> assets)
    {
        this.assets = assets;
    }

    void panel(Canvas canvas, RectF box, int shade)
    {
        Bitmap next = assets.get(ThorVisualAssetKey.forInterface(0));
        if (next != tile)
        {
            tile = next;
            texture = tile == null ? null : new BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        }
        brush.setStyle(Paint.Style.FILL);
        brush.setColor(PARCHMENT_DARK);
        brush.setShader(texture);
        canvas.drawRect(box, brush);
        brush.setShader(null);
        brush.setColor(shade);
        canvas.drawRect(box, brush);
        rim(canvas, box, GOLD);
    }

    void rim(Canvas canvas, RectF box, int color)
    {
        float line = Math.max(1f, Math.min(box.height(), box.width()) * .014f);
        line = Math.min(line, 3f);
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeWidth(line);
        brush.setColor(color);
        canvas.drawRect(box, brush);
        brush.setStyle(Paint.Style.FILL);
    }

    void button(Canvas canvas, RectF box, String label, boolean enabled, boolean active, long key, boolean stacked)
    {
        panel(canvas, box, !enabled ? 0xdf252322 : active ? 0x805e3306 : 0x70190100);
        float h = box.height(), w = box.width();
        float edge = Math.min(w, h) * .045f;
        brush.setColor(active ? 0xff241609 : enabled ? 0xffbb8750 : 0xff605749);
        canvas.drawRect(box.left, box.top, box.right, box.top + edge, brush);
        brush.setColor(active ? GOLD : 0xff231407);
        canvas.drawRect(box.left, box.bottom - edge, box.right, box.bottom, brush);
        rim(canvas, box, active ? Color.YELLOW : enabled ? GOLD : STONE_LIGHT);
        Bitmap art = key == 0 ? null : assets.get(key);
        float x = box.centerX(), y = box.centerY(), room = w * .91f;
        if (art != null && !art.isRecycled())
        {
            float scale = Math.min(w * (stacked ? .8f : .26f) / art.getWidth(),
                    h * (stacked ? .54f : .78f) / art.getHeight());
            float aw = art.getWidth() * scale, ah = art.getHeight() * scale;
            float cx = stacked ? x : box.left + w * .16f;
            float cy = stacked ? box.top + h * .35f : y;
            brush.setAlpha(enabled ? 255 : 96);
            canvas.drawBitmap(art, null, new RectF(cx - aw/2, cy - ah/2, cx + aw/2, cy + ah/2), brush);
            brush.setAlpha(255);
            if (stacked) y = box.top + h * .79f;
            else { x += w * .14f; room = w * .65f; }
        }
        brush.setTextAlign(Paint.Align.CENTER);
        brush.setFakeBoldText(true);
        brush.setColor(enabled ? TEXT : MUTED_TEXT);
        drawFittedText(canvas, brush, label, x, y, room, h * (stacked ? .245f : .38f));
    }
}
