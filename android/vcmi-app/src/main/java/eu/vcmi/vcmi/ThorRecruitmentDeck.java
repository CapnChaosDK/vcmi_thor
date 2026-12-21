package eu.vcmi.vcmi;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import static eu.vcmi.vcmi.ThorDeckDrawing.*;

/** Recruitment cards and review share geometry with the presentation hit tests. */
final class ThorRecruitmentDeck
{
    interface Artwork { boolean draw(Canvas canvas, long key, RectF area); }

    private final Context context;
    private final Artwork art;
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final int WARN = 0xffffb69b;
    private static final int READY = 0xffc4edab;

    ThorRecruitmentDeck(Context context, Artwork art)
    {
        this.context = context;
        this.art = art;
        brush.setTextAlign(Paint.Align.CENTER);
    }

    static RectF box(RectF f, float x, float y, float w, float h)
    {
        float left = f.left + f.width() * x, top = f.top + f.height() * y;
        return new RectF(left, top, left + w * f.width(), top + h * f.height());
    }

    static RectF card(RectF f, int size, int count, int position, boolean review)
    {
        float[] bounds = ThorRecruitmentState.cardBounds(size, count, position, review);
        return box(f, bounds[0], bounds[1], bounds[2], bounds[3]);
    }

    static RectF slider(RectF f)
    {
        return box(f, .055f, .656f, .89f, .062f);
    }

    private void label(Canvas c, RectF b, String value, int color)
    {
        brush.setColor(color);
        brush.setStyle(Paint.Style.FILL);
        drawFittedText(c, brush, value, b.centerX(), b.centerY(), b.width() * .96f, b.height() * .81f);
    }

    private void card(Canvas c, ThorSkin skin, RectF b, ThorRecruitmentState.Row row, boolean review)
    {
        boolean blocked = !row.armyAvailable || row.maximum == 0;
        skin.panel(c, b, row.selected ? 0xb568390e : 0xd21d1109);
        if (!row.selected)
            skin.rim(c, b, STONE_LIGHT);
        RectF portrait = box(b, .015f, .06f, .215f, .88f);
        if (!art.draw(c, row.visualAssetKey, portrait))
            label(c, box(b, .015f, .26f, .215f, .48f), row.name.substring(0, row.name.offsetByCodePoints(0, 1)), GOLD);
        // Cap typography on a single oversized card without shrinking the army or ledger.
        RectF text = new RectF(b);
        text.inset(0, Math.max(0, (b.height() - b.width() * .4f) / 2));
        String name = (row.selected ? "◆ " : "") + row.name;
        if (row.variantCount > 1)
            name += "  " + (row.variantIndex + 1) + "/" + row.variantCount;
        label(c, box(text, .24f, .02f, .75f, .33f), name, row.selected ? GOLD : TEXT);
        String status = context.getString(R.string.thor_plan_stock, row.selectedAmount, row.available);
        if (!row.armyAvailable)
            status = "× " + row.selectedAmount + " · " + context.getString(R.string.thor_recruitment_no_army_space);
        else if (row.available == 0)
            status = context.getString(R.string.thor_plan_sold);
        else if (row.maximum == 0)
            status = context.getString(R.string.thor_plan_short);
        label(c, box(text, .24f, .36f, .75f, .3f), status, blocked ? WARN : row.selectedAmount > 0 ? READY : TEXT);
        String cost = row.selectedAmount > 0 ? row.selectedCost : row.unitCost;
        String price = context.getString(row.selectedAmount > 0 ? R.string.thor_plan_stack : R.string.thor_plan_each,
                cost.isEmpty() ? "0" : cost);
        if (row.destination == 7 || row.destination == 8)
            price = context.getString(row.destination == 7 ? R.string.thor_plan_machine : R.string.thor_plan_merge) + " · " + price;
        if (review && !row.armyAvailable && row.selectedAmount > 0)
            price = context.getString(R.string.thor_plan_skip);
        label(c, box(text, .24f, .67f, .75f, .3f), price, GOLD);
    }

