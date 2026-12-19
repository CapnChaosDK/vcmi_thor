package eu.vcmi.vcmi;

/** Fractions of the bounded lower-display frame, shared by rendering and hit testing. */
final class ThorAdventureLayout
{
    static final float DIVIDER = 0.23f;
    static final float TITLE = 0.09f;
    static final float STATUS = 0.18f;
    static final float TAB_END = 0.13f;
    static final float CONTENT_START = 0.20f;
    static final int HERO_COLUMNS = 2;
    static final int HERO_ROWS = (ThorHeroRoster.MAX_HEROES + HERO_COLUMNS - 1) / HERO_COLUMNS;
    static final int TOWN_ROWS_PER_PAGE = 5;

    // A paged roster keeps the same targets on its last, possibly partial, page.
    static float townRowHeight(int towns, float available, float gap, float navigation, float frameHeight)
    {
        if (towns <= 0) return 0f;
        int rows = Math.min(towns, TOWN_ROWS_PER_PAGE);
        float footer = towns > TOWN_ROWS_PER_PAGE ? navigation + gap : 0f;
        return Math.max(0f, Math.min(frameHeight * .34f, (available - footer - gap * (rows - 1)) / rows));
    }

    private ThorAdventureLayout()
    {
    }
}
