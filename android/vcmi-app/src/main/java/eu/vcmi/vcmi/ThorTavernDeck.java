package eu.vcmi.vcmi;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;

import static eu.vcmi.vcmi.ThorTavernControls.*;
import static eu.vcmi.vcmi.ThorDeckDrawing.*;

/** Tavern presentation state is local; native owns offers, invitations and recruitment. */
final class ThorTavernDeck
{
    private ThorTavernState state = ThorTavernState.EMPTY;
    private final ThorControlGesture gesture = new ThorControlGesture(0);
    private int tab = OFFERS, page, previousTab, previousPage;
    private boolean submitted;
    private float downX, downY;
    private long downTime;

    void cancel() { gesture.cancel(); }
    private void leaveReview()
    {
        if (tab == CONFIRM) { tab = previousTab; page = previousPage; }
    }
    void withdraw() { leaveReview(); cancel(); state = ThorTavernState.EMPTY; submitted = false; }
    void reset() { withdraw(); tab = OFFERS; page = 0; }
    void update(ThorTavernState state)
    {
        leaveReview(); cancel(); submitted = false; this.state = state;
        if ((tab == INVITATIONS && count(state, INVITATIONS) == 0) || (tab == DETAILS && state.selected() < 0))
            tab = OFFERS;
        if (tab == INVITATIONS) page = state.page();
        page = Math.min(page, pages(state, tab) - 1);
    }
    private boolean enabled(int control)
    { return !submitted && ThorTavernControls.enabled(state, tab, page, control); }
    private static int label(int control)
    {
        switch (control)
        {
            case OFFERS: return R.string.thor_tavern_offers;
            case DETAILS: return R.string.thor_tavern_details;
            case INVITATIONS: return R.string.thor_tavern_invite;
            case RUMOR: return R.string.thor_tavern_rumor;
            case PREVIOUS: return R.string.thor_previous;
            case NEXT: return R.string.thor_next;
            case REVIEW:
            case CONFIRM: return R.string.thor_plan_review;
            case BACK: return R.string.thor_tavern_back;
            case RANDOM: return R.string.thor_tavern_random;
            case RECRUIT: return R.string.thor_tavern_recruit;
            case GUILD: return R.string.thor_tavern_guild;
            default: return R.string.thor_market_close;
        }
    }
    private static int reason(int reason)
    {
        final int[] labels = {R.string.thor_tavern_ready, R.string.thor_tavern_not_turn,
                R.string.thor_tavern_gold, R.string.thor_tavern_cap, R.string.thor_tavern_occupied,
                R.string.thor_tavern_no_heroes, R.string.thor_tavern_unavailable};
        return labels[reason];
    }
    private void text(Canvas canvas, Paint paint, String value, float x, float y, float width, float size, int color)
    {
        paint.setStyle(Paint.Style.FILL); paint.setColor(color); paint.setTextAlign(Paint.Align.CENTER);
        canvas.save(); canvas.clipRect(x - width / 2, y - size, x + width / 2, y + size);
        ThorDeckDrawing.drawFittedText(canvas, paint, value, x, y, width, size);
        canvas.restore();
    }
    private String ledger(Context context)
    {
        int left = state.gold() - state.cost();
        return context.getString(left < 0 ? R.string.thor_tavern_short : R.string.thor_tavern_ledger,
                state.gold(), state.cost(), Math.abs(left));
    }

    private String replacement(Context context)
    {
        if (count(state, INVITATIONS) == 0) return "";
        int invited = state.find(state.invited());
        return context.getString(R.string.thor_tavern_replacement,
                invited < 0 ? context.getString(R.string.thor_tavern_random) : state.name(invited));
    }

    private String destination(Context context)
    {
        return state.town().isEmpty() ? context.getString(R.string.thor_tavern_adventure)
                : context.getString(R.string.thor_tavern_destination, state.town());
    }

