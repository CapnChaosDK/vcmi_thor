package eu.vcmi.vcmi;

import org.junit.Test;
import static org.junit.Assert.*;

public class ThorSettingsDialogTest
{
    @Test
    public void volumeMetersOnlyAcceptCurrentChannelLevels()
    {
        assertEquals(0, ThorQuickSettings.volume("musicSlider:0-"));
        assertEquals(88, ThorQuickSettings.volume("soundVolumeSlider:88+"));
        assertEquals(100, ThorQuickSettings.volume("musicSlider:100+"));
        for (String invalid : new String[]{"", "musicSlider:101+", "musicSlider:-1-", "musicSlider:50",
                "musicSlider:abc+", "musicSlider:+", "queueSizePicker:1+"})
            assertEquals(-1, ThorQuickSettings.volume(invalid));
    }

    @Test
    public void menuAndQuickSettingsHitOnlyTheirOwnRows()
    {
        String context = ThorContextIds.SETTINGS;
        for (int count : new int[]{5, 6, 8})
        {
            int[] targets = new int[count];
            String[] labels = new String[count];
            int[] flags = new int[count];
            for (int i = 0; i < count; ++i)
            {
                targets[i] = count == 8 ? i : 8 + i;
                labels[i] = "Choice " + i;
                flags[i] = i == 0 ? 0 : 1;
            }
            ThorBrowserState state = ThorBrowserState.copyOf(context, count == 8 ? 0 : 1, 2, targets, labels, flags);
            assertEquals(count, state.rowCount());
            assertFalse(state.enabled(0));
            for (int[] size : new int[][]{{1080, 1240}, {540, 620}, {960, 640}})
                for (int control = 1; control <= count; ++control)
                {
                    float[] box = ThorBrowserState.rowBounds(context, control, size[0], size[1], count);
                    assertTrue(box[0] > 0 && box[2] < size[0] && box[3] < size[1] * .81f);
                    for (int corner : new int[]{0, 2})
                        assertEquals(control, ThorBrowserState.controlAt(context, box[corner], box[corner + 1],
                                size[0], size[1], count));
                }
        }
    }

    @Test
    public void guildPagesAndKingdomTargetsUseSeparateControls()
    {
        final String guild = ThorContextIds.THIEVES_GUILD;
        final ThorBrowserState rankings = ThorBrowserState.copyOf(guild, 1, 6,
                new int[0], new String[0], new int[0]);
        assertEquals(6, rankings.pageCount);
        assertEquals(ThorActionIds.WINDOW_NEXT, ThorBrowserState.actionForControl(guild, ThorBrowserState.CONTROL_NEXT));
        assertEquals(ThorActionIds.WINDOW_CONFIRM, ThorBrowserState.actionForControl(guild, ThorBrowserState.CONTROL_PRIMARY));
        assertEquals(ThorActionIds.NONE, ThorBrowserState.actionForControl(guild, ThorBrowserState.CONTROL_BACK));

        final String kingdom = ThorContextIds.KINGDOM_OVERVIEW;
        final ThorBrowserState roster = ThorBrowserState.copyOf(kingdom, 0, 1,
                new int[]{Integer.MAX_VALUE, 42}, new String[]{"towns", "Saurug"}, new int[]{1, 3});
        assertEquals(2, roster.rowCount());
        assertEquals(42, roster.targets[1]);
        final float[] row = ThorBrowserState.kingdomBounds(2, 1160f, 1000f);
        assertEquals(2, ThorBrowserState.kingdomControlAt(580f, (row[1] + row[3]) / 2f, 1160f, 1000f, 2));
        assertEquals(ThorBrowserState.CONTROL_NONE, ThorBrowserState.kingdomControlAt(580f, 235f, 1160f, 1000f, 2));
        assertEquals(ThorBrowserState.CONTROL_NONE, ThorBrowserState.kingdomControlAt(580f,
                (row[1] + row[3]) / 2f, 1160f, 1000f, 1));
    }

