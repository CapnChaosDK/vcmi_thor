package eu.vcmi.vcmi;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

import static eu.vcmi.vcmi.ThorDeckDrawing.*;

/** Read-only battle information above the existing command targets. */
final class ThorBattleDashboard
{
    interface Artwork
    {
        boolean draw(Canvas canvas, long key, RectF area);
    }

    private static final int[] STATS = {R.string.thor_battle_count, R.string.thor_battle_attack,
            R.string.thor_battle_defense, R.string.thor_battle_hp, R.string.thor_battle_speed, R.string.thor_battle_shots};

    private static String side(Context context, boolean defender)
    {
        return context.getString(defender ? R.string.thor_battle_defender : R.string.thor_battle_attacker);
    }

    private static String turnLabel(Context context, ThorBattlePanel panel, int i)
    {
        return side(context, panel.defender(i)) + (panel.roundOffset(i) == 0 ? ""
                : " " + context.getString(R.string.thor_battle_next_round, panel.roundOffset(i)));
    }

    static String description(Context context, ThorBattlePanel panel)
    {
        if (panel == ThorBattlePanel.EMPTY) return "";
        StringBuilder text = new StringBuilder(side(context, panel.defender()));
        if (panel.commanding()) text.append(". ").append(context.getString(R.string.thor_battle_your_turn));
        text.append(". ").append(context.getString(R.string.thor_battle_speed)).append(" ").append(panel.speed());
        if (panel.shots() >= 0)
            text.append(". ").append(context.getString(R.string.thor_battle_shots)).append(" ").append(panel.shots());
        for (int i = 0; i < panel.effects(); ++i)
            text.append(". ").append(panel.effectLabel(i));
        if (panel.turns() > 0) text.append(". ").append(context.getString(R.string.thor_battle_order));
        for (int i = 0; i < panel.turns(); ++i)
            text.append(". ").append(turnLabel(context, panel, i)).append(" ").append(panel.name(i))
                    .append(" ").append(panel.count(i));
        return text.append(". ").append(panel.commanding() ? panel.hint() : "").append(". ").toString();
    }

