package eu.vcmi.vcmi;

/** Stable type-specific key shared by native and Android visual-asset caches. */
final class ThorVisualAssetKey
{
    static final int CREATURE_KIND = 1;
    static final int ARTIFACT_KIND = 2;
    static final int HERO_KIND = 3;
    static final int TOWN_KIND = 6;
    static final int RESULT_OK = 16;
    static final int EFFECT_KIND = 4;
    static final int MAX_VISUAL_KEYS = 64;

    private ThorVisualAssetKey()
    {
    }

    static long forBuilding(int faction, int id)
    {
        return faction >= 0 && faction < 32768 && id >= 0 && id < 65536 ? encode(8, faction * 65536 + id) : 0;
    }

    static long forTavernPortrait(int id) { return encode(10, id); }
    static long forSecondarySkill(int frame) { return encode(11, frame); }

    static long forResource(int id) { return encode(9, id); }

    static long forService(int faction, int service)
    {
        int count = ThorTownServices.SERVICE_COUNT;
        if (service < 0 || service >= count || faction < 0 || faction > (Integer.MAX_VALUE - count + 1) / count)
            return 0;
        return encode(7, faction * count + service);
    }

    static long forTown(int frame)
    {
        return encode(TOWN_KIND, frame);
    }

    static long forCreature(final int creatureId)
    {
        return encode(CREATURE_KIND, creatureId);
    }

    static long forArtifactType(final int artifactTypeId)
    {
        return encode(ARTIFACT_KIND, artifactTypeId);
    }

    static long forHeroPortrait(final int portraitSourceHeroTypeId)
    {
        return encode(HERO_KIND, portraitSourceHeroTypeId);
    }

    static long forSpellEffect(int id)
    {
        return encode(EFFECT_KIND, id);
    }

    static long forInterface(int id)
    {
        return id >= 0 && id <= RESULT_OK ? encode(5, id) : 0;
    }

    static boolean interfaceAllowed(String context, long key)
    {
        if (!isValid(key) || key >>> 56 != 5) return false;
        int id = typeId(key);
        if (ThorContextIds.TOWN_WINDOW.equals(context)) return id == 0;
        if (ThorContextIds.ADVENTURE_MAP.equals(context)) return id <= 7;
        if (ThorBattleControls.isBattle(context)) return id == 0 || (id >= 8 && id < RESULT_OK);
        if (ThorContextIds.BATTLE_RESULT.equals(context)) return id == 0 || id == RESULT_OK;
        return ThorContextIds.SPELLBOOK.equals(context) && id == 0;
    }

    private static long encode(final int kind, final int typeId)
    {
        return typeId < 0 ? 0L : (((long) kind) << 56) | ((long) typeId + 1L);
    }

    static boolean isValid(final long key)
    {
        final int kind = (int) (key >>> 56);
        final long typeIdPlusOne = key & 0xffffffffL;
        final long reserved = (key >>> 32) & 0xffffffL;
        return (kind == 10 || kind == 11 || kind == 8 || kind == 9 || kind == 7 || kind == TOWN_KIND || kind == CREATURE_KIND || kind == ARTIFACT_KIND || kind == HERO_KIND || kind == EFFECT_KIND
                || kind == 5 && typeIdPlusOne <= RESULT_OK + 1)
                && typeIdPlusOne > 0 && typeIdPlusOne <= ((long) Integer.MAX_VALUE + 1L) && reserved == 0;
    }

    static boolean isCreature(final long key)
    {
        return isValid(key) && (int) (key >>> 56) == CREATURE_KIND;
    }

    static boolean isArtifact(final long key)
    {
        return isValid(key) && (int) (key >>> 56) == ARTIFACT_KIND;
    }

    static boolean isHeroPortrait(final long key)
    {
        return isValid(key) && (int) (key >>> 56) == HERO_KIND;
    }

    static int typeId(final long key)
    {
        return isValid(key) ? (int) ((key & 0xffffffffL) - 1L) : -1;
    }
}
