package eu.vcmi.vcmi;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/** Bounded, revision-bound snapshot for either Town recruitment window. */
final class ThorRecruitmentState
{
    static final int QUICK_TOWN = 1;
    static final int TOWN_DWELLING = 2;
    static final int ADVENTURE_DWELLING = 3;
    static final int MAX_ROWS = 64;
    static final int PAGE_SIZE = 8;
    static final int MAX_VARIANTS = 16;
    static final int SELECT_ROW = 1;
    static final int DECREASE_10 = 2;
    static final int DECREASE_1 = 3;
    static final int INCREASE_1 = 4;
    static final int INCREASE_10 = 5;
    static final int SET_MINIMUM = 6;
    static final int SET_MAXIMUM = 7;
    static final int CYCLE_VARIANT = 8;
    static final int SET_AMOUNT = 9;
    static final int CLEAR_PLAN = 10;
    static final int REVIEW = 103;
    static final int BUY_CONTROL = 101;
    static final int BACK_CONTROL = 102;
    static final ThorRecruitmentState EMPTY = new ThorRecruitmentState(0L, 0, -1, "", "", new Row[0], new int[0], new String[0]);

    static final class Row
    {
        final int target;
        final int creatureId;
        final String name;
        final String unitCost;
        final String selectedCost;
        final int available;
        final int selectedAmount;
        final int maximum;
        final int variantIndex;
        final int variantCount;
        final boolean enabled;
        final boolean selected;
        final boolean armyAvailable;
        final int destination;
        final long visualAssetKey;

        boolean canEdit(int code)
        {
            if (code == CYCLE_VARIANT || code == SELECT_ROW)
                return (enabled || (!armyAvailable && available > 0 && variantCount > 1))
                        && (code != CYCLE_VARIANT || variantCount > 1);
            if (!enabled || !armyAvailable || maximum == 0)
                return false;
            if (code == SET_MINIMUM || code == DECREASE_1 || code == DECREASE_10)
                return selectedAmount > 0;
            if (code == SET_MAXIMUM || code == INCREASE_1 || code == INCREASE_10)
                return selectedAmount < maximum;
            return code == SET_AMOUNT;
        }

        Row(final int target, final int creatureId, final String name, final String unitCost,
            final String selectedCost, final int available, final int selectedAmount, final int maximum,
            final int variantIndex, final int variantCount, final boolean enabled, final boolean selected,
            final boolean armyAvailable, final int destination,
            final long visualAssetKey)
        {
            this.target = target;
            this.creatureId = creatureId;
            this.name = name;
            this.unitCost = unitCost;
            this.selectedCost = selectedCost;
            this.available = available;
            this.selectedAmount = selectedAmount;
            this.maximum = maximum;
            this.variantIndex = variantIndex;
            this.variantCount = variantCount;
            this.enabled = enabled;
            this.selected = selected;
            this.armyAvailable = armyAvailable;
            this.destination = destination;
            this.visualAssetKey = visualAssetKey;
        }
    }

    final long revision;
    final int mode;
    final int selectedTarget;
    final String townName;
    final String totalCost;
    final Row[] rows;
    final int[] preview;
    final String[] labels;

    private ThorRecruitmentState(final long revision, final int mode, final int selectedTarget,
                                 final String townName, final String totalCost, final Row[] rows, final int[] preview, final String[] labels)
    {
        this.revision = revision;
        this.mode = mode;
        this.selectedTarget = selectedTarget;
        this.townName = townName;
        this.totalCost = totalCost;
        this.rows = rows;
        this.preview = preview.clone();
        this.labels = labels.clone();
    }

    static ThorRecruitmentState copyOf(final String contextId, final long revision, final int mode,
            final int selectedTarget, final int[] targets, final int[] creatureIds, final int[] available,
            final int[] selectedAmounts, final int[] maximum, final int[] variantIndexes,
            final int[] variantCounts, final int[] flags, final long[] visualKeys, final String[] names,
            final String[] unitCosts, final String[] selectedCosts, final String townName, final String totalCost)
    {
        return copyOf(contextId, revision, mode, selectedTarget, targets, creatureIds, available, selectedAmounts,
                maximum, variantIndexes, variantCounts, flags, visualKeys, names, unitCosts, selectedCosts,
                townName, totalCost, new int[0], new String[0]);
    }

