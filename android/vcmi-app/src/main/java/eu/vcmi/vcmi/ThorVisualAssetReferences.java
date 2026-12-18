package eu.vcmi.vcmi;

/** Checks that a decorative asset belongs to the currently accepted context revision. */
final class ThorVisualAssetReferences
{
    private long revision = -1L;
    private String contextId = ThorContextIds.UNKNOWN;
    private long heroPortraitAssetKey;

    void updateContext(final long revision, final String contextId, final long heroPortraitAssetKey)
    {
        this.revision = revision;
        this.contextId = contextId == null ? ThorContextIds.UNKNOWN : contextId;
        this.heroPortraitAssetKey = (ThorContextIds.ADVENTURE_MAP.equals(this.contextId)
                || ThorContextIds.HERO_WINDOW.equals(this.contextId))
                && ThorVisualAssetKey.isHeroPortrait(heroPortraitAssetKey) ? heroPortraitAssetKey : 0L;
    }

    boolean references(final long revision, final long key, final ThorHeroMeetingArmies armies,
                       final ThorHeroMeetingArtifacts artifacts, final ThorRecruitmentState recruitment,
                       final ThorHeroManagement heroManagement)
    {
        if (revision != this.revision || !ThorVisualAssetKey.isValid(key))
            return false;
        if (ThorVisualAssetKey.interfaceAllowed(contextId, key)) return true;
        if ((ThorContextIds.ADVENTURE_MAP.equals(contextId) || ThorContextIds.HERO_WINDOW.equals(contextId))
                && key == heroPortraitAssetKey)
            return true;
        if (ThorContextIds.HERO_MEETING.equals(contextId) && armies != null)
        {
            for (final long referenced : armies.heroPortraitAssetKeys)
                if (referenced == key)
                    return true;
            for (final long referenced : armies.visualAssetKeys)
                if (referenced == key)
                    return true;
        }
        if (ThorContextIds.HERO_MEETING.equals(contextId) && artifacts != null)
            for (final long referenced : artifacts.visualAssetKeys)
                if (referenced == key)
                    return true;
        if (ThorContextIds.HERO_WINDOW.equals(contextId) && heroManagement != null
                && heroManagement.heroId >= 0)
        {
            for (final long referenced : heroManagement.creatureVisualAssetKeys)
                if (referenced == key)
                    return true;
            for (final long referenced : heroManagement.artifactVisualAssetKeys)
                if (referenced == key)
                    return true;
        }
        if ((ThorContextIds.TOWN_RECRUITMENT_QUICK.equals(contextId)
                || ThorContextIds.TOWN_RECRUITMENT_DWELLING.equals(contextId)
                || ThorContextIds.ADVENTURE_RECRUITMENT.equals(contextId))
                && recruitment != null && recruitment.revision == revision)
            for (final long referenced : recruitment.visualAssetKeys())
                if (referenced == key)
                    return true;
        return false;
    }

    boolean references(final long revision, final long key, final ThorHeroMeetingArmies armies,
                       final ThorHeroMeetingArtifacts artifacts)
    {
        return references(revision, key, armies, artifacts, ThorRecruitmentState.EMPTY, ThorHeroManagement.EMPTY);
    }
}
