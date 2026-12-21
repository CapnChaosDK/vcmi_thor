package eu.vcmi.vcmi;

/** Immutable, bounded native Blacksmith offer or visible Mage Guild scrolls. */
final class ThorTownServiceState
{
    static final int BLACKSMITH = 1, GUILD = 2, MAX_ROWS = 128;
    private static final int HEADER = 9, LABELS = 2;
    static final long GOLD_ART = ThorVisualAssetKey.forResource(6);
    static final ThorTownServiceState EMPTY = new ThorTownServiceState(0, new int[HEADER], new String[]{"", ""});
    final long revision;
    private final int[] data;
    private final String[] text;

    private ThorTownServiceState(long revision, int[] data, String[] text)
    { this.revision = revision; this.data = data; this.text = text; }

    private static boolean bounded(String value, int maximum)
    { return value != null && value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= maximum; }

    static ThorTownServiceState copyOf(long revision, int[] data, String[] text)
    {
        if (revision <= 0 || data == null || data.length < HEADER || data[0] != 2
                || (data[1] != BLACKSMITH && data[1] != GUILD) || data[2] < 0 || data[3] < 0 || data[4] < 0
                || data[5] < 0 || data[5] > MAX_ROWS || data.length != HEADER + data[5] * 3
                || data[1] == BLACKSMITH && data[5] != 1 || text == null || text.length != LABELS + data[5] * 2
                || data[6] < -1 || data[7] < -1 || data[8] < 0 || data[8] > 1
                || data[1] == GUILD && (data[6] != -1 || data[7] != -1 || data[8] != 0)
                || !bounded(text[0], 2048) || !bounded(text[1], 256) || (data[7] >= 0) != !text[1].isEmpty()) return EMPTY;
        for (int row = 0; row < data[5]; ++row)
        {
            int at = HEADER + row * 3;
            if (data[at] < 0 || data[at + 1] < 0 || data[at + 1] > 5
                    || data[at + 2] < 0 || data[at + 2] > 1
                    || data[1] == BLACKSMITH && (data[at + 1] != 0 || data[at] == data[7] || data[at + 2] == 1 && (data[4] < data[3] || data[8] == 1))
                    || data[1] == GUILD && data[at + 1] == 0 || !bounded(text[LABELS + row * 2], 256)
                    || text[LABELS + row * 2].isEmpty() || !bounded(text[LABELS + 1 + row * 2], 4096)) return EMPTY;
            for (int j = 0; j < row; ++j) if (data[HEADER + j * 3] == data[at]) return EMPTY;
        }
        return new ThorTownServiceState(revision, data.clone(), text.clone());
    }
    int kind() { return data[1]; }
    int owner() { return data[2]; }
    int cost() { return data[3]; }
    int gold() { return data[4]; }
    int count() { return data[5]; }
    int id(int row) { return data[HEADER + row * 3]; }
    int level(int row) { return data[HEADER + 1 + row * 3]; }
    boolean actionable(int row) { return data[HEADER + 2 + row * 3] == 1; }
    String name(int row) { return text[LABELS + row * 2]; }
    String details(int row) { return text[LABELS + 1 + row * 2]; }
    boolean alreadyOwned() { return data[8] == 1; }
    String replacementName() { return text[1]; }
    long replacementArt() { return ThorVisualAssetKey.forArtifactType(data[7]); }
    long visitorArt() { return ThorVisualAssetKey.forHeroPortrait(data[6]); }
    long rowArt(int row)
    {
        return kind() == BLACKSMITH ? ThorVisualAssetKey.forArtifactType(id(row)) : ThorVisualAssetKey.forSpellEffect(id(row));
    }
    boolean references(long key)
    {
        if (this == EMPTY || key == 0) return false;
        if (kind() == BLACKSMITH)
            return key == rowArt(0) || key == GOLD_ART || key == replacementArt() || key == visitorArt();
        for (int row = 0; row < Math.min(count(), ThorVisualAssetKey.MAX_VISUAL_KEYS); ++row)
            if (rowArt(row) == key) return true;
        return false;
    }
    String summary() { return text[0]; }
    String context() { return kind() == BLACKSMITH ? ThorContextIds.BLACKSMITH : ThorContextIds.MAGE_GUILD; }
    boolean allows(int command, int target)
    {
        if (this == EMPTY || !ThorExtendedCommands.known(command) || !ThorExtendedCommands.validTarget(command, target)) return false;
        if (command == ThorExtendedCommands.SERVICE_CLOSE) return true;
        if (command != (kind() == BLACKSMITH ? ThorExtendedCommands.BLACKSMITH_BUY : ThorExtendedCommands.GUILD_RESEARCH)) return false;
        for (int row = 0; row < count(); ++row) if (id(row) == target) return actionable(row);
        return false;
    }
}
