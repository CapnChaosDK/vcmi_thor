package eu.vcmi.vcmi;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.StaticLayout;

import static eu.vcmi.vcmi.ThorDeckDrawing.*;

/** Drawing only. Browser and confirmation controls retain their native action paths. */
final class ThorConstructionDeck
{
    interface Artwork { boolean draw(Canvas canvas, long key, RectF area); }

    private final Context context;
    private final Artwork art;
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final int SHORT = 0xffffb69b;
    private static final int READY = 0xffc4edab;

    ThorConstructionDeck(Context context, Artwork art)
    {
        this.context = context;
        this.art = art;
        brush.setTextAlign(Paint.Align.CENTER);
    }

    private void label(Canvas c, String text, float x, float y, float width, float size, int color)
    {
        brush.setStyle(Paint.Style.FILL);
        brush.setColor(color);
        drawFittedText(c, brush, text, x, y, width, size);
    }

    private void lines(Canvas c, String text, RectF area, float size)
    {
        StaticLayout layout = paragraph(text, TEXT, size, area.width());
        while (layout.getHeight() > area.height() && size > 15)
            layout = paragraph(text, TEXT, --size, area.width());
        drawParagraph(c, layout, area, 0);
    }

    private void panel(Canvas c, RectF box, boolean selected)
    {
        float radius = box.height() * .07f;
        brush.setStyle(Paint.Style.FILL);
        brush.setColor(selected ? PARCHMENT_DARK : STONE_DARK);
        c.drawRoundRect(box, radius, radius, brush);
        brush.setStyle(Paint.Style.STROKE);
        brush.setColor(selected ? GOLD : STONE_LIGHT);
        brush.setStrokeWidth(selected ? 5 : 2);
        c.drawRoundRect(box, radius, radius, brush);
    }

    void hall(Canvas c, RectF f, ThorConstruction p, int selected)
    {
        float w = f.width(), h = f.height();
        if (p != null)
        {
            int columns = p.resources > 8 ? (p.resources + 1) / 2 : p.resources;
            float cell = w * .89f / columns;
            for (int i = 0; i < p.resources; i++)
            {
                float x = f.left + w * .055f + cell * (i % columns);
                float y = f.top + h * (p.resources > 8 ? .149f + .029f * (i / columns) : .16f);
                float r = Math.min(cell * .14f, h * (p.resources > 8 ? .012f : .017f));
                boolean drawn = art.draw(c, p.resourceKey(i), new RectF(x, y - r, x + 2 * r, y + r));
                String value = (drawn ? "" : p.resource(i) + " ") + p.have(i);
                label(c, value, x + cell * (drawn ? .63f : .5f), y, cell * (drawn ? .67f : .96f), h * .023f, TEXT);
            }
        }
        RectF detail = new RectF(f.left + .055f * w, f.top + .697f * h, f.right - .055f * w, f.top + .795f * h);
        panel(c, detail, false);
        detail.inset(.015f * w, .008f * h);
        String message = context.getString(R.string.thor_hall_hint);
        if (selected >= 0 && p != null)
        {
            String missing = p.shortage(selected);
            message = p.reason(selected).replace('\n', ' ');
            if (!missing.isEmpty()) message += "  ·  " + context.getString(R.string.thor_hall_missing, missing);
            else if (!p.description(selected).isEmpty()) message += "  " + p.description(selected);
        }
        lines(c, message, detail, .025f * h);
    }

