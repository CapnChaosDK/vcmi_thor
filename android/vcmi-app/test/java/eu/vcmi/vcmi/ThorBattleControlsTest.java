package eu.vcmi.vcmi;

import org.junit.Test;
import static org.junit.Assert.*;

public class ThorBattleControlsTest
{
    @Test public void resultFooterSharesSpaceOnlyWhenReplayIsAvailable()
    {
        long ok = ThorVisualAssetKey.forInterface(ThorVisualAssetKey.RESULT_OK);
        assertTrue(ThorVisualAssetKey.interfaceAllowed(ThorContextIds.BATTLE_RESULT, ok));
        assertFalse(ThorVisualAssetKey.interfaceAllowed(ThorContextIds.BATTLE, ok));
        int primary = ThorBrowserState.CONTROL_PRIMARY, back = ThorBrowserState.CONTROL_BACK;
        float[] full = ThorBrowserState.resultBounds(primary, 1140, 980, 3, false);
        assertTrue(full[0] < 570 && full[2] > 570 && full[3] < 960);
        assertArrayEquals(new float[4], ThorBrowserState.resultBounds(back, 1140, 980, 3, false), 0);
        float[] half = ThorBrowserState.resultBounds(primary, 1140, 980, 3, true);
        float[] replay = ThorBrowserState.resultBounds(back, 1140, 980, 3, true);
        assertTrue(half[2] < replay[0] && replay[2] == full[2]);
    }

    @Test public void resultCardsAreReadOnlyWithRepeatedCreaturesAndMissingArt()
    {
        String id = ThorContextIds.BATTLE_RESULT;
        int[] keys = {0, 0, 4, 4, 0, 0, 0, 0};
        String[] labels = {"Left", "Right", "3 Elves", "1 Elf", "", "", "", ""};
        int[] flags = new int[8];
        ThorBrowserState state = ThorBrowserState.copyOf(id, 0, 2, keys, labels, flags);
        assertEquals(8, state.rowCount());
        assertTrue(state.referencesCasualty(ThorVisualAssetKey.forCreature(3)));
        assertFalse(state.referencesCasualty(ThorVisualAssetKey.forCreature(4)));
        assertFalse(state.referencesCasualty(ThorVisualAssetKey.forHeroPortrait(3)));
        assertTrue(ThorVisualAssetKey.interfaceAllowed(id, ThorVisualAssetKey.forInterface(0)));
        assertEquals(ThorActionIds.NONE, ThorBrowserState.actionForControl(id, ThorBrowserState.CONTROL_FIRST_ROW));
        assertEquals(ThorActionIds.WINDOW_CONFIRM, ThorBrowserState.actionForControl(id, ThorBrowserState.CONTROL_PRIMARY));
        assertSame(ThorBrowserState.EMPTY, ThorBrowserState.copyOf(ThorContextIds.THIEVES_GUILD, 0, 1, keys, labels, flags));
        flags[2] = 1;
        assertSame(ThorBrowserState.EMPTY, ThorBrowserState.copyOf(id, 0, 1, keys, labels, flags));
        flags[2] = 0;
        labels[2] = "";
        assertSame(ThorBrowserState.EMPTY, ThorBrowserState.copyOf(id, 0, 1, keys, labels, flags));
    }

    @Test public void tacticalSnapshotBindsArtworkAndVisibleStatsToTheCurrentBattle()
    {
        int[] values = {8, 6, 0, 42, 1, 0, 0, 2, 2, 8, 3, 1, 12, -1, -1, 3, 29, 0, 0, -1, 1, 1, 1};
        String[] text = {"Attack for 20–30", "Haste", "Slow", "Archer", "Tower"};
        ThorBattlePanel panel = ThorBattlePanel.copyOf(values, text);
        values[0] = 9;
        text[1] = "stale";
        assertTrue(panel.accepts(ThorContextIds.BATTLE, 12, 12));
        assertFalse(panel.accepts(ThorContextIds.BATTLE, 11, 12));
        assertFalse(panel.accepts(ThorContextIds.BATTLE_TACTICS, 12, 12));
        assertFalse(panel.accepts(ThorContextIds.BATTLE_RESULT, 12, 12));
        assertEquals(42, panel.health());
        assertEquals(6, panel.speed());
        assertEquals(0, panel.shots());
        assertTrue(panel.defender());
        assertFalse(panel.commanding());
        assertEquals("Attack for 20–30", panel.hint());
        assertEquals("+ Haste (3)", panel.effectLabel(0));
        assertEquals("− Slow", panel.effectLabel(1));
        assertEquals("Archer", panel.name(0));
        assertEquals(29, panel.count(0));
        assertTrue(panel.defender(1));
        assertEquals(1, panel.roundOffset(1));
        assertEquals(0, panel.turnKey(1));
        assertTrue(panel.references(ThorVisualAssetKey.forCreature(8)));
        assertTrue(panel.references(ThorVisualAssetKey.forCreature(3)));
        assertTrue(panel.references(ThorVisualAssetKey.forSpellEffect(8)));
        assertFalse(panel.references(ThorVisualAssetKey.forHeroPortrait(8)));
        assertFalse(panel.references(ThorVisualAssetKey.forCreature(9)));
        assertFalse(ThorBattlePanel.EMPTY.references(panel.portrait()));
    }