    @Test
    public void settingsRowsAndFooterRemainDisjoint()
    {
        for (String context : new String[]{ThorContextIds.SETTINGS, ThorContextIds.SETTINGS_SELECTION})
        {
            ThorBrowserState state = ThorBrowserState.copyOf(context, 1, 3,
                    new int[]{5, 6}, new String[]{"Music: 50 +", "Disabled"}, new int[]{3, 0});
            assertEquals(2, state.rowCount());
            assertTrue(state.enabled(0));
            assertTrue(state.selected(0));
            assertFalse(state.enabled(1));
            int limit = ThorContextIds.SETTINGS.equals(context) ? 8 : 5;
            for (int row = 1; row <= limit; ++row)
                assertEquals(ThorActionIds.LOAD_BROWSER_SELECT, ThorBrowserState.actionForControl(context, row));
            for (int row = limit + 1; row <= 8; ++row)
                assertEquals(ThorActionIds.NONE, ThorBrowserState.actionForControl(context, row));
            for (int control : new int[]{9, 10, 12})
            {
                if (control == 10 && ThorContextIds.SETTINGS.equals(context))
                {
                    assertEquals(ThorActionIds.NONE, ThorBrowserState.actionForControl(context, control));
                    continue;
                }
                float[] bounds = ThorBrowserState.boundsForControl(context, control, 960, 640);
                assertEquals(control, ThorBrowserState.controlAt(context,
                        (bounds[0] + bounds[2]) / 2, (bounds[1] + bounds[3]) / 2, 960, 640, 5));
            }
            assertEquals(ThorActionIds.WINDOW_CLOSE, ThorBrowserState.actionForControl(context, 12));
            int[] targets = new int[limit + 1];
            String[] labels = new String[limit + 1];
            for (int i = 0; i <= limit; ++i)
            {
                targets[i] = i;
                labels[i] = "Choice " + i;
            }
            assertSame(ThorBrowserState.EMPTY, ThorBrowserState.copyOf(context, 0, 1,
                    targets, labels, new int[limit + 1]));
        }
        assertEquals(ThorActionIds.NONE, ThorBrowserState.actionForControl(ThorContextIds.SETTINGS, 11));
        assertEquals(ThorActionIds.WINDOW_CONFIRM,
                ThorBrowserState.actionForControl(ThorContextIds.SETTINGS_SELECTION, 11));
    }

    @Test
    public void dialogsOnlyExposeTheirOwnButtonsAndCompleteTextPages()
    {
        for (String context : new String[]{ThorContextIds.DIALOG_CONFIRMATION, ThorContextIds.DIALOG_INFORMATION})
        {
            ThorBrowserState state = ThorBrowserState.copyOf(context, 2, 4,
                    new int[0], new String[0], new int[0]);
            assertEquals(2, state.page);
            assertEquals(4, state.pageCount);
            assertEquals(0, state.rowCount());
            assertSame(ThorBrowserState.EMPTY, ThorBrowserState.copyOf(context, 0, 1,
                    new int[]{0}, new String[]{"Unexpected option"}, new int[]{1}));
            assertEquals(ThorActionIds.NONE, ThorBrowserState.actionForControl(context, 1));
            assertEquals(ThorActionIds.WINDOW_PREVIOUS, ThorBrowserState.actionForControl(context, 9));
            assertEquals(ThorActionIds.WINDOW_NEXT, ThorBrowserState.actionForControl(context, 10));
            assertEquals(ThorActionIds.WINDOW_CONFIRM, ThorBrowserState.actionForControl(context, 11));
        }
        assertEquals(ThorActionIds.NONE, ThorBrowserState.actionForControl(ThorContextIds.DIALOG_INFORMATION, 12));
        assertEquals(ThorActionIds.WINDOW_CLOSE,
                ThorBrowserState.actionForControl(ThorContextIds.DIALOG_CONFIRMATION, 12));
    }

    @Test
    public void staleDuplicateAndMultitouchConfirmationReleasesAreRejected()
    {
        for (String context : new String[]{ThorContextIds.DIALOG_CONFIRMATION, ThorContextIds.DIALOG_INFORMATION})
        {
            ThorBrowserGesture gesture = new ThorBrowserGesture();
            gesture.begin(context, 11, -1, 40, 3, 0, true);
            assertFalse(gesture.finish(context, 11, -1, 1, 0, 41, 3, true, true));
            gesture.begin(context, 11, -1, 40, 3, 0, true);
            assertFalse(gesture.finish(context, 11, -1, 1, 0, 40, 4, true, true));
            gesture.begin(context, 11, -1, 40, 3, 0, true);
            assertFalse(gesture.finish(context, 11, -1, 2, 0, 40, 3, true, true));
            gesture.begin(context, 11, -1, 40, 3, 0, true);
            assertTrue(gesture.finish(context, 11, -1, 1, 0, 40, 3, true, true));
            assertFalse(gesture.finish(context, 11, -1, 1, 0, 40, 3, true, true));
        }
    }

    @Test
    public void singleConfirmationSpansBothColumnsWithoutInvisiblePagingTargets()
    {
        for (float x : new float[]{180, 600, 980})
            assertEquals(ThorBrowserState.CONTROL_PRIMARY,
                    ThorBrowserState.encounterControlAt(x, 890, 1150, 1000, 2.3f, 2, true, true));
        // The card ends at 751.6 and the confirmation starts at 799.44.
        assertEquals(2, ThorBrowserState.encounterControlAt(600, 750, 1150, 1000, 2.3f, 2, true, true));
        assertEquals(0, ThorBrowserState.encounterControlAt(600, 770, 1150, 1000, 2.3f, 2, true, true));
        assertEquals(ThorBrowserState.CONTROL_BACK,
                ThorBrowserState.encounterControlAt(980, 950, 1150, 1000, 2.3f, 2, true, false));
    }

