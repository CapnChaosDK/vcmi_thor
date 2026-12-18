package eu.vcmi.vcmi;

/** Immutable, read-only snapshot. Row indices and artwork never become input targets. */
final class ThorBattlePanel
{
    static final int HEADER = 9, EFFECT_FIELDS = 3, TURN_FIELDS = 4;
    static final int MAX_EFFECTS = 3, MAX_TURNS = 6;
    static final ThorBattlePanel EMPTY = new ThorBattlePanel(
            new int[]{-1, 0, -1, 0, 0, 0, 0, 0, 0}, new String[]{""});
    private final int[] values;
    private final String[] labels;

    private ThorBattlePanel(int[] values, String[] labels)
    {
        this.values = values;
        this.labels = labels;
    }

    static ThorBattlePanel copyOf(int[] data, String[] text)
    {
        if (data == null || text == null || data.length < HEADER || data[0] < -1 || data[1] < 0
                || data[2] < -1 || data[3] < 0 || data[3] > 100)
            return EMPTY;
        for (int i = 4; i <= 6; ++i)
            if (data[i] < 0 || data[i] > 1) return EMPTY;
        int effects = data[7], turns = data[8];
        if (effects < 0 || effects > MAX_EFFECTS || turns < 0 || turns > MAX_TURNS
                || data.length != HEADER + effects * EFFECT_FIELDS + turns * TURN_FIELDS
                || text.length != 1 + effects + turns)
            return EMPTY;
        for (int i = 0; i < text.length; ++i)
            if (text[i] == null || text[i].length() > (i == 0 ? 256 : 128)) return EMPTY;
        int offset = HEADER;
        for (int i = 0; i < effects; ++i, offset += EFFECT_FIELDS)
            if (data[offset] < 0 || data[offset + 1] < -1 || data[offset + 2] < -1 || data[offset + 2] > 1)
                return EMPTY;
        for (int i = 0; i < turns; ++i, offset += TURN_FIELDS)
            if (data[offset] < -1 || data[offset + 1] < 0 || data[offset + 2] < 0
                    || data[offset + 3] < 0 || data[offset + 3] > 1)
                return EMPTY;
        return new ThorBattlePanel(data.clone(), text.clone());
    }

    boolean accepts(String context, long revision, long current)
    {
        return revision > 0 && revision == current && ThorBattleControls.isBattle(context)
                && (turns() == 0 || ThorContextIds.BATTLE.equals(context));
    }

    long portrait() { return ThorVisualAssetKey.forCreature(values[0]); }
    int speed() { return values[1]; }
    int shots() { return values[2]; }
    int health() { return values[3]; }
    boolean defender() { return values[4] != 0; }
    boolean commanding() { return values[5] != 0; }
    boolean moreEffects() { return values[6] != 0; }
    int effects() { return values[7]; }
    int turns() { return values[8]; }
    String hint() { return labels[0]; }

    private int effect(int i) { return HEADER + i * EFFECT_FIELDS; }
    private int turn(int i) { return HEADER + effects() * EFFECT_FIELDS + i * TURN_FIELDS; }
    long effectKey(int i) { return ThorVisualAssetKey.forSpellEffect(values[effect(i)]); }
    String effectLabel(int i)
    {
        int duration = values[effect(i) + 1], polarity = values[effect(i) + 2];
        return (polarity > 0 ? "+ " : polarity < 0 ? "− " : "") + labels[1 + i]
                + (duration > 0 ? " (" + duration + ")" : "");
    }
    long turnKey(int i) { return ThorVisualAssetKey.forCreature(values[turn(i)]); }
    int count(int i) { return values[turn(i) + 1]; }
    int roundOffset(int i) { return values[turn(i) + 2]; }
    boolean defender(int i) { return values[turn(i) + 3] != 0; }
    String name(int i) { return labels[1 + effects() + i]; }

    boolean references(long key)
    {
        if (key == 0) return false;
        if (portrait() == key) return true;
        for (int i = 0; i < effects(); ++i)
            if (effectKey(i) == key) return true;
        for (int i = 0; i < turns(); ++i)
            if (turnKey(i) == key) return true;
        return false;
    }
}