    static ThorRecruitmentState copyOf(final String contextId, final long revision, final int mode,
            final int selectedTarget, final int[] targets, final int[] creatureIds, final int[] available,
            final int[] selectedAmounts, final int[] maximum, final int[] variantIndexes,
            final int[] variantCounts, final int[] flags, final long[] visualKeys, final String[] names,
            final String[] unitCosts, final String[] selectedCosts, final String townName, final String totalCost,
            final int[] preview, final String[] labels)
    {
        if (!validPreview(preview, labels))
            return EMPTY;
        if (revision <= 0L || targets == null || creatureIds == null || available == null || selectedAmounts == null
                || maximum == null || variantIndexes == null || variantCounts == null || flags == null
                || visualKeys == null || names == null || unitCosts == null || selectedCosts == null)
            return EMPTY;
        if (!((mode == QUICK_TOWN && ThorContextIds.TOWN_RECRUITMENT_QUICK.equals(contextId))
                || (mode == TOWN_DWELLING && ThorContextIds.TOWN_RECRUITMENT_DWELLING.equals(contextId))
                || (mode == ADVENTURE_DWELLING && ThorContextIds.ADVENTURE_RECRUITMENT.equals(contextId))))
            return EMPTY;
        final int count = targets.length;
        if (count > MAX_ROWS || creatureIds.length != count || available.length != count
                || selectedAmounts.length != count || maximum.length != count || variantIndexes.length != count
                || variantCounts.length != count || flags.length != count || visualKeys.length != count
                || names.length != count || unitCosts.length != count || selectedCosts.length != count
                || !bounded(townName) || !bounded(totalCost))
            return EMPTY;

        final Set<Integer> seen = new HashSet<>();
        final Row[] rows = new Row[count];
        int selectedCount = 0;
        boolean selectedTargetFound = selectedTarget == -1;
        for (int index = 0; index < count; ++index)
        {
            final String name = names[index];
            final String unitCost = unitCosts[index];
            final String selectedCost = selectedCosts[index];
            if (targets[index] < 0 || creatureIds[index] < 0 || !seen.add(targets[index])
                    || available[index] < 0 || selectedAmounts[index] < 0 || maximum[index] < 0
                    || selectedAmounts[index] > maximum[index] || maximum[index] > available[index]
                    || variantCounts[index] < 1 || variantCounts[index] > MAX_VARIANTS
                    || variantIndexes[index] < 0 || variantIndexes[index] >= variantCounts[index]
                    || flags[index] < 0 || (flags[index] >>> 3) > (mode == QUICK_TOWN ? 7 : 9) || name == null || name.isEmpty() || !bounded(name)
                    || unitCost == null || selectedCost == null || !bounded(unitCost) || !bounded(selectedCost)
                    || (visualKeys[index] != 0L && (!ThorVisualAssetKey.isCreature(visualKeys[index])
                            || visualKeys[index] != ThorVisualAssetKey.forCreature(creatureIds[index]))))
                return EMPTY;
            final boolean enabled = (flags[index] & 1) != 0;
            final boolean selected = (flags[index] & 2) != 0;
            final boolean armyAvailable = (flags[index] & 4) != 0;
            int destination = (flags[index] >>> 3) - 1;
            if ((enabled && !armyAvailable) || (destination >= 0 && (!armyAvailable || selectedAmounts[index] == 0)))
                return EMPTY;
            if (mode != QUICK_TOWN && !selected && selectedAmounts[index] != 0)
                return EMPTY;
            if (selected && targets[index] == selectedTarget)
                selectedTargetFound = true;
            else if (selected)
                return EMPTY;
            if (selected)
                ++selectedCount;
            rows[index] = new Row(targets[index], creatureIds[index], name, unitCost, selectedCost,
                    available[index], selectedAmounts[index], maximum[index], variantIndexes[index],
                    variantCounts[index], enabled, selected, armyAvailable, destination, visualKeys[index]);
        }
        if (!selectedTargetFound || selectedCount > 1 || (selectedTarget == -1 ? selectedCount != 0 : selectedCount != 1))
            return EMPTY;
        return new ThorRecruitmentState(revision, mode, selectedTarget,
                townName == null ? "" : townName, totalCost == null ? "" : totalCost, rows, preview, labels);
    }