    @Test
    public void twoChoicesShareOneBandBelowTheReadingArea()
    {
        for (float[] frame : new float[][]{{1150, 1000, 2.3f}, {980, 1140, 2.3f}, {480, 420, 1f}})
        {
            float w = frame[0], h = frame[1], d = frame[2];
            float[] first = ThorBrowserState.encounterBounds(1, w, h, d, true, 2);
            float[] second = ThorBrowserState.encounterBounds(2, w, h, d, true, 2);
            assertTrue(first[1] > h * .45f && first[2] < second[0]);
            assertEquals(first[1], second[1], .01f);
            assertEquals(2, ThorBrowserState.encounterControlAt(second[0] + 1, second[1] + 1, w, h, d, 2, true, false));
            assertEquals(0, ThorBrowserState.encounterControlAt(w / 2, h / 3, w, h, d, 2, true, false));
            assertEquals(0, ThorBrowserState.encounterControlAt(second[0] + 1, second[1] + 1, w, h, d, 1, true, false));
        }
    }

    @Test
    public void encounterRowsAndFooterHaveSeparateLargeHitRegions()
    {
        final int[] controls = {1, 2, 3, 4, ThorBrowserState.CONTROL_PREVIOUS,
                ThorBrowserState.CONTROL_NEXT, ThorBrowserState.CONTROL_PRIMARY,
                ThorBrowserState.CONTROL_BACK, ThorBrowserState.CONTROL_TEXT_PREVIOUS,
                ThorBrowserState.CONTROL_TEXT_NEXT};
        final float width = 980f, height = 1140f, density = 2.3f;
        for (final int control : controls)
        {
            final float[] bounds = ThorBrowserState.encounterBounds(control, width, height, density, true, 4);
            assertTrue(bounds[2] - bounds[0] >= 48f * density - .001f);
            assertTrue(bounds[3] - bounds[1] >= 48f * density - .001f);
            assertEquals(control, ThorBrowserState.encounterControlAt(
                    (bounds[0] + bounds[2]) / 2, (bounds[1] + bounds[3]) / 2,
                    width, height, density, 4, true, false));
            for (final int other : controls)
            {
                if (other == control) continue;
                final float[] b = ThorBrowserState.encounterBounds(other, width, height, density, true, 4);
                assertTrue(bounds[2] <= b[0] || b[2] <= bounds[0] || bounds[3] <= b[1] || b[3] <= bounds[1]);
            }
        }
        assertEquals(0, ThorBrowserState.encounterControlAt(150, 130, 300, 200, 2, 4, true, false));
        assertEquals(ThorActionIds.WINDOW_CONFIRM, ThorBrowserState.actionForControl(
                ThorContextIds.ENCOUNTER_CHOICE, ThorBrowserState.CONTROL_PRIMARY));
        assertEquals(ThorActionIds.WINDOW_NEXT, ThorBrowserState.actionForControl(
                ThorContextIds.ENCOUNTER_CHOICE, ThorBrowserState.CONTROL_TEXT_NEXT));
        assertEquals(ThorActionIds.NONE, ThorBrowserState.actionForControl(ThorContextIds.ENCOUNTER_CHOICE, 5));
    }

    @Test
    public void encounterPagingAndSelectionUseCurrentNativeIds()
    {
        final String context = ThorContextIds.ENCOUNTER_CHOICE;
        final ThorBrowserState page = ThorBrowserState.copyOf(context, 1, 2,
                new int[]{70001, 24}, new String[]{"Inferno", "Castle"}, new int[]{3, 0});
        assertEquals(1, page.page);
        assertTrue(page.selected(0));
        assertFalse(page.enabled(1));
        assertEquals(70001, page.targets[0]);
        assertSame(ThorBrowserState.EMPTY, ThorBrowserState.copyOf(context, 2, 2,
                new int[]{70001}, new String[]{"Inferno"}, new int[]{3}));

        final ThorBrowserGesture gesture = new ThorBrowserGesture();
        gesture.begin(context, 1, 70001, 10, 2, 4, true);
        assertFalse(gesture.finish(context, 1, 70001, 1, 4, 11, 2, true, true));
        gesture.begin(context, 1, 70001, 11, 2, 4, true);
        assertFalse(gesture.finish(context, 1, 70001, 2, 4, 11, 2, true, true));
        gesture.begin(context, 1, 70001, 11, 2, 4, true);
        assertFalse(gesture.finish(context, 1, 70001, 1, 4, 11, 3, true, true));
        gesture.begin(context, 1, 70001, 11, 3, 4, true);
        assertTrue(gesture.finish(context, 1, 70001, 1, 4, 11, 3, true, true));
        assertFalse(gesture.finish(context, 1, 70001, 1, 4, 11, 3, true, true));
    }
}
