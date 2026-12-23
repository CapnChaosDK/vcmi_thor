package eu.vcmi.vcmi;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.InputDevice;
import android.view.MotionEvent;

enum ThorStick
{
    STANDARD(.82f, R.string.thor_stick_standard),
    PRECISION(.65f, R.string.thor_stick_precision),
    FAST(1f, R.string.thor_stick_fast);

    private static final String KEY = "left_stick_response";
    private final float gain;
    final int label;

    ThorStick(float gain, int label)
    {
        this.gain = gain;
        this.label = label;
    }

    static boolean visible(String context, String status)
    {
        return ThorContextIds.SETTINGS.equals(context) && "session".equals(status);
    }

    private static SharedPreferences preferences(Context context)
    {
        return context.getSharedPreferences(ThorHapticPreference.FILE_NAME, Context.MODE_PRIVATE);
    }

    static ThorStick load(Context context)
    {
        return decode(preferences(context).getString(KEY, null));
    }

    static ThorStick decode(String name)
    {
        if (PRECISION.name().equals(name)) return PRECISION;
        if (FAST.name().equals(name)) return FAST;
        return STANDARD;
    }

    ThorStick next()
    {
        return this == STANDARD ? PRECISION : this == PRECISION ? FAST : STANDARD;
    }

    static void cycle(Context context)
    {
        preferences(context).edit().putString(KEY, load(context).next().name()).apply();
    }

    static boolean applies(MotionEvent event)
    {
        return event.isFromSource(InputDevice.SOURCE_JOYSTICK)
                && event.getActionMasked() == MotionEvent.ACTION_MOVE && event.getPointerCount() == 1;
    }

    // Keep the upstream default dead zone intact and reduce travel above it.
    float scale(float value)
    {
        float magnitude = Math.abs(value);
        if (magnitude <= .2f || this == FAST) return value;
        return Math.copySign(.2f + gain * (magnitude - .2f), value);
    }

    MotionEvent adjust(MotionEvent event)
    {
        MotionEvent.PointerProperties properties = new MotionEvent.PointerProperties();
        event.getPointerProperties(0, properties);
        MotionEvent.PointerCoords point = new MotionEvent.PointerCoords();
        MotionEvent.PointerCoords[] points = {point};
        MotionEvent result = null;
        // SDL reads historical joystick samples too. Copy all axes before changing X/Y.
        for (int i = 0; i <= event.getHistorySize(); i++)
        {
            boolean current = i == event.getHistorySize();
            if (current) event.getPointerCoords(0, point);
            else event.getHistoricalPointerCoords(0, i, point);
            point.x = scale(point.x);
            point.y = scale(point.y);
            long time = current ? event.getEventTime() : event.getHistoricalEventTime(i);
            if (result == null)
                result = MotionEvent.obtain(event.getDownTime(), time, event.getAction(), 1,
                        new MotionEvent.PointerProperties[]{properties}, points, event.getMetaState(),
                        event.getButtonState(), event.getXPrecision(), event.getYPrecision(),
                        event.getDeviceId(), event.getEdgeFlags(), event.getSource(), event.getFlags());
            else
                result.addBatch(time, points, event.getMetaState());
        }
        return result;
    }
}
