package eu.vcmi.vcmi;

final class ThorTownRoster
{
    static final int MAX_TOWNS = 64;
    static final ThorTownRoster EMPTY = new ThorTownRoster(new int[0], new String[0], new int[0], new String[0], new int[0]);

    final int[] ids;
    final String[] names;
    final int[] flags;
    final String[] factions;
    private final int[] cards;
    private static final int STRIDE = 4;

    long icon(int row) { return ThorVisualAssetKey.forTown(cards[row * STRIDE]); }
    long visitor(int row) { return ThorVisualAssetKey.forHeroPortrait(cards[row * STRIDE + 1]); }
    long garrison(int row) { return ThorVisualAssetKey.forHeroPortrait(cards[row * STRIDE + 2]); }
    int built(int row) { return cards[row * STRIDE + 3]; }

    boolean references(long key)
    {
        if (key == 0) return false;
        for (int i = 0; i < ids.length; ++i)
            if (icon(i) == key || visitor(i) == key || garrison(i) == key) return true;
        return false;
    }

    // Row indexes, the separate Enter button and footer controls never share IDs.
    static final int ENTER = MAX_TOWNS;
    static final int PREVIOUS = ENTER + 1;
    static final int NEXT = ENTER + 2;
    static final int FIRST_TAB = ENTER + 3;

    int controlAtRow(int row, boolean enterArea, boolean selectable, ThorExtendedCommands commands)
    {
        if (row < 0 || row >= ids.length) return -1;
        if (enterArea) return canEnter(row, commands) ? ENTER : -1;
        return selectable ? row : -1;
    }

    boolean canEnter(int row, ThorExtendedCommands commands)
    {
        return row >= 0 && row < ids.length && flags[row] == 1 && commands.allows(ThorExtendedCommands.ENTER_TOWN);
    }

    private ThorTownRoster(final int[] ids, final String[] names, final int[] flags,
                           final String[] factions, final int[] cards)
    {
        this.ids = ids;
        this.names = names;
        this.flags = flags;
        this.factions = factions;
        this.cards = cards;
    }

    static ThorTownRoster copyOf(final int[] ids, final String[] names, final int[] flags,
                           final String[] factions, final int[] cards)
    {
        if (ids == null || names == null || flags == null || ids.length > MAX_TOWNS
                || factions == null || cards == null || factions.length != ids.length || cards.length != STRIDE * ids.length
                || ids.length != names.length || ids.length != flags.length)
            return EMPTY;
        boolean selected = false;
        for (int index = 0; index < ids.length; ++index)
        {
            if (ids[index] < 0 || names[index] == null || factions[index] == null
                    || flags[index] < 0 || flags[index] > 1 || (selected && flags[index] == 1)
                    || cards[index * STRIDE + 3] < 0)
                return EMPTY;
            selected |= flags[index] == 1;
            for (int prior = 0; prior < index; ++prior)
                if (ids[prior] == ids[index]) return EMPTY;
        }
        return new ThorTownRoster(ids.clone(), names.clone(), flags.clone(), factions.clone(), cards.clone());
    }
}
