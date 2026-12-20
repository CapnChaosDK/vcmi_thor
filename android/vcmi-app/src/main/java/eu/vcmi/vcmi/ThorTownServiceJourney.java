package eu.vcmi.vcmi;

import java.util.Arrays;
import java.util.function.IntUnaryOperator;

/** Local list/level/detail navigation and one-shot revision/session-bound input. */
final class ThorTownServiceJourney
{
    static final int PREVIOUS = 3, NEXT = 4, ACT = 5, LIST = 6, CLOSE = 7,
            LEVEL_FIRST = 10, LEVEL_LAST = 15, ROW_FIRST = 100, ROW_LAST = 103;
    static final int PAGE_SIZE = 4;
    private final ThorControlGesture gesture = new ThorControlGesture(0);
    ThorTownServiceState state = ThorTownServiceState.EMPTY;
    int level, page, selected = -1, textPage;
    private int owner = -1, kind, textPages = 1;
    boolean submitted, reviewing;
    private long purchaseReleaseTime = -1;
    private static final long PURCHASE_REPEAT_MS = 600;

    void recordPurchaseRelease(long time) { purchaseReleaseTime = time; }

    boolean suppressPurchaseRepeat(long time, boolean atPurchasePosition, boolean returningFromPurchase)
    {
        if (purchaseReleaseTime < 0) return false;
        long elapsed = time - purchaseReleaseTime;
        if (!atPurchasePosition || elapsed < 0 || elapsed > PURCHASE_REPEAT_MS)
        {
            purchaseReleaseTime = -1;
            return false;
        }
        // Keep suppressing repeats until the original Buy release times out.
        return returningFromPurchase;
    }

    void cancelInput() { gesture.cancel(); }
    void cancel() { cancelInput(); submitted = reviewing = false; }
    void withdraw() { cancel(); state = ThorTownServiceState.EMPTY; }
    void reset() { withdraw(); level = page = textPage = kind = 0; textPages = 1; selected = owner = -1; }
    void update(ThorTownServiceState next)
    {
        cancel();
        if (next == ThorTownServiceState.EMPTY || kind != next.kind() || owner != next.owner()) reset();
        state = next;
        kind = next.kind(); owner = next.owner();
        if (state.kind() == ThorTownServiceState.BLACKSMITH) selected = state.id(0);
        if (selectedRow() < 0)
        {
            if (selected >= 0 || count() != 0) textPage = 0;
            selected = -1;
        }
        page = Math.min(page, pages() - 1);
    }
    int selectedRow()
    {
        for (int row = 0; row < state.count(); ++row) if (state.id(row) == selected) return row;
        return -1;
    }
    int count()
    {
        int count = 0;
        for (int row = 0; row < state.count(); ++row) if (level == 0 || state.level(row) == level) ++count;
        return count;
    }
    int pages() { return Math.max(1, (count() + PAGE_SIZE - 1) / PAGE_SIZE); }
    int row(int control)
    {
        if (control < ROW_FIRST || control > ROW_LAST || page < 0 || page >= pages() || selected >= 0) return -1;
        int index = page * PAGE_SIZE + control - ROW_FIRST;
        for (int row = 0; row < state.count(); ++row)
            if ((level == 0 || state.level(row) == level) && index-- == 0) return row;
        return -1;
    }
    String details()
    {
        int row = selectedRow();
        if (row < 0) return state.summary().replaceAll("\\s+", " ");
        String text = state.details(row).trim();
        // The native spell popup uses a highlighted heading already shown on the card.
        String heading = "{" + state.name(row) + "}";
        if (state.kind() == ThorTownServiceState.GUILD && text.startsWith(heading))
            text = text.substring(heading.length()).trim();
        return text.replaceAll("\\s+", " ");
    }
    int textPages() { return textPages; }

    void setTextPages(int measuredPages)
    {
        textPages = Math.max(1, measuredPages);
        textPage = Math.min(textPage, textPages - 1);
    }

    /** Page starts and a final sentinel at the end of the last rendered line. */
    static int[] textPageLines(int lineCount, float height, IntUnaryOperator lineTop)
    {
        int[] starts = new int[Math.max(2, lineCount + 1)];
        int pages = 0;
        for (int line = 1; line < lineCount; ++line)
        {
            int start = starts[pages];
            if (lineTop.applyAsInt(line + 1) - lineTop.applyAsInt(start) > height)
                starts[++pages] = line;
        }
        starts[++pages] = lineCount;
        return Arrays.copyOf(starts, pages + 1);
    }

    int command() { return state.kind() == ThorTownServiceState.BLACKSMITH ? ThorExtendedCommands.BLACKSMITH_BUY : ThorExtendedCommands.GUILD_RESEARCH; }
    boolean enabled(int control)
    {
        if (state == ThorTownServiceState.EMPTY || submitted) return false;
        if (control >= ROW_FIRST && control <= ROW_LAST) return row(control) >= 0;
        if (control >= LEVEL_FIRST && control <= LEVEL_LAST)
            return state.kind() == ThorTownServiceState.GUILD && selected < 0 && level != control - LEVEL_FIRST;
        switch (control)
        {
            case PREVIOUS: return selected >= 0 || count() == 0 ? textPage > 0 : page > 0;
            case NEXT: return selected >= 0 || count() == 0 ? textPage + 1 < textPages() : page + 1 < pages();
            case ACT: return reviewing || selected >= 0 && state.allows(command(), selected);
            case LIST: return state.kind() == ThorTownServiceState.BLACKSMITH ? reviewing
                    && state.allows(command(), selected) : selected >= 0;
            case CLOSE: return state.allows(ThorExtendedCommands.SERVICE_CLOSE, -1);
            default: return false;
        }
    }
    void begin(int control, long revision, long session, int pointer, int pointers)
    { gesture.begin(state.context(), control, revision, session, pointer, pointers == 1 && revision == state.revision && enabled(control)); }

    int[] release(int control, long revision, long session, int pointer, int pointers, boolean current)
    {
        if (!gesture.finish(state.context(), control, pointers, pointer, revision, session,
                revision == state.revision && enabled(control), current)) return null;
        if (control >= ROW_FIRST && control <= ROW_LAST) { selected = state.id(row(control)); textPage = 0; textPages = 1; }
        else if (state.kind() == ThorTownServiceState.BLACKSMITH && control == ACT) reviewing = !reviewing;
        else if (state.kind() == ThorTownServiceState.BLACKSMITH && control == LIST) return new int[]{command(), selected};
        else if (control == LIST) { selected = -1; textPage = 0; }
        else if (control >= LEVEL_FIRST && control <= LEVEL_LAST)
        { level = control - LEVEL_FIRST; page = textPage = 0; textPages = 1; }
        else if (control == PREVIOUS || control == NEXT)
        {
            int delta = control == PREVIOUS ? -1 : 1;
            if (selected >= 0 || count() == 0) textPage += delta; else page += delta;
        }
        else return new int[]{control == CLOSE ? ThorExtendedCommands.SERVICE_CLOSE : command(), control == CLOSE ? -1 : selected};
        return null;
    }
}
