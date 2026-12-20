package eu.vcmi.vcmi;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;

import static eu.vcmi.vcmi.ThorMarketControls.*;
import static eu.vcmi.vcmi.ThorDeckDrawing.*;

/** The slider previews batches locally. Only the current native quote can be reviewed and traded. */
final class ThorMarketDeck
{
    private final ThorMarketGesture gesture = new ThorMarketGesture();
    private ThorMarketState state = ThorMarketState.EMPTY;
    private boolean submitted, reviewing;
    private int preview;

    void cancel() { gesture.cancel(); reviewing = false; }
    void reset() { update(ThorMarketState.EMPTY); }
    void update(ThorMarketState next)
    {
        cancel();
        submitted = false;
        state = next;
    }

    private boolean enabled(int control)
    {
        return !submitted && available(control, state, reviewing);
    }

    private String label(Context context, int control)
    {
        switch (control)
        {
            case LESS_TEN: return "−10";
            case LESS: return "−1";
            case MORE: return "+1";
            case MORE_TEN: return "+10";
            case MAX: return context.getString(R.string.thor_market_max);
            case REVIEW: return context.getString(reviewing ? R.string.thor_recruitment_back : R.string.thor_plan_review);
            case TRADE: return context.getString(R.string.thor_market_trade);
            case RESET: return context.getString(R.string.thor_market_reset);
            case MODES: return context.getString(R.string.thor_market_modes);
            default: return context.getString(R.string.thor_market_close);
        }
    }

    private static void text(Canvas canvas, Paint paint, String label, float x, float y, float width, float size, int color)
    {
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(color);
        drawFittedText(canvas, paint, label, x, y, width, size);
    }

    private void card(Canvas c, Paint p, ThorSkin skin, ThorRecruitmentDeck.Artwork art,
                      RectF box, int row, boolean selected, boolean enabled)
    {
        skin.panel(c, box, selected ? 0x805e3306 : enabled ? 0x90190100 : 0xdf252322);
        if (selected) skin.rim(c, box, 0xffffe851);
        float w = box.width(), h = box.height(), r = Math.min(w * .145f, h * .33f);
        float x = box.left + w * .18f, y = box.centerY();
        boolean icon = art.draw(c, ThorVisualAssetKey.forResource(state.id(row)), new RectF(x-r, y-r, x+r, y+r));
        x = box.centerX() + (icon ? w * .16f : 0);
        float room = w * (icon ? .62f : .94f);
        text(c, p, (selected ? "✓ " : "") + state.name(row), x, y - h * .19f, room, h * .29f,
                selected ? 0xffffe851 : enabled ? TEXT : MUTED_TEXT);
        text(c, p, Integer.toString(state.balance(row)), x, y + h * .19f, room, h * .32f, TEXT);
    }