    private void card(Canvas c, Paint p, Context context, ThorSkin skin, ThorRecruitmentDeck.Artwork art,
                      RectF b, int row, boolean invitation)
    {
        boolean chosen = row >= 0 && state.id(row) == (invitation ? state.invited() : state.selected());
        skin.panel(c, b, chosen ? 0xee534024 : 0xee261e19);
        if (row < 0)
        {
            text(c, p, context.getString(R.string.thor_tavern_empty), b.centerX(), b.centerY(),
                    b.width() * .9f, b.height() * .065f, TEXT);
            return;
        }
        float h = b.height(), w = b.width(), size = Math.min(w * .29f, h * (invitation ? .84f : .30f));
        float x = b.left + w * .025f, y = b.top + (invitation ? (h - size) / 2 : h * .03f);
        boolean portrait = art.draw(c, state.portrait(row), new RectF(x, y, x + size, y + size));
        float start = portrait ? x + size + .02f * w : x;
        float center = (start + b.right) / 2, span = b.right - start - .04f * w;
        skin.rim(c, b, chosen ? GOLD : STONE_LIGHT);
        text(c, p, (chosen ? "✓ " : "") + state.name(row), center, b.top + h * (invitation ? .5f : .092f),
                span, h * (invitation ? .32f : .078f), chosen ? GOLD : TEXT);
        if (invitation) return;
        text(c, p, state.levelClass(row), center, b.top + .19f * h, span, .06f * h, TEXT);
        text(c, p, state.specialty(row), center, b.top + .278f * h, span, .054f * h, GOLD);
        int n = state.stacks(row);
        float step = Math.min(.156f, .625f / Math.max(1, n)) * h;
        for (int i = 0; i < n; ++i)
        {
            float cy = b.top + .35f * h + (i + .5f) * step;
            float icon = Math.min(.86f * step, .18f * w);
            boolean drawn = art.draw(c, state.creature(row, i), new RectF(x, cy - icon/2, x + icon, cy + icon/2));
            float offset = drawn ? icon : 0;
            text(c, p, state.stack(row, i), b.centerX() + offset/2, cy, w * .92f - offset,
                    Math.min(.069f * h, .67f * step), TEXT);
        }
    }