    @Test public void rejectMalformedPanelsAndKeepInformationOutsideCommandTargets()
    {
        int[] data = {-1, 1, -1, 100, 0, 1, 0, 0, 0};
        String[] labels = {""};
        assertTrue(ThorBattlePanel.copyOf(data, labels).accepts(ThorContextIds.BATTLE_TACTICS, 2, 2));
        assertSame(ThorBattlePanel.EMPTY, ThorBattlePanel.copyOf(data, new String[]{null}));
        assertSame(ThorBattlePanel.EMPTY, ThorBattlePanel.copyOf(data, new String[]{new String(new char[257])}));
        for (int field : new int[]{3, 4, 5, 6, 7, 8})
        {
            int[] bad = data.clone();
            bad[field] = Integer.MAX_VALUE;
            assertSame(ThorBattlePanel.EMPTY, ThorBattlePanel.copyOf(bad, labels));
        }
        assertSame(ThorBattlePanel.EMPTY, ThorBattlePanel.copyOf(new int[]{3, 5, -1, 50, 0, 0, 0, 1, 0, 3, 2, 4},
                new String[]{"", "Invalid"}));
        for (String id : new String[]{ThorContextIds.BATTLE, ThorContextIds.BATTLE_TACTICS})
        {
            ThorPresentationLayout layout = new ThorPresentationLayout(1080, 1240, 2.3f);
            for (float fraction : new float[]{.2f, .35f, .46f, .6f})
                assertEquals(0, ThorBattleControls.controlAt(540, layout.margin + fraction * layout.contentHeight, id, layout));
        }
    }

    @Test public void versionTargetsAndBoundedAvailability()
    {
        assertArrayEquals(new int[]{1, 5, -1}, ThorExtendedCommands.encode(1, 5, -1));
        assertNull(ThorExtendedCommands.encode(2, 5, -1));
        assertNull(ThorExtendedCommands.encode(1, 6, -1));
        assertNull(ThorExtendedCommands.encode(1, 5, 0));
        assertSame(ThorExtendedCommands.EMPTY, ThorExtendedCommands.copyOf(2, new int[]{1}, new int[0]));
        assertSame(ThorExtendedCommands.EMPTY, ThorExtendedCommands.copyOf(1, null, new int[0]));
        assertSame(ThorExtendedCommands.EMPTY, ThorExtendedCommands.copyOf(1, new int[17], new int[0]));
        assertSame(ThorExtendedCommands.EMPTY, ThorExtendedCommands.copyOf(1, new int[]{1,1}, new int[0]));
        assertSame(ThorExtendedCommands.EMPTY, ThorExtendedCommands.copyOf(1, new int[]{6}, new int[0]));
        final int[] source = {1,3,4,5};
        final ThorExtendedCommands state = ThorExtendedCommands.copyOf(1, source, new int[0]);
        source[0] = 2;
        assertTrue(state.allows(1)); assertFalse(state.allows(2));
        assertEquals(Long.MIN_VALUE, ThorActionIds.maskFor(64));
        assertEquals(0, ThorActionIds.maskFor(65));
    }

