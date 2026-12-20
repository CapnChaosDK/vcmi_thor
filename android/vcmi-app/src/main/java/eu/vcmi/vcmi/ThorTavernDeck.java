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
        int n = state.stacks(row);
        float h = b.height(), w = b.width();
        float split = n <= 2 ? .54f : n <= 4 ? .43f : .32f;
        float size = Math.min(w * .40f, h * (invitation ? .84f : split - .06f));
        float x = b.left + w * .035f, y = b.top + ((invitation ? 1 : split) * h - size) / 2;
        boolean portrait = art.draw(c, state.portrait(row), new RectF(x, y, x + size, y + size));
        float start = portrait ? x + size + .02f * w : x;
        float center = (start + b.right) / 2, span = b.right - start - .04f * w;
        skin.rim(c, b, chosen ? GOLD : STONE_LIGHT);
        float head = split * h;
        text(c, p, (chosen ? "✓ " : "") + state.name(row), center, b.top + (invitation ? .5f*h : .23f*head),
                span, invitation ? .32f*h : Math.min(.25f*head, .096f*h), chosen ? GOLD : TEXT);
        if (invitation) return;
        text(c, p, state.levelClass(row), center, b.top + .51f*head, span, Math.min(.19f*head, .076f*h), TEXT);
        text(c, p, state.specialty(row), center, b.top + .77f*head, span, Math.min(.17f*head, .068f*h), GOLD);
        float step = (h - head - .04f*h) / Math.max(1, n);
        for (int i = 0; i < n; ++i)
        {
            float cy = b.top + head + (i + .5f) * step;
            float icon = Math.min(.9f * step, .29f * w);
            boolean drawn = art.draw(c, state.creature(row, i), new RectF(x, cy - icon/2, x + icon, cy + icon/2));
            float offset = drawn ? icon : 0;
            text(c, p, state.stack(row, i), b.centerX() + offset/2, cy, w * .90f - offset,
                    Math.min(.09f * h, .67f * step), TEXT);
        }
    }

    private void profile(Canvas c, Paint p, Context context, ThorSkin skin, ThorRecruitmentDeck.Artwork art,
                         RectF box, int row)
    {
        float w = box.width(), h = box.height();
        skin.panel(c, box, 0xee261e19);
        RectF description = new RectF(box.left + .04f*w, box.top + .025f*h, box.right - .04f*w, box.top + .24f*h);
        drawParagraph(c, paragraph(state.description(row), TEXT, .071f*h, description.width()), description, 0);
        text(c, p, context.getString(R.string.thor_tavern_specialty, state.specialty(row)),
                box.centerX(), box.top + .29f*h, .92f*w, .071f*h, GOLD);
        text(c, p, context.getString(R.string.thor_tavern_skills),
                box.centerX(), box.top + .41f*h, .92f*w, .073f*h, GOLD);
        int first = page * PAGE_SIZE, count = Math.min(PAGE_SIZE, state.skillCount(row) - first);
        float step = .50f*h / Math.max(1, count);
        for (int i = 0; i < count; ++i)
        {
            float cy = box.top + .47f*h + step*(i + .5f), size = Math.min(.85f*step, .17f*w);
            float x = box.left + .04f*w;
            boolean icon = art.draw(c, state.skillIcon(row, first + i), new RectF(x, cy-size/2, x+size, cy+size/2));
            float offset = icon ? size : 0;
            text(c, p, state.skill(row, first + i), box.centerX() + offset/2, cy, .9f*w - offset, .068f*h, TEXT);
        }
    }

    private void payment(Canvas c, Paint p, Context context, ThorSkin skin, ThorRecruitmentDeck.Artwork art, RectF b)
    {
        skin.panel(c, b, 0xee261e19);
        float w = b.width(), h = b.height();
        text(c, p, destination(context), b.centerX(), b.top + .10f*h, .92f*w, .063f*h, GOLD);
        int[] labels = {R.string.thor_tavern_balance, R.string.thor_tavern_price, R.string.thor_tavern_after};
        int[] values = {state.gold(), -state.cost(), state.gold() - state.cost()};
        boolean replacement = count(state, INVITATIONS) > 0;
        for (int i = 0; i < 3; ++i)
        {
            float y = b.top + h * (.29f + i * (replacement ? .15f : .24f));
            int color = i == 2 ? GOLD : TEXT;
            text(c, p, context.getString(labels[i]), b.left + .32f*w, y, .56f*w, .061f*h, color);
            text(c, p, Integer.toString(values[i]), b.left + .80f*w, y, .32f*w, .076f*h, color);
        }
        if (!replacement) return;
        int invited = state.find(state.invited());
        float size = Math.min(.22f*h, .25f*w), x = b.left + .04f*w, y = b.top + .81f*h;
        boolean icon = invited >= 0 && art.draw(c, state.portrait(invited), new RectF(x, y-size/2, x+size, y+size/2));
        float offset = icon ? size : 0;
        text(c, p, replacement(context), b.centerX() + offset/2, y, .90f*w - offset, .06f*h, TEXT);
    }

    void draw(Canvas canvas, Paint paint, Context context, String title, ThorPresentationLayout layout,
              ThorSkin skin, ThorRecruitmentDeck.Artwork art, float headerRight)
    {
        float left = layout.margin + layout.bevel * 3, width = layout.right - layout.bevel * 3 - left;
        float top = layout.margin, h = layout.contentHeight, mid = left + width / 2;
        float header = Math.max(1, headerRight - left - layout.bevel);
        int selected = state.find(state.selected());
        String heading = tab == CONFIRM ? context.getString(R.string.thor_plan_review) : selected < 0 ? title : context.getString(R.string.thor_tavern_hire,
                state.name(selected), destination(context));
        text(canvas, paint, heading, left + header/2, top + .046f*h, header, .032f*h, TEXT);
        if (state == ThorTavernState.EMPTY) return;
        if (tab != CONFIRM)
            text(canvas, paint, ledger(context), left + header/2, top + .091f*h, header, .026f*h, GOLD);
        text(canvas, paint, submitted ? context.getString(R.string.thor_tavern_pending)
                        : state.reason() != 0 ? context.getString(reason(state.reason())) : tab == CONFIRM ? "" : replacement(context),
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
            payment(canvas, paint, context, skin, art,
                    new RectF(left + .56f*width, top + .19f*h, left + width, top + .82f*h));
        }
        else if (tab == DETAILS && selected >= 0 && page < skillPages(state))
        {
            card(canvas, paint, context, skin, art, new RectF(left, top + .29f*h, left + .49f*width, top + .72f*h),
                    selected, false);
            profile(canvas, paint, context, skin, art,
                    new RectF(left + .51f*width, top + .29f*h, left + width, top + .72f*h), selected);
            text(canvas, paint, (page + 1) + "/" + pages(state, tab), mid, top + .795f*h, width * .4f, .024f*h, TEXT);
        }
        else
        {
            RectF area = new RectF(left, top + .29f*h, left + width, top + .72f*h);
            skin.panel(canvas, area, 0xee261e19);
            area.inset(.025f*width, .018f*h);
            drawParagraph(canvas, paragraph(pageText(state, tab, tab == DETAILS ? page - skillPages(state) : page), TEXT, .026f*h, area.width()), area, 0);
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
        if (tab == RUMOR)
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
