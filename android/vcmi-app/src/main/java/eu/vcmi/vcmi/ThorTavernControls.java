package eu.vcmi.vcmi;

/** Local control IDs never overlap the four published-row control IDs. */
final class ThorTavernControls
{
    static final int OFFERS = 1, DETAILS = 2, INVITATIONS = 3, RUMOR = 4;
    static final int PREVIOUS = 5, NEXT = 6, RECRUIT = 7, GUILD = 8, CLOSE = 9;
    static final int REVIEW = 10, BACK = 11, RANDOM = 12, CONFIRM = 13;
    static final int ROW_FIRST = 100, ROW_LAST = 103, PAGE_SIZE = 4, TEXT_PAGE = 160;

    static int count(ThorTavernState state, int tab)
    {
        int count = 0, flag = tab == INVITATIONS ? 2 : 1;
        for (int row = 0; row < state.count(); ++row) if ((state.flags(row) & flag) != 0) ++count;
        return count;
    }
    static int row(ThorTavernState state, int tab, int page, int control)
    {
        if ((tab != OFFERS && tab != INVITATIONS) || control < ROW_FIRST || control > ROW_LAST || page < 0) return -1;
        if (tab == OFFERS)
        {
            if (page != 0 || control > ROW_FIRST + 1) return -1;
            for (int i = 0; i < state.count(); ++i) if (state.position(i) == control - ROW_FIRST) return i;
            return -1;
        }
        long target = (long) page * PAGE_SIZE + control - ROW_FIRST;
        int flag = tab == INVITATIONS ? 2 : 1;
        for (int row = 0; row < state.count(); ++row)
            if ((state.flags(row) & flag) != 0 && target-- == 0) return row;
        return -1;
    }
    static String text(ThorTavernState state, int tab)
    {
        if (tab == RUMOR) return state.rumor();
        for (int row = 0; row < state.count(); ++row) if (state.id(row) == state.selected()) return state.details(row);
        return "";
    }
    static int skillPages(ThorTavernState state)
    {
        int row = state.find(state.selected());
        return row < 0 ? 0 : Math.max(1, (state.skillCount(row) + PAGE_SIZE - 1) / PAGE_SIZE);
    }
    static int pages(ThorTavernState state, int tab)
    {
        if (tab == OFFERS || tab == INVITATIONS) return Math.max(1, (count(state, tab) + PAGE_SIZE - 1) / PAGE_SIZE);
        String text = text(state, tab);
        int length = text.codePointCount(0, text.length());
        int textPages = Math.max(1, (length + TEXT_PAGE - 1) / TEXT_PAGE);
        if (tab == DETAILS) return skillPages(state) + (length > TEXT_PAGE ? textPages : 0);
        return textPages;
    }
    static String pageText(ThorTavernState state, int tab, int page)
    {
        String text = text(state, tab);
        int total = text.codePointCount(0, text.length());
        int start = text.offsetByCodePoints(0, (int) Math.min(total, Math.max(0L, (long) page * TEXT_PAGE)));
        int end = text.offsetByCodePoints(start, Math.min(TEXT_PAGE, text.codePointCount(start, text.length())));
        return text.substring(start, end);
    }
    static int command(int control, int tab)
    {
        if (control >= ROW_FIRST && control <= ROW_LAST)
            return tab == INVITATIONS ? ThorExtendedCommands.TAVERN_INVITE : ThorExtendedCommands.TAVERN_SELECT;
        if (control == RECRUIT && tab == CONFIRM) return ThorExtendedCommands.TAVERN_RECRUIT;
        if (tab == INVITATIONS && control == RANDOM) return ThorExtendedCommands.TAVERN_INVITE;
        if (tab == INVITATIONS && (control == PREVIOUS || control == NEXT)) return ThorExtendedCommands.TAVERN_PAGE;
        if (control == GUILD) return ThorExtendedCommands.TAVERN_GUILD;
        if (control == CLOSE) return ThorExtendedCommands.TAVERN_CLOSE;
        return 0;
    }
    static int target(ThorTavernState state, int tab, int page, int control)
    {
        if (tab == INVITATIONS && (control == PREVIOUS || control == NEXT))
            return page + (control == NEXT ? 1 : -1);
        int row = row(state, tab, page, control);
        return row < 0 ? -1 : state.id(row);
    }
    static boolean enabled(ThorTavernState state, int tab, int page, int control)
    {
        if (state == ThorTavernState.EMPTY) return false;
        if (tab == CONFIRM) return control == BACK || control == RECRUIT && state.allows(ThorExtendedCommands.TAVERN_RECRUIT, -1);
        if (control == REVIEW) return state.allows(ThorExtendedCommands.TAVERN_RECRUIT, -1);
        if (control == RECRUIT || control == BACK) return false;
        if (control == INVITATIONS) return count(state, INVITATIONS) > 0;
        if (control == DETAILS) return state.selected() >= 0;
        if (control >= OFFERS && control <= RUMOR) return true;
        if (control >= ROW_FIRST && control <= ROW_LAST && row(state, tab, page, control) < 0) return false;
        if (control == PREVIOUS) return page > 0;
        if (control == NEXT) return page + 1 < pages(state, tab);
        return state.allows(command(control, tab), target(state, tab, page, control));
    }
    static float[] bounds(int control, ThorPresentationLayout layout, int tab)
    {
        float left = layout.margin + layout.bevel * 3, width = layout.right - layout.bevel * 3 - left;
        float top = layout.margin, height = layout.contentHeight;
        if (tab == CONFIRM)
        {
            if (control != BACK && control != RECRUIT) return null;
            float x = left + (control == BACK ? 0 : width * .68f);
            return new float[]{x, top + height * .87f, x + width * .32f, top + height * .97f};
        }
        if (control == REVIEW) return new float[]{left, top + height * .87f, left + width * .32f, top + height * .97f};
        if (control == RANDOM && tab == INVITATIONS)
            return new float[]{left + width * .26f, top + height * .75f, left + width * .74f, top + height * .84f};
        if (control >= OFFERS && control <= RUMOR)
        {
            float x = left + (control - OFFERS) * width / 4;
            return new float[]{x, top + height * .17f, x + width * .24f, top + height * .27f};
        }
        if (control >= ROW_FIRST && control <= ROW_LAST)
        {
            if (tab == OFFERS && control <= ROW_FIRST + 1)
            {
                float x = left + (control - ROW_FIRST) * width * .51f;
                return new float[]{x, top + height * .29f, x + width * .49f, top + height * .705f};
            }
            if (tab != INVITATIONS) return null;
            float y = top + height * (.29f + (control - ROW_FIRST) * .105f);
            return new float[]{left, y, left + width, y + height * .095f};
        }
        if (tab != OFFERS && (control == PREVIOUS || control == NEXT))
        {
            float x = left + (control == PREVIOUS ? 0 : width * .76f);
            return new float[]{x, top + height * .75f, x + width * .24f, top + height * .84f};
        }
        if (control >= GUILD && control <= CLOSE)
        {
            float x = left + (control - RECRUIT) * width / 3;
            return new float[]{x, top + height * .87f, x + width * .32f, top + height * .97f};
        }
        return null;
    }
    static int at(float x, float y, ThorPresentationLayout layout, int tab)
    {
        for (int control = OFFERS; control <= RANDOM; ++control) if (inside(x, y, bounds(control, layout, tab))) return control;
        if (tab == OFFERS || tab == INVITATIONS)
            for (int control = ROW_FIRST; control <= ROW_LAST; ++control) if (inside(x, y, bounds(control, layout, tab))) return control;
        return 0;
    }
    private static boolean inside(float x, float y, float[] b)
    { return b != null && x >= b[0] && y >= b[1] && x < b[2] && y < b[3]; }
}