    void draw(Canvas c, ThorSkin skin, RectF f, ThorRecruitmentState state, int page,
              boolean review, ThorRecruitmentState.Row selected, int drag)
    {
        int size = ThorRecruitmentState.pageSize(f.width(), f.height());
        int cardPage = Math.min(page, state.pages(size, false) - 1);
        int count = state.rows.length - cardPage * size;
        for (int i = 0; i < size; ++i)
        {
            int index = state.rowIndexOnPage(cardPage, i, size);
            if (index >= 0)
                card(c, skin, card(f, size, count, i, review), state.rows[index], review);
        }
        float summaryTop = .155f + ThorRecruitmentState.cardAreaHeight(size, count, review) - .002f;
        if (state.rows.length == 0)
            label(c, box(f, .06f, .22f, .88f, .04f), context.getString(R.string.thor_recruitment_empty), PARCHMENT_DARK);
        int pages = state.pages(size, review);
        String summary = (review ? "" : context.getString(R.string.thor_plan_army) + "   ·   ")
                + (pages > 1 ? context.getString(R.string.thor_recruitment_page, page + 1, pages) + "   ·   " : "")
                + context.getString(R.string.thor_recruitment_total) + " "
                + (state.totalCost.isEmpty() ? "0" : state.totalCost);
        if (state.skipped() > 0)
            summary += "   ·   " + context.getString(R.string.thor_plan_skipped, state.skipped());
        label(c, box(f, .045f, summaryTop, .91f, .033f), summary, PARCHMENT_DARK);
        if (review)
        {
            ledger(c, skin, f, state, page, summaryTop + .035f);
            return;
        }
        if (state.labels.length >= 7)
            army(c, skin, f, state);
        RectF track = slider(f);
        skin.panel(c, track, 0xd21d1109);
        if (selected == null)
        {
            label(c, track, context.getString(R.string.thor_plan_choose), TEXT);
            return;
        }
        int amount = drag >= 0 ? drag : selected.selectedAmount;
        float progress = selected.maximum == 0 ? 0 : (float) amount / selected.maximum;
        // Keep the full track touchable while reserving a separate rail below both labels.
        RectF rail = box(track, 0, .75f, 1, .12f);
        brush.setColor(STONE_LIGHT);
        c.drawRect(rail, brush);
        brush.setColor(GOLD);
        c.drawRect(box(rail, 0, 0, progress, 1), brush);
        c.drawCircle(rail.left + rail.width() * progress, rail.centerY(), track.height() * .15f, brush);
        label(c, box(track, .02f, .02f, .54f, .61f), selected.name + "   " + amount + " / " + selected.maximum, TEXT);
        label(c, box(track, .58f, .02f, .4f, .61f), context.getString(R.string.thor_plan_each,
                selected.unitCost.isEmpty() ? "0" : selected.unitCost), GOLD);
    }

    private void army(Canvas c, ThorSkin skin, RectF f, ThorRecruitmentState state)
    {
        for (int i = 0; i < 7; ++i)
        {
            RectF b = box(f, .045f + .131f * i, .56f, .123f, .09f);
            int id = state.preview[2 * i], count = state.preview[2 * i + 1];
            ThorRecruitmentState.Row incoming = state.incoming(i);
            skin.panel(c, b, incoming != null ? 0xb5554612 : 0xd21d1109);
            if (incoming == null)
                skin.rim(c, b, STONE_LIGHT);
            if (id < 0 && incoming == null)
            {
                label(c, box(b, 0, .3f, 1, .4f), "—", STONE_LIGHT);
                continue;
            }
            String name = id < 0 ? incoming.name : state.labels[i];
            long key = id < 0 ? incoming.visualAssetKey : ThorVisualAssetKey.forCreature(id);
            if (!art.draw(c, key, box(b, .17f, .03f, .66f, .64f)))
                label(c, box(b, 0, .12f, 1, .42f), name, TEXT);
            String quantity = count > 0 ? Integer.toString(count) : "";
            if (incoming != null)
                quantity += "+" + incoming.selectedAmount;
            label(c, box(b, 0, .68f, 1, .3f), quantity, incoming == null ? TEXT : READY);
        }
    }

    private void ledger(Canvas c, ThorSkin skin, RectF f, ThorRecruitmentState state, int page, float top)
    {
        RectF b = box(f, .045f, top, .91f, .805f - top);
        skin.panel(c, b, 0xd21d1109);
        if (state.labels.length <= 7)
        {
            label(c, box(b, 0, .3f, 1, .2f), context.getString(R.string.thor_plan_upper), TEXT);
            return;
        }
        int[] headings = {R.string.thor_plan_resource, R.string.thor_plan_have, R.string.thor_plan_cost,
                R.string.thor_plan_spend, R.string.thor_plan_left};
        for (int i = 0; i < headings.length; ++i)
            label(c, box(b, i * .2f, 0, .2f, .11f), context.getString(headings[i]), GOLD);
        int first = Math.min(page, (state.labels.length - 8) / 8) * 8;
        for (int i = 0; i < 8 && first + i + 7 < state.labels.length; ++i)
        {
            int k = 14 + (first + i) * 4;
            int have = state.preview[k + 1], plan = state.preview[k + 2], spend = state.preview[k + 3];
            float y = .11f + i * .11f;
            art.draw(c, ThorVisualAssetKey.forResource(state.preview[k]), box(b, .005f, y, .04f, .1f));
            label(c, box(b, .045f, y, .155f, .11f), state.labels[first + i + 7], TEXT);
            label(c, box(b, .2f, y, .2f, .11f), Integer.toString(have), TEXT);
            String planned = have < plan ? plan + " (−" + (plan - have) + ")" : Integer.toString(plan);
            label(c, box(b, .4f, y, .2f, .11f), planned, have < plan ? WARN : TEXT);
            label(c, box(b, .6f, y, .2f, .11f), Integer.toString(spend), GOLD);
            label(c, box(b, .8f, y, .2f, .11f), Integer.toString(have - spend), have < spend ? WARN : READY);
        }
    }
}
