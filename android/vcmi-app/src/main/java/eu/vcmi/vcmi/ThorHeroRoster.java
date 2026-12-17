package eu.vcmi.vcmi;

final class ThorHeroRoster
{
    static final int MAX_HEROES = 8; // GameConstants::MAX_HEROES_PER_PLAYER
    static final ThorHeroRoster EMPTY = new ThorHeroRoster(new int[0], new String[0], new int[0], new int[0], new int[0], new long[0], new int[0]);

    final int[] ids;
    final String[] names;
    final int[] movement;
    final int[] maximum;
    final int[] flags;
    final long[] portraits;
    final int[] mana; // Current and maximum in roster order.

    private ThorHeroRoster(final int[] ids, final String[] names, final int[] movement,
                           final int[] maximum, final int[] flags, final long[] portraits, final int[] mana)
    {
        this.ids = ids;
        this.names = names;
        this.movement = movement;
        this.maximum = maximum;
        this.flags = flags;
        this.portraits = portraits;
        this.mana = mana;
    }

    boolean referencesPortrait(long key)
    {
        if (ThorVisualAssetKey.isHeroPortrait(key))
            for (long portrait : portraits)
                if (portrait == key)
                    return true;
        return false;
    }

    static ThorHeroRoster copyOf(int[] ids, String[] names, int[] movement, int[] maximum, int[] flags,
                                 long[] portraits, int[] mana)
    {
        if (ids == null || names == null || movement == null || maximum == null || flags == null
                || portraits == null || mana == null || ids.length != portraits.length || mana.length != ids.length * 2
                || ids.length > MAX_HEROES || ids.length != names.length || ids.length != movement.length
                || ids.length != maximum.length || ids.length != flags.length)
            return EMPTY;
        for (int index = 0; index < ids.length; ++index)
            if (ids[index] < 0 || names[index] == null)
                return EMPTY;
        long[] keys = portraits.clone();
        for (int i = 0; i < keys.length; ++i)
            if (!ThorVisualAssetKey.isHeroPortrait(keys[i]))
                keys[i] = 0;
        return new ThorHeroRoster(ids.clone(), names.clone(), movement.clone(), maximum.clone(), flags.clone(),
                keys, mana.clone());
    }
}
