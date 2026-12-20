package eu.vcmi.vcmi;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.StaticLayout;
import android.view.MotionEvent;

/** Graphical Blacksmith and Mage Guild decks for the current native service. */
final class ThorTownServiceDeck
{
    private final ThorTownServiceJourney journey = new ThorTownServiceJourney();
    private float downX, downY;
    private long downTime;
    private boolean submissionFailed, suppressRepeatTouch;
    private RectF lastPurchaseBounds;

    void cancel() { journey.cancel(); submissionFailed = false; }
    void withdraw() { journey.withdraw(); submissionFailed = false; }
    void reset() { journey.reset(); submissionFailed = false; }
    void update(ThorTownServiceState state) { journey.update(state); submissionFailed = false; }

    private static RectF content(ThorPresentationLayout layout)
    {
        return new RectF(layout.margin + layout.bevel * 3, layout.margin,
                layout.right - layout.bevel * 3, layout.margin + layout.contentHeight);
    }

    private static RectF region(RectF box, float x, float y, float width, float height)
    {
        return new RectF(box.left + x * box.width(), box.top + y * box.height(),
                box.left + (x + width) * box.width(), box.top + (y + height) * box.height());
    }

    static float[] bounds(int control, ThorPresentationLayout layout)
    {
        float x, y, width, height;
        if (control >= ThorTownServiceJourney.LEVEL_FIRST && control <= ThorTownServiceJourney.LEVEL_LAST)
        {
            x = (control - ThorTownServiceJourney.LEVEL_FIRST) / 6f;
            y = .12f; width = .157f; height = .095f;
        }
        else if (control >= ThorTownServiceJourney.ROW_FIRST && control <= ThorTownServiceJourney.ROW_LAST)
        {
            int index = control - ThorTownServiceJourney.ROW_FIRST;
            x = index % 2 * .51f; y = .24f + index / 2 * .22f;
            width = .49f; height = .20f;
        }
        else if (control == ThorTownServiceJourney.PREVIOUS || control == ThorTownServiceJourney.NEXT)
        {
            x = control == ThorTownServiceJourney.PREVIOUS ? 0 : .75f;
            y = .735f; width = .25f; height = .095f;
        }
        else
        {
            x = (control - ThorTownServiceJourney.ACT) * .34f;
            y = .86f; width = .32f; height = .105f;
        }
        float left = layout.margin + layout.bevel * 3, room = layout.right - layout.bevel * 3 - left;
        return new float[]{left + x * room, layout.margin + y * layout.contentHeight,
                left + (x + width) * room, layout.margin + (y + height) * layout.contentHeight};
    }

    private static RectF controlBox(int control, ThorPresentationLayout layout)
    {
        float[] bounds = bounds(control, layout);
        return new RectF(bounds[0], bounds[1], bounds[2], bounds[3]);
    }

    private boolean visible(int control)
    {
        boolean blacksmith = journey.state.kind() == ThorTownServiceState.BLACKSMITH;
        if (control >= ThorTownServiceJourney.ROW_FIRST) return journey.row(control) >= 0;
        if (control >= ThorTownServiceJourney.LEVEL_FIRST) return !blacksmith && journey.selected < 0;
        switch (control)
        {
            case ThorTownServiceJourney.PREVIOUS:
            case ThorTownServiceJourney.NEXT: return !blacksmith && pageCount() > 1;
            case ThorTownServiceJourney.ACT: return blacksmith || journey.selected >= 0;
            case ThorTownServiceJourney.LIST: return blacksmith ? journey.reviewing : journey.selected >= 0;
            case ThorTownServiceJourney.CLOSE: return true;
            default: return false;
        }
    }