    void draw(Canvas c, Paint p, Context context, String title, ThorPresentationLayout layout,
              ThorSkin skin, ThorRecruitmentDeck.Artwork art, float headerRight)
    {
        if (!layout.hasContent()) return;
        float left = layout.margin + layout.bevel * 3, top = layout.margin;
        float w = layout.right - layout.bevel * 3 - left, h = layout.contentHeight, mid = left + w / 2;
        int batches = gesture.sliding() ? preview : state.amount();
        text(c, p, reviewing ? context.getString(R.string.thor_market_review) : title,
                (left + headerRight)/2, top + h*.035f, headerRight-left-layout.bevel, h*.039f, TEXT);
        for (int side = 0; side < 2; side++)
        {
            boolean give = side == 0;
            int resource = give ? state.selling() : state.buying();
            String heading = context.getString(give ? R.string.thor_market_give : R.string.thor_market_get);
            float y = top + h * (give ? .078f : .328f);
            text(c, p, heading, give ? left + w*.29f : mid, y, w*.54f, h*.03f, TEXT);
            for (int row = 0; row < state.count(); row++)
            {
                boolean selected = state.id(row) == resource;
                int control = (give ? SELL_FIRST : BUY_FIRST) + row;
                float[] b = bounds(control, layout, state.count());
                if (!reviewing)
                    card(c, p, skin, art, new RectF(b[0], b[1], b[2], b[3]), row, selected, enabled(control));
                if (!selected) continue;
                long change = state.change(row, batches);
                String amount = state.name(row) + (change == 0 ? "" : "  " + (give ? "−" : "+") + Math.abs(change));
                String balance = change == 0 ? Integer.toString(state.balance(row))
                        : state.balance(row) + " → " + (state.balance(row) + change);
                if (reviewing)
                {
                    RectF panel = new RectF(left, y + h*.025f, left+w, y + h*.225f);
                    skin.panel(c, panel, 0x90190100);
                    float r = Math.min(w*.09f, h*.08f), x = left+w*.14f;
                    art.draw(c, ThorVisualAssetKey.forResource(resource),
                            new RectF(x-r, panel.centerY()-r, x+r, panel.centerY()+r));
                    text(c, p, amount, left+w*.62f, panel.centerY()-h*.045f, w*.71f, h*.051f, TEXT);
                    text(c, p, balance, left+w*.62f, panel.centerY()+h*.045f, w*.71f, h*.046f, GOLD);
                }
                else
                {
                    text(c, p, amount, left+w*(give ? .245f : .755f), top+h*.577f, w*.48f, h*.03f, TEXT);
                    text(c, p, balance, left+w*(give ? .245f : .755f), top+h*.611f, w*.48f, h*.03f, 0xffffe851);
                }
            }
        }
        String status = state.status() == 1 ? context.getString(R.string.thor_market_pending)
                : state.status() == 2 ? context.getString(R.string.thor_market_rejected)
                : state.status() == 3 ? context.getString(R.string.thor_market_completed)
                : state.bid() <= 0 || state.offer() <= 0 ? context.getString(R.string.thor_market_select)
                : context.getString(R.string.thor_market_rate, state.bid(), state.offer())
                    + (state.maximum() == 0 ? " • " + context.getString(R.string.thor_market_unavailable) : "");
        text(c, p, status, mid, top+h*(reviewing ? .59f : .648f), w, h*(reviewing ? .04f : .029f), TEXT);
        for (int control = LESS_TEN; control <= MODES; control++)
        {
            float[] b = bounds(control, layout, state.count());
            RectF box = new RectF(b[0], b[1], b[2], b[3]);
            if (control != SLIDER)
            {
                skin.button(c, box, label(context, control), enabled(control), control == TRADE && enabled(control), 0, false);
                continue;
            }
            skin.panel(c, box, 0xb0201409);
            text(c, p, context.getString(R.string.thor_market_quantity, batches, state.maximum()),
                    mid, box.top + box.height()*.28f, w*.95f, h*.028f, TEXT);
            float y = box.top + box.height()*.69f;
            float fraction = state.maximum() > 0 ? (float) batches / state.maximum() : 0;
            p.setColor(STONE_LIGHT);
            c.drawRect(left+w*.05f, y-h*.005f, left+w*.95f, y+h*.005f, p);
            p.setColor(enabled(SLIDER) ? GOLD : MUTED_TEXT);
            float x = left+w*(.05f + .9f*fraction);
            c.drawRect(left+w*.05f, y-h*.005f, x, y+h*.005f, p);
            c.drawCircle(x, y, h*.018f, p);
        }
    }

    boolean touch(MotionEvent event, long revision, long session, ThorPresentationLayout layout, boolean current)
    {
        int action = event.getActionMasked();
        if (!current || revision != state.revision || event.getPointerCount() != 1
                || action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_POINTER_DOWN
                || action == MotionEvent.ACTION_POINTER_UP)
        {
            cancel();
            return false;
        }
        float x = event.getX(), y = event.getY(), slop = Math.max(8, layout.bevel * 2);
        int control = at(x, y, layout, state.count());
        if (action == MotionEvent.ACTION_DOWN)
            gesture.begin(control, revision, session, event.getPointerId(0), enabled(control), x, y, event.getEventTime());
        if (gesture.sliding())
        {
            if (control != SLIDER) { gesture.cancel(); return false; }
            preview = sliderAmount(x, bounds(SLIDER, layout, state.count()), state.maximum());
        }
        else gesture.move(x, y, event.getEventTime(), slop);
        if (action != MotionEvent.ACTION_UP || !gesture.finish(control, revision, session, 1, event.getPointerId(0),
                enabled(control), current, x, y, event.getEventTime(), slop)) return false;
        if (control == REVIEW)
        {
            reviewing = !reviewing;
            return true;
        }
        int command = control == SLIDER ? ThorExtendedCommands.MARKET_AMOUNT : command(control);
        int target = control == SLIDER ? preview : target(control, state);
        if (!state.allows(command, target) || (control == SLIDER && target == state.amount())) return false;
        submitted = NativeMethods.submitThorCommand(revision, command, target);
        return submitted;
    }

    String description(Context context)
    {
        String result = context.getString(R.string.thor_market_quantity, state.amount(), state.maximum());
        for (int i = 0; i < state.count(); i++)
            if (state.id(i) == state.selling() || state.id(i) == state.buying())
                result += ". " + context.getString(state.id(i) == state.selling() ? R.string.thor_market_give
                        : R.string.thor_market_get) + " " + state.name(i) + " " + Math.abs(state.change(i, state.amount()));
        return result;
    }
}
