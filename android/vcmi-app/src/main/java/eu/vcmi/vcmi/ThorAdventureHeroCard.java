package eu.vcmi.vcmi;

import static eu.vcmi.vcmi.ThorDeckDrawing.*;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

final class ThorAdventureHeroCard
{
    interface Asset
    {
        boolean draw(Canvas canvas, long key, RectF area);
    }

    static void draw(Canvas canvas, Paint paint, RectF card, ThorHeroRoster heroes, int i,
                     boolean enabled, boolean pressed, Asset asset)
    {
        float w = card.width(), h = card.height();
        boolean selected = (heroes.flags[i] & 1) != 0;
        boolean sleeping = (heroes.flags[i] & 2) != 0;
        paint.setColor(pressed ? PARCHMENT_DARK : BACKGROUND);
        canvas.drawRoundRect(card, w * .07f, w * .07f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(w * (selected ? .045f : .018f));
        paint.setColor(selected ? GOLD : STONE_LIGHT);
        canvas.drawRoundRect(card, w * .07f, w * .07f, paint);
        paint.setStyle(Paint.Style.FILL);
        RectF portrait = new RectF(card.left + .05f * w, card.top + .04f * h,
                card.right - .05f * w, card.top + .63f * h);
        boolean drawn = asset.draw(canvas, heroes.portraits[i], portrait);
        paint.setColor(selected ? GOLD : TEXT);
        paint.setFakeBoldText(selected);
        String name = heroes.names[i];
        int space = name.indexOf(' ');
        if (space > 0 && drawn) name = name.substring(0, space);
        drawFittedText(canvas, paint, name, card.centerX(),
                card.top + h * (drawn ? .735f : .48f), w * .91f, Math.min(w * .24f, h * .19f));
        paint.setFakeBoldText(false);
        if (sleeping)
        {
            paint.setColor(BACKGROUND);
            canvas.drawRect(portrait.left, portrait.top, portrait.right, portrait.top + h * .18f, paint);
            paint.setColor(TEXT);
            drawFittedText(canvas, paint, "Zzz", card.centerX(), portrait.top + h * .09f, w * .8f, h * .15f);
        }
        for (int line = 0; line < 2; ++line)
        {
            float y = card.top + h * (.84f + .07f * line);
            float fraction = line == 0 ? ThorAdventureDashboard.fraction(heroes.movement[i], heroes.maximum[i])
                    : ThorAdventureDashboard.fraction(heroes.mana[i * 2], heroes.mana[i * 2 + 1]);
            paint.setColor(STONE_LIGHT);
            canvas.drawRect(portrait.left, y, portrait.right, y + h * .045f, paint);
            paint.setColor(line == 0 ? Color.rgb(131, 215, 91) : Color.rgb(91, 177, 251));
            canvas.drawRect(portrait.left, y, portrait.left + portrait.width() * fraction, y + h * .045f, paint);
        }
        if (!enabled)
        {
            paint.setColor(0x66000000);
            canvas.drawRoundRect(card, w * .07f, w * .07f, paint);
        }
    }
}