    @Test public void autoStateAndLegacyControlsStaySeparate()
    {
        final ThorExtendedCommands running = ThorExtendedCommands.copyOf(1, new int[]{2}, new int[]{1});
        assertEquals(2, ThorBattleControls.command(3, running));
        assertTrue(ThorBattleControls.enabled(ThorContextIds.BATTLE, 3, 0, running));
        final ThorExtendedCommands unstoppable = ThorExtendedCommands.copyOf(1, new int[0], new int[]{1});
        assertEquals(2, ThorBattleControls.command(3, unstoppable));
        assertFalse(ThorBattleControls.enabled(ThorContextIds.BATTLE, 3, 0, unstoppable));
        assertEquals(1, ThorBattleControls.command(3, ThorExtendedCommands.EMPTY));
        assertEquals(9, ThorBattleControls.legacy(ThorContextIds.BATTLE, 1));
        assertEquals(10, ThorBattleControls.legacy(ThorContextIds.BATTLE, 2));
        assertEquals(11, ThorBattleControls.legacy(ThorContextIds.BATTLE_TACTICS, 1));
        assertEquals(12, ThorBattleControls.legacy(ThorContextIds.BATTLE_TACTICS, 2));
        assertFalse(ThorBattleControls.enabled(ThorContextIds.BATTLE_TACTICS, 3, -1L, running));
        assertFalse(ThorBattleControls.enabled(ThorContextIds.UNKNOWN, 1, -1L, running));
        assertEquals(0, ThorBattleControls.legacy(ThorContextIds.BATTLE, 3));
    }

    @Test public void sixTouchSizedButtonsUseTheSameHitGeometry()
    {
        final ThorPresentationLayout layout = new ThorPresentationLayout(1080,1240,2.3f);
        for (int control = 1; control <= 6; ++control)
        {
            final float[] b = ThorBattleControls.bounds(control, ThorContextIds.BATTLE, layout);
            assertTrue((b[2]-b[0])/2.3f >= 48);
            assertTrue((b[3]-b[1])/2.3f >= 48);
            assertEquals(control, ThorBattleControls.controlAt((b[0]+b[2])/2, (b[1]+b[3])/2,
                    ThorContextIds.BATTLE, layout));
        }
        assertEquals(0, ThorBattleControls.controlAt(0,0, ThorContextIds.BATTLE, layout));
    }

    @Test public void gesturesRejectStaleCrossContextDuplicateAndRecreatedInput()
    {
        final ThorControlGesture tap = new ThorControlGesture(0);
        tap.begin(ThorContextIds.BATTLE,4,7,1,0,true);
        assertFalse(tap.finish(ThorContextIds.BATTLE,4,1,0,8,1,true,true));
        tap.begin(ThorContextIds.BATTLE,4,7,1,0,true);
        assertFalse(tap.finish(ThorContextIds.UNKNOWN,4,1,0,7,1,true,true));
        tap.begin(ThorContextIds.BATTLE,4,7,1,0,true);
        assertFalse(tap.finish(ThorContextIds.BATTLE,4,1,0,7,2,true,true));
        tap.begin(ThorContextIds.BATTLE,4,7,1,0,true); tap.cancel();
        assertFalse(tap.finish(ThorContextIds.BATTLE,4,1,0,7,1,true,true));
        tap.begin(ThorContextIds.BATTLE,4,7,1,0,true);
        assertFalse(tap.finish(ThorContextIds.BATTLE,4,2,0,7,1,true,true));
        tap.begin(ThorContextIds.BATTLE,4,7,1,0,true);
        assertTrue(tap.finish(ThorContextIds.BATTLE,4,1,0,7,1,true,true));
        assertFalse(tap.finish(ThorContextIds.BATTLE,4,1,0,7,1,true,true));
    }

    @Test public void commandFeedbackRequiresNativeAcceptanceAndLiveSession()
    {
        final ThorHapticState haptic = new ThorHapticState(true);
        haptic.updateContext(7, ThorContextIds.BATTLE);
        assertFalse(haptic.accept(7,7,-1,1,true));
        haptic.registerSubmission(7,-1);
        final long token = haptic.peekSubmissionToken(7,-1);
        assertTrue(haptic.accept(7,7,-1,token,true));
        assertFalse(haptic.accept(7,7,-1,token,true));
        haptic.registerSubmission(7,-2); haptic.resetTransientState();
        assertFalse(haptic.accept(7,7,-2,token,true));
        assertFalse(ThorHapticState.isEligible(ThorContextIds.BATTLE,-6));
        assertFalse(ThorHapticState.isEligible(ThorContextIds.BATTLE_TACTICS,-1));
    }
}
