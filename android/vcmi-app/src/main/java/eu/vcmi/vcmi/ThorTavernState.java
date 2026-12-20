package eu.vcmi.vcmi;

/** Immutable versioned native Tavern offers, invitations and availability. */
final class ThorTavernState
{
    static final int MAX_ROWS = 258;
    static final ThorTavernState EMPTY = new ThorTavernState(0, new int[]{3,-1,-1,0,0,5,0,0,0,0,0}, new String[]{"",""});
    final long revision;
    private final int[] data;
    private final String[] text;

    private ThorTavernState(long revision, int[] data, String[] text)
    { this.revision = revision; this.data = data; this.text = text; }

    private static boolean bounded(String value, int maximum)
    { return value != null && value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= maximum; }

    // V3 rows have six numbers and four labels. Army and skill pairs follow in row order.
    private static final int HEADER = 11, STRIDE = 6, LABELS = 4;
    static ThorTavernState copyOf(long revision, int[] data, String[] text)
    {
        if (revision <= 0 || data == null || data.length < HEADER || data[0] != 3
                || data[9] < 0 || data[9] > MAX_ROWS || data.length < HEADER + data[9] * STRIDE
                || data.length > HEADER + data[9] * STRIDE + 2 * (7 + 32)
                || text == null || text.length != 2 + data.length - HEADER - (STRIDE - LABELS) * data[9]
                || !bounded(text[0], 1024) || !bounded(text[1], 256)
                || data[1] < -1 || data[2] < -1 || data[3] < 0 || data[4] < 0
                || data[5] < 0 || data[5] > 6 || data[10] < 0 || data[10] >= 64) return EMPTY;
        for (int i = 6; i <= 8; ++i) if (data[i] < 0 || data[i] > 1) return EMPTY;
        int positions = 0, invitations = 0, stack = HEADER + STRIDE * data[9];
        boolean selected = data[1] == -1, invited = data[2] == -1;
        for (int row = 0; row < data[9]; ++row)
        {
            int at = HEADER + row * STRIDE, label = 2 + row * LABELS, flags = data[at + 1];
            int position = data[at + 3], stacks = data[at + 4], skills = data[at + 5];
            if (data[at] < 0 || flags < 1 || flags > 3 || data[at + 2] < -1
                    || !bounded(text[label], 256) || text[label].isEmpty() || !bounded(text[label + 1], 1024)
                    || !bounded(text[label + 2], 256) || !bounded(text[label + 3], 256)
                    || skills < 0 || skills > 32 || stacks < 0 || stacks > 7) return EMPTY;
            for (int j = 0; j < row; ++j) if (data[HEADER + j * STRIDE] == data[at]) return EMPTY;
            if ((flags & 1) != 0)
            {
                if (position < 0 || position > 1 || (positions & (1 << position)) != 0) return EMPTY;
                positions |= 1 << position;
                selected |= data[at] == data[1];
            }
            else if (position != -1 || stacks != 0 || skills != 0) return EMPTY;
            if ((flags & 2) != 0) { ++invitations; invited |= data[at] == data[2]; }
            for (int i = 0; i < stacks + skills; ++i, ++stack)
                if (stack >= data.length || data[stack] < 0 || !bounded(text[text.length - data.length + stack], 256)
                        || text[text.length - data.length + stack].isEmpty()) return EMPTY;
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
    long portrait(int row) { return ThorVisualAssetKey.forTavernPortrait(data[HEADER + row * STRIDE + 2]); }
    int position(int row) { return data[HEADER + row * STRIDE + 3]; }
    int stacks(int row) { return data[HEADER + row * STRIDE + 4]; }
    int skillCount(int row) { return data[HEADER + row * STRIDE + 5]; }
    private int pair(int row, int slot)
    {
        int at = HEADER + STRIDE * count() + slot;
        for (int i = 0; i < row; ++i) at += stacks(i) + skillCount(i);
        return at;
    }
    private String pairLabel(int index) { return text[text.length - data.length + index]; }
    long creature(int row, int slot) { return ThorVisualAssetKey.forCreature(data[pair(row, slot)]); }
    String stack(int row, int slot) { return pairLabel(pair(row, slot)); }
    long skillIcon(int row, int i) { return ThorVisualAssetKey.forSecondarySkill(data[pair(row, stacks(row) + i)]); }
    String skill(int row, int i) { return pairLabel(pair(row, stacks(row) + i)); }
    String name(int row) { return text[2 + row * LABELS]; }
    String levelClass(int row) { return text[4 + row * LABELS]; }
    String specialty(int row) { return text[5 + row * LABELS]; }
    String skills(int row)
    {
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < skillCount(row); ++i)
        {
            if (i > 0) names.append(" · ");
            names.append(skill(row, i));
        }
        return names.toString();
    }
    String description(int row) { return text[3 + row * LABELS]; }
    String details(int row)
    {
        return description(row) + "\n" + specialty(row) + "\n" + skills(row);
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
            if (id(row) == selected())
                for (int i = 0; i < skillCount(row); ++i) if (skillIcon(row, i) == key) return true;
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