    void card(Canvas c, RectF b, ThorConstruction p, int row, String published, boolean built, boolean enabled, boolean selected)
    {
        panel(c, b, selected);
        float w = b.width(), h = b.height(), left = b.left + w * .02f;
        if (p != null && art.draw(c, p.buildingKey(row), new RectF(left, b.top + .06f * h,
                left + w * .17f, b.bottom - .06f * h))) left += w * .19f;
        int split = published.indexOf('\n');
        String name = split < 0 ? published : published.substring(0, split);
        String cost = split < 0 ? "" : published.substring(split + 1);
        String state = context.getString(built ? R.string.thor_town_hall_built : enabled
                ? R.string.thor_town_hall_buildable : R.string.thor_town_hall_unavailable);
        String missing = p == null ? "" : p.shortage(row);
        if (!enabled && !built && !missing.isEmpty()) state = context.getString(R.string.thor_hall_missing, missing);
        float right = b.right - .30f * w;
        brush.setFakeBoldText(true);
        label(c, (selected ? "▶ " : "") + name, (left + right) / 2, b.top + h * (built ? .5f : .29f), right - left, h * .31f, TEXT);
        brush.setFakeBoldText(false);
        label(c, (enabled ? "✓ " : built ? "◆ " : "! ") + state, b.right - .155f * w, b.top + h * (built ? .5f : .29f),
                .28f * w, h * .25f, enabled ? READY : built ? MUTED_TEXT : SHORT);
        if (built) return;
        int count = 0;
        if (p != null)
            for (int i = 0; i < p.resources; i++) if (p.cost(row, i) > 0) count++;
        float y = b.top + .71f * h;
        if (count == 0 || count > 7)
        {
            label(c, cost, (left + b.right) / 2, y, b.right - left - .02f * w, h * .25f, PARCHMENT);
            return;
        }
        float cell = Math.min(.23f * w, (b.right - left - .01f * w) / count);
        for (int i = 0; i < p.resources; i++)
        {
            if (p.cost(row, i) == 0) continue;
            float r = Math.min(.16f * h, .16f * cell);
            boolean drawn = art.draw(c, p.resourceKey(i), new RectF(left, y - r, left + 2 * r, y + r));
            String value = (drawn ? "" : p.resource(i) + " ") + p.cost(row, i);
            label(c, value, left + cell * (drawn ? .65f : .5f), y, cell * (drawn ? .64f : .95f),
                    .26f * h, p.left(row, i) < 0 ? SHORT : TEXT);
            left += cell;
        }
    }

    void review(Canvas c, RectF f, float top, String town, String building, ThorConstruction p)
    {
        float w = f.width(), h = f.height(), x = f.left, y = f.top;
        RectF icon = new RectF(x + .06f * w, top, x + .32f * w, y + .235f * h);
        boolean drawn = art.draw(c, p.buildingKey(0), icon);
        float center = x + w * (drawn ? .645f : .5f);
        float width = w * (drawn ? .59f : .86f);
        label(c, town, center, top + .027f * h, width, .032f * h, TEXT);
        label(c, building, center, top + .088f * h, width, .045f * h, GOLD);
        lines(c, p.description(0), new RectF(x + .06f * w, y + .24f * h, x + .94f * w, y + .325f * h), .026f * h);
        RectF table = new RectF(x + .055f * w, y + .355f * h, x + .945f * w, y + .795f * h);
        panel(c, table, false);
        float at = y + .39f * h;
        label(c, context.getString(R.string.thor_hall_have), x + .48f * w, at, .17f * w, .028f * h, GOLD);
        label(c, context.getString(R.string.thor_hall_cost), x + .66f * w, at, .17f * w, .028f * h, GOLD);
        label(c, context.getString(R.string.thor_hall_left), x + .84f * w, at, .17f * w, .028f * h, GOLD);
        int count = 0;
        for (int i = 0; i < p.resources; i++) if (p.cost(0, i) > 0) count++;
        float step = .29f * h / Math.max(4, count);
        for (int i = 0; i < p.resources; i++)
        {
            if (p.cost(0, i) == 0) continue;
            at += step;
            float r = Math.min(.027f * w, .42f * step), size = Math.min(.031f * h, .73f * step);
            art.draw(c, p.resourceKey(i), new RectF(x + .1f * w - r, at - r, x + .1f * w + r, at + r));
            label(c, p.resource(i), x + .255f * w, at, .24f * w, size, TEXT);
            label(c, String.valueOf(p.have(i)), x + .48f * w, at, .17f * w, size, TEXT);
            label(c, String.valueOf(p.cost(0, i)), x + .66f * w, at, .17f * w, size, TEXT);
            label(c, String.valueOf(p.left(0, i)), x + .84f * w, at, .17f * w, size, p.left(0, i) < 0 ? SHORT : READY);
        }
        lines(c, p.reason(0), new RectF(x + .08f * w, y + .715f * h, x + .92f * w, y + .785f * h), .025f * h);
    }
}
