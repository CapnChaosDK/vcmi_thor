package eu.vcmi.vcmi;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ThorTownManagementTest
{
    private static final int[] EMPTY_IDS = {-1, -1, -1, -1, -1, -1, -1};
    private static final int[] EMPTY_COUNTS = {0, 0, 0, 0, 0, 0, 0};
    private static final String[] EMPTY_NAMES = {"", "", "", "", "", "", ""};

    @Test
    public void shortRostersUseFreeSpaceAndPagedRostersKeepStableTargets()
    {
        for (float height : new float[]{720f, 1080f, 1240f})
        {
            float available = height * .60f;
            float gap = 8f;
            float nav = 80f;
            assertEquals(0f, ThorAdventureLayout.townRowHeight(0, available, gap, nav, height), .01f);
            float single = ThorAdventureLayout.townRowHeight(1, available, gap, nav, height);
            float pair = ThorAdventureLayout.townRowHeight(2, available, gap, nav, height);
            float five = ThorAdventureLayout.townRowHeight(5, available, gap, nav, height);
            assertTrue(single > pair && pair > five);
            assertEquals(available, pair * 2 + gap, .01f);
            assertEquals(available, five * 5 + gap * 4, .01f);
            for (int count = 6; count <= ThorTownRoster.MAX_TOWNS; ++count)
            {
                float row = ThorAdventureLayout.townRowHeight(count, available, gap, nav, height);
                assertEquals(available, row * 5 + gap * 5 + nav, .01f);
            }
        }
    }

    @Test
    public void townEntryUsesOnlyTheSelectedCardAndItsStableId()
    {
        int[] cards = {2, 5, -1, 0, 7, -1, 9, 1};
        int[] ids = {101, 305};
        String[] names = {"A", "B"};
        String[] factions = {"Castle", "Rampart"};
        ThorTownRoster towns = ThorTownRoster.copyOf(ids, names, new int[]{0, 1}, factions, cards);
        ThorExtendedCommands commands = ThorExtendedCommands.copyOf(1, new int[]{40}, new int[0]);
        cards[7] = 0;
        ids[1] = 7;
        assertEquals(1, towns.built(1));
        assertTrue(towns.references(ThorVisualAssetKey.forTown(7)));
        assertTrue(towns.references(ThorVisualAssetKey.forHeroPortrait(9)));
        assertFalse(towns.references(ThorVisualAssetKey.forCreature(7)));
        assertFalse(towns.canEnter(0, commands));
        assertFalse(towns.canEnter(1, ThorExtendedCommands.EMPTY));
        assertTrue(towns.canEnter(1, commands));
        assertEquals(0, towns.controlAtRow(0, false, true, commands));
        assertEquals(-1, towns.controlAtRow(0, true, true, commands));
        assertEquals(-1, towns.controlAtRow(1, false, false, commands));
        assertEquals(ThorTownRoster.ENTER, towns.controlAtRow(1, true, false, commands));
        assertEquals(-1, towns.controlAtRow(ThorTownRoster.NEXT, false, true, commands));
        assertEquals(-1, towns.controlAtRow(1, true, true, ThorExtendedCommands.EMPTY));
        assertArrayEquals(new int[]{1, 40, 305},
                ThorExtendedCommands.encode(1, ThorExtendedCommands.ENTER_TOWN, towns.ids[1]));
        assertSame(null, ThorExtendedCommands.encode(1, ThorExtendedCommands.ENTER_TOWN, -1));
        assertSame(ThorTownRoster.EMPTY, ThorTownRoster.copyOf(ids, names, new int[]{1, 1}, factions, cards));
        assertSame(ThorTownRoster.EMPTY, ThorTownRoster.copyOf(ids, names, new int[]{0, 1}, factions, new int[7]));
        assertSame(ThorTownRoster.EMPTY, ThorTownRoster.copyOf(new int[]{7, 7}, names, new int[]{0, 1}, factions, cards));
    }

    @Test
    public void copiesTwoBoundedArmiesAndRejectsMalformedLayouts()
    {
        final int[] ids = {1, -1, -1, -1, -1, -1, -1};
        final int[] counts = {12, 0, 0, 0, 0, 0, 0};
        final String[] names = {"Pikemen", "", "", "", "", "", ""};
        final ThorTownManagement town = ThorTownManagement.copyOf(8, 9, 10, "Hero", true,
                ids, counts, names, EMPTY_IDS, EMPTY_COUNTS, EMPTY_NAMES, 3, 0, new int[7]);
        assertTrue(town.complete());
        assertTrue(town.locallyControllable);
        assertTrue(town.references(ThorVisualAssetKey.forCreature(1)));
        assertTrue(town.references(ThorVisualAssetKey.forService(0, ThorTownServices.SHIPYARD)));
        assertFalse(town.references(ThorVisualAssetKey.forService(1, ThorTownServices.HALL)));
        assertEquals(0, ThorVisualAssetKey.forService(0, ThorTownServices.SERVICE_COUNT));
        assertEquals(0, ThorVisualAssetKey.forService(Integer.MAX_VALUE, 0));
        ids[0] = 3;
        assertEquals(1, town.garrisonCreatureIds[0]);
        assertEquals(12, town.garrisonCounts[0]);
        assertEquals("Pikemen", town.garrisonNames[0]);

        assertSame(ThorTownManagement.EMPTY, ThorTownManagement.copyOf(8, 9, 10, "Hero", true,
                new int[6], new int[7], new String[7], EMPTY_IDS, EMPTY_COUNTS, EMPTY_NAMES, 3, 0, new int[7]));
        assertSame(ThorTownManagement.EMPTY, ThorTownManagement.copyOf(8, 9, 10, "Hero", true,
                new int[]{1, -1, -1, -1, -1, -1, -1}, new int[7], names,
                EMPTY_IDS, EMPTY_COUNTS, EMPTY_NAMES, 3, 0, new int[7]));
        assertSame(ThorTownManagement.EMPTY, ThorTownManagement.copyOf(8, 9, 10, "Hero", true,
                new int[]{-2, -1, -1, -1, -1, -1, -1}, EMPTY_COUNTS, EMPTY_NAMES,
                EMPTY_IDS, EMPTY_COUNTS, EMPTY_NAMES, 3, 0, new int[7]));
        assertSame(ThorTownManagement.EMPTY, ThorTownManagement.copyOf(8, 9, -1, "", false,
                new int[7], new int[7], new String[7], ids, counts, names, 3, 0, new int[7]));
    }

    @Test
    public void absentVisitorProducesEmptyArmyAndDisablesTransferOwnership()
    {
        final ThorTownManagement town = ThorTownManagement.copyOf(8, 9, -1, "", true,
                EMPTY_IDS, EMPTY_COUNTS, EMPTY_NAMES, EMPTY_IDS, EMPTY_COUNTS, EMPTY_NAMES, 3, 0, new int[7]);
        assertTrue(town.complete());
        assertFalse(town.locallyControllable);
        assertArrayEquals(EMPTY_IDS, town.visitingCreatureIds);
    }

    @Test
    public void armyPairEncodingSeparatesDirectionAndRejectsOverflow()
    {
        assertEquals(1, ThorTownArmyPair.encode(false, 0, false, 1));
        assertEquals(97, ThorTownArmyPair.encode(false, 6, true, 6));
        assertEquals(98, ThorTownArmyPair.encode(true, 0, false, 0));
        assertEquals(194, ThorTownArmyPair.encode(true, 6, true, 5));
        assertEquals(-1, ThorTownArmyPair.encode(false, -1, false, 0));
        assertEquals(-1, ThorTownArmyPair.encode(false, 0, true, 7));
        assertEquals(-1, ThorTownArmyPair.encode(false, 0, false, 0));
    }
}