    private int at(float x, float y, ThorPresentationLayout layout)
    {
        for (int control = ThorTownServiceJourney.PREVIOUS; control <= ThorTownServiceJourney.CLOSE; ++control)
            if (visible(control) && controlBox(control, layout).contains(x, y)) return control;
        for (int control = ThorTownServiceJourney.LEVEL_FIRST; control <= ThorTownServiceJourney.LEVEL_LAST; ++control)
            if (visible(control) && controlBox(control, layout).contains(x, y)) return control;
        for (int control = ThorTownServiceJourney.ROW_FIRST; control <= ThorTownServiceJourney.ROW_LAST; ++control)
            if (visible(control) && controlBox(control, layout).contains(x, y)) return control;
        return 0;
    }

    boolean suppressPurchaseRepeat(MotionEvent event, String context)
    {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN && lastPurchaseBounds != null)
            suppressRepeatTouch = journey.suppressPurchaseRepeat(event.getEventTime(),
                    lastPurchaseBounds.contains(event.getX(), event.getY()),
                    ThorContextIds.TOWN_WINDOW.equals(context) || ThorContextIds.DIALOG_CONFIRMATION.equals(context));
        boolean suppressed = suppressRepeatTouch;
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) suppressRepeatTouch = false;
        return suppressed;
    }

    private int label(int control)
    {
        boolean blacksmith = journey.state.kind() == ThorTownServiceState.BLACKSMITH;
        switch (control)
        {
            case ThorTownServiceJourney.PREVIOUS: return R.string.thor_previous;
            case ThorTownServiceJourney.NEXT: return R.string.thor_next;
            case ThorTownServiceJourney.ACT: return blacksmith
                    ? (journey.reviewing ? R.string.thor_tavern_back : R.string.thor_plan_review)
                    : R.string.thor_service_research;
            case ThorTownServiceJourney.LIST: return blacksmith ? R.string.thor_service_buy : R.string.thor_service_spells;
            default: return R.string.thor_market_close;
        }
    }

    private int pageCount()
    {
        return journey.selected >= 0 || journey.count() == 0 ? journey.textPages() : journey.pages();
    }

    private static void text(Canvas canvas, Paint paint, String value, RectF box, float size, int color)
    {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        paint.setTextAlign(Paint.Align.CENTER);
        ThorDeckDrawing.drawFittedText(canvas, paint, value, box.centerX(), box.centerY(), box.width(), size);
    }

    private static boolean artwork(Canvas canvas, Paint paint, ThorVisualAssetCache<Bitmap> assets, long key, RectF box)
    {
        Bitmap bitmap = assets.get(key);
        if (bitmap == null || bitmap.isRecycled()) return false;
        float scale = Math.min(box.width() / bitmap.getWidth(), box.height() / bitmap.getHeight());
        float halfWidth = bitmap.getWidth() * scale / 2, halfHeight = bitmap.getHeight() * scale / 2;
        paint.setColor(ThorDeckDrawing.TEXT);
        canvas.drawBitmap(bitmap, null, new RectF(box.centerX() - halfWidth, box.centerY() - halfHeight,
                box.centerX() + halfWidth, box.centerY() + halfHeight), paint);
        return true;
    }

    private void card(Canvas canvas, Paint paint, ThorSkin skin, ThorVisualAssetCache<Bitmap> assets,
                      RectF card, long key, String name, String detail, boolean highlighted, float size)
    {
        skin.panel(canvas, card, highlighted ? 0xb0583a12 : 0xcf251d12);
        if (highlighted) skin.rim(canvas, card, ThorDeckDrawing.GOLD);
        boolean hasArt = artwork(canvas, paint, assets, key, region(card, .12f, .05f, .76f, .60f));
        text(canvas, paint, name, region(card, .055f, hasArt ? .65f : .23f, .89f, .18f), size, ThorDeckDrawing.TEXT);
        text(canvas, paint, detail, region(card, .055f, hasArt ? .84f : .53f, .89f, .14f), size * .82f, ThorDeckDrawing.MUTED_TEXT);
    }

    private String ledger(Context context)
    {
        int gold = journey.state.gold(), cost = journey.state.cost();
        if (journey.state.actionable(0))
            return context.getString(R.string.thor_tavern_ledger, gold, cost, gold - cost);
        return gold < cost && !journey.state.alreadyOwned()
                ? context.getString(R.string.thor_tavern_short, gold, cost, cost - gold)
                : context.getString(R.string.thor_tavern_cost, cost, gold);
    }

    private String blacksmithStatus(Context context)
    {
        ThorTownServiceState state = journey.state;
        if (state.alreadyOwned()) return context.getString(R.string.thor_service_machine_owned);
        if (!state.actionable(0))
            return context.getString(state.gold() < state.cost()
                    ? R.string.thor_service_gold_short : R.string.thor_service_purchase_unavailable);
        if (journey.reviewing && !state.replacementName().isEmpty())
            return context.getString(R.string.thor_service_blacksmith_hint);
        return context.getString(R.string.thor_service_purchase_available);
    }

    private void blacksmith(Canvas canvas, Paint paint, Context context, RectF box,
                            ThorSkin skin, ThorVisualAssetCache<Bitmap> assets, float size)
    {
        ThorTownServiceState state = journey.state;
        String visitor = context.getString(R.string.thor_tavern_destination, state.summary());
        RectF visitorBox = region(box, .19f, .10f, .62f, .085f);
        if (artwork(canvas, paint, assets, state.visitorArt(), region(visitorBox, .01f, 0, .18f, 1)))
            visitorBox.left += visitorBox.width() * .19f;
        text(canvas, paint, visitor, visitorBox, size, ThorDeckDrawing.TEXT);

        boolean replacing = !state.replacementName().isEmpty();
        card(canvas, paint, skin, assets, region(box, replacing ? 0 : .17f, .205f, replacing ? .49f : .66f, .305f),
                state.rowArt(0), state.name(0), context.getString(R.string.thor_service_offered_machine), true, size);
        if (replacing)
            card(canvas, paint, skin, assets, region(box, .51f, .205f, .49f, .305f),
                    state.replacementArt(), state.replacementName(), context.getString(R.string.thor_service_replaced_machine),
                    false, size);
        RectF goldBox = region(box, 0, .55f, 1, .10f);
        skin.panel(canvas, goldBox, 0xd4251d12);
        boolean goldIcon = artwork(canvas, paint, assets, ThorTownServiceState.GOLD_ART, region(goldBox, .02f, .18f, .10f, .64f));
        text(canvas, paint, ledger(context), region(goldBox, goldIcon ? .13f : .03f, 0, goldIcon ? .84f : .94f, 1),
                size, ThorDeckDrawing.TEXT);
    }

    private void guild(Canvas canvas, Paint paint, Context context, ThorPresentationLayout layout, RectF box,
                       ThorSkin skin, ThorVisualAssetCache<Bitmap> assets, float size)
    {
        ThorTownServiceState state = journey.state;
        int selected = journey.selectedRow();
        if (selected >= 0)
        {
            RectF heading = region(box, 0, .107f, 1, .158f);
            skin.panel(canvas, heading, 0xb0583a12);
            boolean hasArt = artwork(canvas, paint, assets, state.rowArt(selected), region(heading, .035f, .095f, .25f, .81f));
            float textLeft = hasArt ? .30f : .045f;
            text(canvas, paint, state.name(selected), region(heading, textLeft, .16f, .95f - textLeft, .38f),
                    size, ThorDeckDrawing.TEXT);
            text(canvas, paint, context.getString(R.string.thor_service_level, state.level(selected)),
                    region(heading, textLeft, .59f, .95f - textLeft, .29f), size * .82f, ThorDeckDrawing.MUTED_TEXT);
        }
        else if (journey.count() != 0)
        {
            for (int control = ThorTownServiceJourney.ROW_FIRST; control <= ThorTownServiceJourney.ROW_LAST; ++control)
            {
                int row = journey.row(control);
                if (row < 0) continue;
                String level = context.getString(R.string.thor_service_level, state.level(row));
                String details = context.getString(state.actionable(row)
                        ? R.string.thor_service_spell_researchable : R.string.thor_service_spell_read_only, level);
                card(canvas, paint, skin, assets, controlBox(control, layout), state.rowArt(row), state.name(row), details, false, size);
            }
            return;
        }
        else if (state.summary().isEmpty())
        {
            text(canvas, paint, context.getString(R.string.thor_service_no_spells), region(box, 0, .4f, 1, .12f),
                    size, ThorDeckDrawing.TEXT);
            return;
        }

        float top = selected >= 0 ? .29f : .255f;
        RectF description = region(box, 0, top, 1, .817f - top);
        RectF area = descriptionArea(description);
        float bodySize = Math.min(box.height() * .044f, area.width() / 20f);
        StaticLayout body = ThorDeckDrawing.paragraph(journey.details(), ThorDeckDrawing.TEXT, bodySize, area.width());

        // Reserve the paging row only for content that cannot use a single full-height page.
        if (body.getHeight() > area.height())
        {
            description.bottom = box.top + box.height() * .718f;
            area = descriptionArea(description);
        }
        int[] starts = ThorTownServiceJourney.textPageLines(body.getLineCount(), area.height(), body::getLineTop);
        journey.setTextPages(starts.length - 1);
        int start = body.getLineTop(starts[journey.textPage]);
        int end = body.getLineTop(starts[journey.textPage + 1]);
        skin.panel(canvas, description, 0xd4251d12);
        area.bottom = Math.min(area.bottom, area.top + end - start);
        ThorDeckDrawing.drawParagraph(canvas, body, area, start);
    }

    private static RectF descriptionArea(RectF description)
    {
        return region(description, .035f, .045f, .93f, .91f);
    }

    void draw(Canvas canvas, Paint paint, Context context, ThorPresentationLayout layout, float density,
              ThorSkin skin, ThorVisualAssetCache<Bitmap> assets, float headerRight)
    {
        RectF box = content(layout);
        float size = Math.min(box.height() * .033f, box.width() * .044f);
        boolean blacksmith = journey.state.kind() == ThorTownServiceState.BLACKSMITH;
        int title = blacksmith ? (journey.reviewing ? R.string.thor_service_machine_review : R.string.thor_service_blacksmith)
                : R.string.thor_town_service_mage_guild;
        RectF header = region(box, 0, .015f, 1, .07f);
        header.right = Math.min(header.right, headerRight - layout.bevel);
        text(canvas, paint, context.getString(title), header, size * 1.18f, ThorDeckDrawing.TEXT);
        if (journey.state == ThorTownServiceState.EMPTY)
        {
            text(canvas, paint, context.getString(R.string.thor_service_loading), box, size, ThorDeckDrawing.TEXT);
            return;
        }

        if (blacksmith) blacksmith(canvas, paint, context, box, skin, assets, size);
        else
        {
            guild(canvas, paint, context, layout, box, skin, assets, size);
            if (journey.selected < 0)
                for (int level = 0; level <= 5; ++level)
                {
                    int control = ThorTownServiceJourney.LEVEL_FIRST + level;
                    String name = context.getString(level == 0 ? R.string.thor_service_all_levels : R.string.thor_service_level, level);
                    ThorDeckDrawing.drawChoiceButton(canvas, paint, controlBox(control, layout), name,
                            journey.enabled(control), level == journey.level, density);
                }
        }

        String status = status(context);
        float statusTop = !blacksmith && journey.selected >= 0 ? .831f : .67f;
        float statusHeight = !blacksmith && journey.selected >= 0 ? .027f : .055f;
        text(canvas, paint, status, region(box, .02f, statusTop, .96f, statusHeight),
                Math.min(size * .82f, box.height() * statusHeight * .8f), ThorDeckDrawing.TEXT);
        for (int control = ThorTownServiceJourney.PREVIOUS; control <= ThorTownServiceJourney.CLOSE; ++control)
        {
            if (!visible(control)) continue;
            ThorDeckDrawing.drawChoiceButton(canvas, paint, controlBox(control, layout), context.getString(label(control)),
                    journey.enabled(control), false, density);
        }
        if (!blacksmith && pageCount() > 1)
        {
            int page = journey.selected >= 0 || journey.count() == 0 ? journey.textPage : journey.page;
            text(canvas, paint, context.getString(R.string.thor_browser_page, page + 1, pageCount()),
                    region(box, .25f, .735f, .5f, .095f), size, ThorDeckDrawing.TEXT);
        }
    }

    private String status(Context context)
    {
        if (journey.submitted) return context.getString(R.string.thor_service_pending);
        if (submissionFailed) return context.getString(R.string.thor_service_retry);
        if (journey.state.kind() == ThorTownServiceState.BLACKSMITH) return blacksmithStatus(context);
        if (journey.selected < 0) return "";
        return context.getString(journey.state.actionable(journey.selectedRow())
                ? R.string.thor_service_guild_hint : R.string.thor_service_research_unavailable);
    }

    boolean touch(MotionEvent event, long revision, long session, ThorPresentationLayout layout, boolean currentSession)
    {
        int control = at(event.getX(), event.getY(), layout), action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN)
        {
            downX = event.getX();
            downY = event.getY();
            downTime = event.getEventTime();
            journey.begin(control, revision, session, event.getPointerId(0), event.getPointerCount());
            return false;
        }
        if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_POINTER_DOWN
                || action == MotionEvent.ACTION_POINTER_UP || event.getPointerCount() != 1)
        {
            journey.cancelInput();
            return false;
        }
        float slop = Math.max(8, layout.bevel * 2);
        if (Math.abs(event.getX() - downX) > slop || Math.abs(event.getY() - downY) > slop
                || event.getEventTime() - downTime > 700) journey.cancelInput();
        if (action != MotionEvent.ACTION_UP) return false;
        int[] command = journey.release(control, revision, session, event.getPointerId(0), event.getPointerCount(), currentSession);
        if (command != null)
        {
            journey.submitted = NativeMethods.submitThorCommand(revision, command[0], command[1]);
            submissionFailed = !journey.submitted;
            if (journey.submitted && command[0] == ThorExtendedCommands.BLACKSMITH_BUY)
            {
                lastPurchaseBounds = controlBox(ThorTownServiceJourney.LIST, layout);
                journey.recordPurchaseRelease(event.getEventTime());
            }
        }
        return command != null;
    }

    String description(Context context)
    {
        ThorTownServiceState state = journey.state;
        boolean blacksmith = state.kind() == ThorTownServiceState.BLACKSMITH;
        StringBuilder text = new StringBuilder(context.getString(blacksmith
                ? R.string.thor_service_blacksmith : R.string.thor_town_service_mage_guild));
        if (state == ThorTownServiceState.EMPTY) return text.append(". ").append(context.getString(R.string.thor_service_loading)).toString();
        if (blacksmith)
        {
            text.append(". ").append(state.name(0)).append(". ").append(state.summary()).append(". ").append(ledger(context));
            if (!state.replacementName().isEmpty())
                text.append(". ").append(context.getString(R.string.thor_service_replaced_machine)).append(" ")
                        .append(state.replacementName());
        }
        else if (journey.selected >= 0 || journey.count() == 0)
        {
            if (journey.selected >= 0) text.append(". ").append(state.name(journey.selectedRow()));
            text.append(". ").append(journey.details());
        }
        else for (int c = ThorTownServiceJourney.ROW_FIRST; c <= ThorTownServiceJourney.ROW_LAST; ++c)
        {
            int row = journey.row(c);
            if (row >= 0) text.append(". ").append(state.name(row));
        }
        return text.append(". ").append(status(context)).toString();
    }
}
