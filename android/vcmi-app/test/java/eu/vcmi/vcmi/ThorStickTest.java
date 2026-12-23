package eu.vcmi.vcmi;

import org.junit.Test;
import static org.junit.Assert.*;

public class ThorStickTest
{
    @Test public void menuOnly()
    {
        assertTrue(ThorStick.visible(ThorContextIds.SETTINGS, "session"));
        assertFalse(ThorStick.visible(ThorContextIds.SETTINGS, "preferences"));
        assertFalse(ThorStick.visible(ThorContextIds.ADVENTURE_MAP, "session"));
        assertFalse(ThorStick.visible(ThorContextIds.BATTLE, "session"));
    }

    @Test public void savedCycleAndFallback()
    {
        assertSame(ThorStick.STANDARD, ThorStick.decode(null));
        assertSame(ThorStick.STANDARD, ThorStick.decode("unknown"));
        assertSame(ThorStick.PRECISION, ThorStick.STANDARD.next());
        assertSame(ThorStick.FAST, ThorStick.PRECISION.next());
        assertSame(ThorStick.STANDARD, ThorStick.FAST.next());
        for (ThorStick preset : ThorStick.values())
            assertSame(preset, ThorStick.decode(preset.name()));
    }

    @Test public void slowerDefaultWithSymmetricTravel()
    {
        for (int i = 0; i <= 100; i++)
        {
            float x = i / 100f;
            float standard = ThorStick.STANDARD.scale(x);
            assertEquals(x, ThorStick.FAST.scale(x), 0);
            for (ThorStick preset : ThorStick.values())
            {
                assertEquals(-preset.scale(x), preset.scale(-x), 0);
                if (x <= .2f) assertEquals(x, preset.scale(x), 0);
            }
            if (x > .2f)
                assertTrue(.2f < ThorStick.PRECISION.scale(x) && ThorStick.PRECISION.scale(x) < standard && standard < x);
        }
    }
}