    static boolean validPreview(int[] data, String[] labels)
    {
        if (data == null || labels == null)
            return false;
        if (labels.length == 0)
            return data.length == 0;
        if (labels.length < 7 || labels.length > 23 || data.length != 14 + (labels.length - 7) * 4)
            return false;
        Set<Integer> ids = new HashSet<>();
        for (int i = 0; i < labels.length; ++i)
        {
            int k = i < 7 ? i * 2 : 14 + (i - 7) * 4;
            if (labels[i] == null || !bounded(labels[i]) || data[k + 1] < 0)
                return false;
            if (i < 7)
            {
                if (data[k] < -1 || (data[k] == -1) != (data[k + 1] == 0))
                    return false;
            }
            else if (data[k] < 0 || !ids.add(data[k]) || data[k + 2] < data[k + 3] || data[k + 3] < 0)
                return false;
        }
        return true;
    }

    Row incoming(int slot)
    {
        if (slot >= 0 && slot < 7)
            for (Row row : rows)
                if (row.destination == slot)
                    return row;
        return null;
    }

    static int control(int index, boolean reviewing)
    {
        if (reviewing && (index < 6 || index == 9 || index == 11))
            return 0;
        switch (index)
        {
            case 0: return DECREASE_10;
            case 1: return DECREASE_1;
            case 2: return INCREASE_1;
            case 3: return INCREASE_10;
            case 4: return SET_MINIMUM;
            case 5: return SET_MAXIMUM;
            case 6: return ThorRecruitmentGesture.PAGE_PREVIOUS;
            case 7: return reviewing ? BUY_CONTROL : CYCLE_VARIANT;
            case 8: return ThorRecruitmentGesture.PAGE_NEXT;
            case 9: return REVIEW;
            case 10: return BACK_CONTROL;
            case 11: return CLEAR_PLAN;
            default: return 0;
        }
    }

    boolean canClear()
    {
        if (mode == QUICK_TOWN)
            for (Row row : rows)
                if (row.selectedAmount > 0)
                    return true;
        return false;
    }

    static int pageSize(float width, float height)
    {
        return width < 800 || height < 900 ? 4 : PAGE_SIZE;
    }

    // Keep card positions stable while quantities or selection change.
    static float cardAreaHeight(int size, int count, boolean review)
    {
        if (!review) return .372f;
        int columns = size == 4 ? 1 : 2;
        int bands = (Math.min(size, count) + columns - 1) / columns;
        return Math.max(.17f, bands * .085f);
    }

    static float[] cardBounds(int size, int count, int position, boolean review)
    {
        if (position < 0 || position >= count || position >= size)
            return new float[4];
        int columns = size == 4 || count == 1 ? 1 : 2;
        int bands = (Math.min(size, count) + columns - 1) / columns;
        float step = cardAreaHeight(size, count, review) / bands;
        return new float[]{.045f + .46f * (position % columns), .155f + step * (position / columns),
                columns == 1 ? .91f : .45f, step - .009f};
    }

    int pages(int size, boolean review)
    {
        int cards = Math.max(1, (rows.length + size - 1) / size);
        int resources = Math.max(0, labels.length - 7);
        return review ? Math.max(cards, (resources + 7) / 8) : cards;
    }

    int skipped()
    {
        int count = 0;
        for (Row row : rows)
            if (row.selectedAmount > 0 && !row.armyAvailable)
                ++count;
        return count;
    }

    int pageCount()
    {
        return pages(PAGE_SIZE, false);
    }

    int rowIndexOnPage(final int page, final int position)
    {
        return rowIndexOnPage(page, position, PAGE_SIZE);
    }

    int rowIndexOnPage(int page, int position, int size)
    {
        if (page < 0 || page >= pages(size, false) || position < 0 || position >= size)
            return -1;
        final int index = page * size + position;
        return index < rows.length ? index : -1;
    }

    long[] visualAssetKeys()
    {
        final long[] keys = new long[rows.length + labels.length];
        for (int index = 0; index < rows.length; ++index)
            keys[index] = rows[index].visualAssetKey;
        for (int i = 0; i < labels.length; ++i)
        {
            int id = preview[i < 7 ? i * 2 : 14 + (i - 7) * 4];
            keys[rows.length + i] = id < 0 ? 0 : i < 7
                    ? ThorVisualAssetKey.forCreature(id) : ThorVisualAssetKey.forResource(id);
        }
        return keys;
    }

    private static boolean bounded(final String text)
    {
        return text == null || text.getBytes(StandardCharsets.UTF_8).length <= 128;
    }
}