    static void draw(Canvas canvas, Paint paint, Context context, RectF frame, RectF haptics, float bevel,
                     String id, String title, String round, String[] details, ThorBattlePanel panel, Artwork art)
    {
        float left = frame.left + bevel * 3, width = frame.width() - bevel * 6;
        float y = frame.top, h = frame.height();
        boolean tactics = ThorContextIds.BATTLE_TACTICS.equals(id);
        boolean present = panel != ThorBattlePanel.EMPTY;
        String heading = tactics ? context.getString(R.string.thor_context_battle_tactics)
                : round.isEmpty() || "0".equals(round) ? context.getString(R.string.thor_context_battle)
                : context.getString(R.string.thor_battle_round_value, round);
        if (present)
        {
            heading += " · " + side(context, panel.defender());
            if (!tactics && panel.commanding()) heading += " · " + context.getString(R.string.thor_battle_your_turn);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        paint.setColor(TEXT);
        float headingWidth = Math.max(0, haptics.left - left - bevel);
        drawFittedText(canvas, paint, heading, left + headingWidth / 2, haptics.centerY(), headingWidth, h * .032f);

        RectF card = new RectF(left, y + h * .108f, left + width, y + h * .316f);
        paint.setColor(BACKGROUND);
        canvas.drawRoundRect(card, bevel, bevel, paint);
        RectF portrait = new RectF(left + bevel, card.top + bevel, left + width * .205f, card.bottom - 3 * bevel);
        boolean drawn = present && art.draw(canvas, panel.portrait(), portrait);
        float start = drawn ? portrait.right + bevel : left + bevel;
        float available = card.right - bevel - start;
        paint.setColor(TEXT);
        drawFittedText(canvas, paint, title, start + available / 2, y + h * .14f, available, h * .043f);
        String missing = context.getString(R.string.thor_battle_not_available);
        for (int i = 0; i < STATS.length; ++i)
        {
            float x = start + (i % 3 + .5f) * available / 3;
            float top = y + h * (.184f + (i / 3) * .064f);
            String value = i < 4 ? details[i] : !present ? missing : i == 4 ? String.valueOf(panel.speed())
                    : panel.shots() < 0 ? missing : String.valueOf(panel.shots());
            paint.setFakeBoldText(false);
            paint.setColor(MUTED_TEXT);
            drawFittedText(canvas, paint, context.getString(STATS[i]), x, top, available * .31f, h * .022f);
            paint.setFakeBoldText(true);
            paint.setColor(TEXT);
            drawFittedText(canvas, paint, value.isEmpty() ? missing : value, x, top + h * .03f,
                    available * .31f, h * .029f);
        }
        paint.setFakeBoldText(false);
        if (present)
        {
            float bar = y + h * .301f;
            paint.setColor(STONE_LIGHT);
            canvas.drawRect(left + bevel, bar, card.right - bevel, bar + h * .009f, paint);
            paint.setColor(Color.rgb(141, 211, 96));
            canvas.drawRect(left + bevel, bar, left + bevel + (width - 2 * bevel) * panel.health() / 100f,
                    bar + h * .009f, paint);
        }

        float rowY = y + h * .359f;
        paint.setColor(TEXT);
        if (panel.effects() == 0)
        {
            String state = !present ? context.getString(R.string.thor_context_battle_status)
                    : context.getString(R.string.thor_battle_effects) + "  " + (panel.moreEffects() ? "…" : missing);
            drawFittedText(canvas, paint, state, frame.centerX(), rowY, width, h * .025f);
        }
        for (int i = 0; i < panel.effects(); ++i)
        {
            float cell = width / panel.effects();
            float x = left + i * cell;
            float size = Math.min(h * .058f, cell * .25f);
            if (art.draw(canvas, panel.effectKey(i), new RectF(x, rowY - size / 2, x + size, rowY + size / 2)))
                x += size + bevel;
            float room = left + (i + 1) * cell - x - bevel;
            String label = panel.effectLabel(i) + (panel.moreEffects() && i + 1 == panel.effects() ? " …" : "");
            drawFittedText(canvas, paint, label, x + room / 2, rowY, room, h * .027f);
        }

        if (panel.turns() == 0)
        {
            String state = tactics ? context.getString(R.string.thor_context_battle_tactics_status)
                    : context.getString(R.string.thor_battle_order) + "  " + missing;
            drawFittedText(canvas, paint, state, frame.centerX(), y + h * .46f, width, h * .031f);
        }
        else
        {
            float cell = width / panel.turns();
            for (int i = 0; i < panel.turns(); ++i)
            {
                float x = left + cell * (i + .5f);
                RectF box = new RectF(x - cell * .48f, y + h * .398f, x + cell * .48f, y + h * .533f);
                paint.setColor(panel.defender(i) ? Color.rgb(38, 58, 79) : Color.rgb(86, 45, 37));
                canvas.drawRect(box, paint);
                if (i == 0 || panel.roundOffset(i) != panel.roundOffset(i - 1))
                {
                    paint.setColor(GOLD);
                    if (i == 0)
                    {
                        paint.setStyle(Paint.Style.STROKE);
                        paint.setStrokeWidth(bevel * .6f);
                        canvas.drawRect(box, paint);
                        paint.setStyle(Paint.Style.FILL);
                    }
                    else
                        canvas.drawRect(box.left, box.top, box.left + bevel, box.bottom, paint);
                }
                paint.setColor(TEXT);
                drawFittedText(canvas, paint, turnLabel(context, panel, i), x, y + h * .415f, cell * .89f, h * .024f);
                RectF icon = new RectF(box.left + bevel, y + h * .43f, box.right - bevel, y + h * .495f);
                if (!art.draw(canvas, panel.turnKey(i), icon))
                    drawFittedText(canvas, paint, panel.name(i), x, icon.centerY(), icon.width(), h * .025f);
                paint.setFakeBoldText(true);
                drawFittedText(canvas, paint, String.valueOf(panel.count(i)), x, y + h * .513f, cell * .9f, h * .026f);
                paint.setFakeBoldText(false);
            }
        }
        paint.setColor(TEXT);
        String hint = panel.commanding() ? panel.hint() : "";
        if (hint.isEmpty() && panel.turns() > 0)
            hint = context.getString(R.string.thor_battle_order) + "  →";
        int split = hint.indexOf('\n');
        if (split < 0)
            drawFittedText(canvas, paint, hint, frame.centerX(), y + h * .58f, width, h * .029f);
        else
        {
            drawFittedText(canvas, paint, hint.substring(0, split), frame.centerX(), y + h * .57f, width, h * .02f);
            drawFittedText(canvas, paint, hint.substring(split + 1), frame.centerX(), y + h * .593f, width, h * .02f);
        }
    }
}
