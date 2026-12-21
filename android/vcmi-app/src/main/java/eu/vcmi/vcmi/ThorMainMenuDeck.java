package eu.vcmi.vcmi;

import static eu.vcmi.vcmi.ThorDeckDrawing.*;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.RectF;
import android.view.MotionEvent;

/** Main-menu family presentation. Snapshots, lifecycle and native submission stay with the view. */
final class ThorMainMenuDeck
{
    private final ThorMainMenuGesture gesture = new ThorMainMenuGesture();

    // Draw the skyline locally so the launch screen also works before assets arrive.
    private void skyline(Canvas canvas, Paint paint, RectF frame)
    {
        canvas.save();
        canvas.translate(frame.left, frame.top);
        canvas.scale(frame.width() / 1000f, frame.height() / 1000f);
        canvas.clipRect(15, 15, 985, 985);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0, 0, 0, 1000,
                new int[]{0xff111c31, 0xff59405a, 0xffee9e56, 0xff402426, 0xff17141c},
                new float[]{0, .26f, .49f, .62f, 1}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, 1000, 1000, paint);
        paint.setShader(null);
        paint.setColor(0xfffbdc8c);
        canvas.drawCircle(500, 420, 108, paint);
        for (int i = 1; i < 53; ++i)
            canvas.drawCircle(28 + i * 137 % 944, 28 + i * i * 13 % 192, 1 + i % 3, paint);
        Path ridge = new Path();
        for (int layer = 0; layer < 3; ++layer)
        {
            ridge.reset();
            ridge.moveTo(0, 1000);
            for (int i = 0; i <= 20; ++i)
                ridge.lineTo(i * 50, 440 + layer * 72 - Math.abs(10 - i) * 9
                        + ((i + layer) * 37 % 79));
            ridge.lineTo(1000, 1000);
            ridge.close();
            paint.setColor(layer == 0 ? 0xff915153 : layer == 1 ? 0xff522f41 : 0xff1a1722);
            canvas.drawPath(ridge, paint);
        }
        canvas.restore();
    }

    void draw(final Canvas canvas, final Paint paint, ThorSkin skin, final Context context, final String contextId,
              final String title, final String status, final long enabledActionMask, final long activeActionMask,
              final RectF frame, final float dividerY, final float density)
    {
        final boolean home = ThorContextIds.MAIN_MENU.equals(contextId);
        final boolean idle = ThorContextIds.UNKNOWN.equals(contextId);
        if (idle || home) skyline(canvas, paint, frame);
        if (home)
        {
            paint.setColor(0x600f0911);
            canvas.drawRect(frame.left + frame.width() * .015f, frame.top + frame.height() * .015f,
                    frame.right - frame.width() * .015f, frame.top + frame.height() * .35f, paint);
        }
        if (home || idle)
        {
            // A small original battlement crest, also available before game assets load.
            float unit = Math.min(frame.width(), frame.height()) * (idle ? .042f : .014f);
            float x = frame.centerX(), y = frame.top + frame.height() * (idle ? .41f : .075f);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(idle ? 0xff522f41 : GOLD);
            if (idle) canvas.drawRect(x - unit * 3.3f, y + unit, x + unit * 3.3f, y + unit * 2.7f, paint);
            for (int tower = -1; tower <= 1; ++tower)
            {
                float cx = x + tower * unit * 2.3f;
                float top = y - unit * (tower == 0 ? 2.8f : 1.5f);
                canvas.drawRect(cx - unit, top, cx + unit, y + unit * 1.6f, paint);
                for (int i = -1; i <= 1; ++i)
                    canvas.drawRect(cx + (i * .78f - .22f) * unit, top - unit * .55f,
                            cx + (i * .78f + .22f) * unit, top, paint);
            }
            paint.setColor(idle ? 0xfffbdc8c : STONE_DARK);
            canvas.drawRect(x - unit * .48f, y, x + unit * .48f, y + unit * 1.6f, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        paint.setColor(TEXT);
        ThorDeckDrawing.drawFittedText(canvas, paint, title, frame.centerX(), frame.top + frame.height() * (idle ? .70f : home ? .18f : .16f),
                frame.width() * 0.78f, Math.min(42f * density, frame.height() * 0.09f));
        paint.setFakeBoldText(false);
        paint.setColor(PARCHMENT);
        ThorDeckDrawing.drawFittedText(canvas, paint, status, frame.centerX(), frame.top + frame.height() * (idle ? .82f : .275f),
                frame.width() * 0.78f, Math.min(27f * density, frame.height() * 0.055f));

        for (int control = 1; control <= ThorMainMenuState.choiceCount(contextId); ++control)
        {
            final int actionId = ThorMainMenuState.actionForControl(contextId, control);
            final float[] bounds = ThorMainMenuState.boundsForControl(contextId, control,
                    frame.width(), frame.height(), dividerY - frame.top);
            final RectF button = new RectF(frame.left + bounds[0], frame.top + bounds[1],
                    frame.left + bounds[2], frame.top + bounds[3]);
            skin.button(canvas, button,
                    context.getString(ThorMainMenuState.labelForControl(contextId, control)),
                    ThorLobbyScenarioState.isActionEnabled(enabledActionMask, actionId), ThorContextIds.HIGH_SCORES.equals(contextId)
                            && (activeActionMask & ThorActionIds.maskFor(actionId)) != 0, 0, false);
        }
    }

    int handleTouch(final int action, final float x, final float y, final int pointerCount,
                    final int pointerId, final String contextId, final long revision,
                    final long presentationSessionId, final long enabledActionMask,
                    final ThorPresentationLayout layout, final boolean sessionIsCurrent)
    {
        if (action == MotionEvent.ACTION_DOWN)
        {
            final int control = controlAt(contextId, x, y, layout);
            final int actionId = ThorMainMenuState.actionForControl(contextId, control);
            gesture.begin(contextId, control, revision, presentationSessionId,
                    pointerId, actionId != ThorActionIds.NONE
                            && ThorLobbyScenarioState.isActionEnabled(enabledActionMask, actionId));
            return ThorActionIds.NONE;
        }
        if (!gesture.isActive())
            return ThorActionIds.NONE;
        if (pointerCount != 1 || pointerId != gesture.pointerId()
                || action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_POINTER_UP)
        {
            cancel();
            return ThorActionIds.NONE;
        }
        if (action == MotionEvent.ACTION_MOVE)
            return ThorActionIds.NONE;
        if (action == MotionEvent.ACTION_CANCEL)
        {
            cancel();
            return ThorActionIds.NONE;
        }
        if (action != MotionEvent.ACTION_UP)
            return ThorActionIds.NONE;

        final int control = gesture.control();
        final int releasedControl = controlAt(contextId, x, y, layout);
        final int actionId = ThorMainMenuState.actionForControl(contextId, control);
        final boolean enabledAtUp = actionId != ThorActionIds.NONE
                && ThorLobbyScenarioState.isActionEnabled(enabledActionMask, actionId);
        if (gesture.finish(contextId, releasedControl, pointerCount, pointerId,
                revision, presentationSessionId, enabledAtUp, sessionIsCurrent))
            return actionId;
        return ThorActionIds.NONE;
    }

    int controlAt(final String contextId, final float x, final float y, final ThorPresentationLayout layout)
    {
        return ThorMainMenuState.controlAt(contextId, x - layout.margin, y - layout.margin,
                layout.right - layout.margin, layout.bottom - layout.margin,
                (layout.bottom - layout.margin) * 0.34f);
    }

    void cancel()
    {
        gesture.cancel();
    }

    String description(final Context context, final String contextId, final String title,
                       final String status, final long enabledActionMask)
    {
        final StringBuilder description = new StringBuilder(title).append(". ").append(status);
        for (int control = 1; control <= ThorMainMenuState.choiceCount(contextId); ++control)
        {
            final int actionId = ThorMainMenuState.actionForControl(contextId, control);
            if (ThorLobbyScenarioState.isActionEnabled(enabledActionMask, actionId))
                description.append(". ").append(context.getString(ThorMainMenuState.labelForControl(contextId, control)));
        }
        return description.toString();
    }
}
