package eu.vcmi.vcmi;

/** Immutable versioned native Tavern offers, invitations and availability. */
final class ThorTavernState
{
    static final int MAX_ROWS = 258;
    static final ThorTavernState EMPTY = new ThorTavernState(0, new int[]{2,-1,-1,0,0,5,0,0,0,0,0}, new String[]{"",""});
    final long revision;
    private final int[] data;
    private final String[] text;

    private ThorTavernState(long revision, int[] data, String[] text)
    { this.revision = revision; this.data = data; this.text = text; }

    private static boolean bounded(String value, int maximum)
    { return value != null && value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= maximum; }

    // V2 has a fixed header, five numbers and strings per row, then paired creature IDs and labels.
    private static final int HEADER = 11, STRIDE = 5;
    static ThorTavernState copyOf(long revision, int[] data, String[] text)
    {
        if (revision <= 0 || data == null || data.length < HEADER || data[0] != 2
                || data[9] < 0 || data[9] > MAX_ROWS || data.length < HEADER + data[9] * STRIDE
                || data.length > HEADER + data[9] * STRIDE + 14
                || text == null || text.length != data.length - HEADER + 2
                || !bounded(text[0], 1024) || !bounded(text[1], 256)
                || data[1] < -1 || data[2] < -1 || data[3] < 0 || data[4] < 0
                || data[5] < 0 || data[5] > 6 || data[10] < 0 || data[10] >= 64) return EMPTY;
        for (int i = 6; i <= 8; ++i) if (data[i] < 0 || data[i] > 1) return EMPTY;
        int positions = 0, invitations = 0, stack = HEADER + STRIDE * data[9];
        boolean selected = data[1] == -1, invited = data[2] == -1;
        for (int row = 0; row < data[9]; ++row)
        {
            int at = HEADER + row * STRIDE, label = 2 + row * STRIDE, flags = data[at + 1];
            int position = data[at + 3], stacks = data[at + 4];
            if (data[at] < 0 || flags < 1 || flags > 3 || data[at + 2] < -1
                    || !bounded(text[label], 256) || text[label].isEmpty() || !bounded(text[label + 1], 1024)
                    || !bounded(text[label + 2], 256) || !bounded(text[label + 3], 256)
                    || !bounded(text[label + 4], 1024) || stacks < 0 || stacks > 7) return EMPTY;
            for (int j = 0; j < row; ++j) if (data[HEADER + j * STRIDE] == data[at]) return EMPTY;
            if ((flags & 1) != 0)
            {
                if (position < 0 || position > 1 || (positions & (1 << position)) != 0) return EMPTY;
                positions |= 1 << position;
                selected |= data[at] == data[1];
            }
            else if (position != -1 || stacks != 0) return EMPTY;
            if ((flags & 2) != 0) { ++invitations; invited |= data[at] == data[2]; }
            for (int i = 0; i < stacks; ++i, ++stack)
                if (stack >= data.length || data[stack] < 0 || !bounded(text[stack - HEADER + 2], 256)
                        || text[stack - HEADER + 2].isEmpty()) return EMPTY;
        }
        if (stack != data.length || invitations > 256 || !selected || !invited
                || data[10] > 0 && data[10] * 4 >= invitations
                || data[7] == 1 && (data[6] != 1 || data[1] < 0 || data[4] < data[3] || data[5] != 0)) return EMPTY;
        return new ThorTavernState(revision, data.clone(), text.clone());
    }
    int count() { return data[9]; }
    int page() { return data[10]; }
    String town() { return text[1]; }
    int id(int row) { return data[HEADER + row * STRIDE]; }
    int flags(int row) { return data[HEADER + row * STRIDE + 1]; }
    long portrait(int row) { return ThorVisualAssetKey.forHeroPortrait(data[HEADER + row * STRIDE + 2]); }
    int position(int row) { return data[HEADER + row * STRIDE + 3]; }
    int stacks(int row) { return data[HEADER + row * STRIDE + 4]; }
    private int stackOffset(int row, int slot)
    {
        int at = STRIDE * count() + slot;
        for (int i = 0; i < row; ++i) at += stacks(i);
        return at;
    }
    long creature(int row, int slot) { return ThorVisualAssetKey.forCreature(data[HEADER + stackOffset(row, slot)]); }
    String stack(int row, int slot) { return text[2 + stackOffset(row, slot)]; }
    String name(int row) { return text[2 + row * STRIDE]; }
    String levelClass(int row) { return text[4 + row * STRIDE]; }
    String specialty(int row) { return text[5 + row * STRIDE]; }
    String skills(int row) { return text[6 + row * STRIDE]; }
    String details(int row)
    {
        return text[3 + row * STRIDE] + "\n" + specialty(row) + "\n" + skills(row);
    }
    int find(int hero)
    {
        for (int row = 0; row < count(); ++row) if (id(row) == hero) return row;
        return -1;
    }
    boolean references(long key)
    {
        if (key == 0) return false;
        int invitation = 0;
        for (int row = 0; row < count(); ++row)
        {
            boolean visible = (flags(row) & 2) != 0 && invitation++ / 4 == page();
            if ((visible || position(row) >= 0 || id(row) == invited()) && portrait(row) == key) return true;
            for (int i = 0; i < stacks(row); ++i) if (creature(row, i) == key) return true;
        }
        return false;
    }
    String rumor() { return text[0]; }
    int selected() { return data[1]; }
    int invited() { return data[2]; }
    int cost() { return data[3]; }
    int gold() { return data[4]; }
    int reason() { return data[5]; }
    boolean has(int target, int flag)
    {
        for (int row = 0; row < count(); ++row) if (id(row) == target && (flags(row) & flag) != 0) return true;
        return false;
    }
    boolean allows(int command, int target)
    {
        if (this == EMPTY || !ThorExtendedCommands.known(command) || !ThorExtendedCommands.validTarget(command, target)) return false;
        switch (command)
        {
            case ThorExtendedCommands.TAVERN_CLOSE: return true;
            case ThorExtendedCommands.TAVERN_GUILD: return data[8] == 1;
            case ThorExtendedCommands.TAVERN_RECRUIT: return data[7] == 1;
            case ThorExtendedCommands.TAVERN_SELECT: return data[6] == 1 && has(target, 1);
            case ThorExtendedCommands.TAVERN_INVITE:
                if (data[6] != 1) return false;
                if (target == -1) return invited() >= 0;
                for (int c = ThorTavernControls.ROW_FIRST; c <= ThorTavernControls.ROW_LAST; ++c)
                    if (ThorTavernControls.target(this, ThorTavernControls.INVITATIONS, page(), c) == target) return true;
                return false;
            case ThorExtendedCommands.TAVERN_PAGE:
                return target != page() && target < ThorTavernControls.pages(this, ThorTavernControls.INVITATIONS);
            default: return false;
        }
    }
}