    void draw(Canvas canvas, Paint paint, Context context, String title, ThorPresentationLayout layout,
              ThorSkin skin, ThorRecruitmentDeck.Artwork art, float headerRight)
    {
        float left = layout.margin + layout.bevel * 3, width = layout.right - layout.bevel * 3 - left;
        float top = layout.margin, h = layout.contentHeight, mid = left + width / 2;
        float header = Math.max(1, headerRight - left - layout.bevel);
        int selected = state.find(state.selected());
        String heading = selected < 0 ? title : context.getString(R.string.thor_tavern_hire,
                state.name(selected), destination(context));
        text(canvas, paint, heading, left + header/2, top + .046f*h, header, .032f*h, TEXT);
        if (state == ThorTavernState.EMPTY) return;
        text(canvas, paint, ledger(context), left + header/2, top + .091f*h, header, .026f*h, GOLD);
        text(canvas, paint, submitted ? context.getString(R.string.thor_tavern_pending)
                        : state.reason() != 0 ? context.getString(reason(state.reason())) : replacement(context),
                mid, top + .137f*h, width, .025f*h, state.reason() == 0 ? TEXT : 0xffffb69b);
        for (int control = OFFERS; control <= RANDOM; ++control)
        {
            float[] b = bounds(control, layout, tab);
            if (b == null) continue;
            String name = context.getString(label(control));
            if (control == RANDOM) name += " · " + (page + 1) + "/" + pages(state, tab);
            skin.button(canvas, new RectF(b[0], b[1], b[2], b[3]), name, enabled(control),
                    tab == control || control == RANDOM && state.invited() < 0, 0, false);
        }
        if (tab == OFFERS || tab == INVITATIONS)
        {
            for (int control = ROW_FIRST; control <= ROW_LAST; ++control)
            {
                float[] b = bounds(control, layout, tab);
                int row = row(state, tab, page, control);
                if (b == null || row < 0 && tab == INVITATIONS) continue;
                card(canvas, paint, context, skin, art, new RectF(b[0], b[1], b[2], b[3]), row, tab == INVITATIONS);
            }
            if (tab == OFFERS && selected >= 0)
            {
                text(canvas, paint, state.name(selected) + " · " + state.specialty(selected), mid,
                        top + .753f*h, width, .03f*h, GOLD);
                text(canvas, paint, state.skills(selected), mid, top + .813f*h, width, .028f*h, TEXT);
            }
        }
        else if (tab == CONFIRM && selected >= 0)
        {
            card(canvas, paint, context, skin, art, new RectF(left, top + .19f*h, left + .54f*width, top + .82f*h),
                    selected, false);
            float x = left + .78f*width, span = .41f*width;
            text(canvas, paint, context.getString(R.string.thor_plan_review), x, top + .245f*h, span, .04f*h, GOLD);
            text(canvas, paint, state.name(selected), x, top + .327f*h, span, .038f*h, TEXT);
            text(canvas, paint, destination(context), x, top + .39f*h, span, .027f*h, TEXT);
            text(canvas, paint, ledger(context), x, top + .475f*h, span, .027f*h, GOLD);
            int invited = state.find(state.invited());
            if (invited >= 0)
            {
                float r = Math.min(.09f*h, span/3);
                art.draw(canvas, state.portrait(invited), new RectF(x-r, top+.63f*h-r, x+r, top+.63f*h+r));
            }
            text(canvas, paint, replacement(context), x, top + .77f*h, span, .027f*h, TEXT);
        }
        else
        {
            RectF area = new RectF(left, top + .29f*h, left + width, top + .72f*h);
            skin.panel(canvas, area, 0xee261e19);
            area.inset(.025f*width, .018f*h);
            drawParagraph(canvas, paragraph(pageText(state, tab, page), TEXT, .026f*h, area.width()), area, 0);
            text(canvas, paint, (page + 1) + "/" + pages(state, tab), mid, top + .795f*h, width * .4f, .024f*h, TEXT);
        }
    }
    boolean touch(MotionEvent event, long revision, long session, ThorPresentationLayout layout, boolean currentSession)
    {
        int control = at(event.getX(), event.getY(), layout, tab), action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN)
        {
            downX = event.getX(); downY = event.getY(); downTime = event.getEventTime();
            gesture.begin(ThorContextIds.TAVERN, control, revision, session, event.getPointerId(0),
                    enabled(control) && state.revision == revision && event.getPointerCount() == 1);
            return false;
        }
        if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_POINTER_DOWN
                || action == MotionEvent.ACTION_POINTER_UP || event.getPointerCount() != 1)
        { cancel(); return false; }
        float slop = Math.max(8, layout.bevel * 2);
        if (Math.abs(event.getX() - downX) > slop || Math.abs(event.getY() - downY) > slop || event.getEventTime() - downTime > 700) cancel();
        if (action != MotionEvent.ACTION_UP || !gesture.finish(ThorContextIds.TAVERN, control, event.getPointerCount(),
                event.getPointerId(0), revision, session, enabled(control) && state.revision == revision, currentSession)) return false;
        if (control >= OFFERS && control <= RUMOR)
        { tab = control; page = tab == INVITATIONS ? state.page() : 0; return true; }
        if (control == REVIEW)
        { previousTab = tab; previousPage = page; tab = CONFIRM; return true; }
        if (control == BACK) { leaveReview(); return true; }
        if (tab != INVITATIONS && (control == PREVIOUS || control == NEXT))
        { page += control == PREVIOUS ? -1 : 1; return true; }
        submitted = NativeMethods.submitThorCommand(revision, command(control, tab),
                target(state, tab, page, control));
        return submitted;
    }
    String description(Context context)
    {
        StringBuilder result = new StringBuilder(context.getString(label(tab))).append(". ")
                .append(ledger(context)).append(". ").append(destination(context)).append(". ")
                .append(replacement(context)).append(". ")
                .append(context.getString(reason(state.reason())));
        int selected = state.find(state.selected());
        if (selected >= 0)
        {
            result.append(". ").append(state.name(selected)).append(". ").append(state.details(selected));
            for (int i = 0; i < state.stacks(selected); ++i) result.append(". ").append(state.stack(selected, i));
        }
        if (tab == DETAILS || tab == RUMOR)
            result.append(". ").append(pageText(state, tab, page));
        else
            for (int c = ROW_FIRST; c <= ROW_LAST; ++c)
            {
                int row = row(state, tab, page, c);
                if (row >= 0) result.append(". ").append(state.name(row));
            }
        return result.toString();
    }
}
