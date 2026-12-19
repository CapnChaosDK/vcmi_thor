package eu.vcmi.vcmi;

/** Optional display data. Only the native browser and confirmation masks authorize actions. */
final class ThorConstruction
{
    final long revision;
    final int faction, resources, buildings;
    private final int[] data;
    private final String[] labels;

    private ThorConstruction(long revision, int[] data, String[] labels)
    {
        this.revision = revision;
        this.data = data.clone();
        this.labels = labels.clone();
        faction = data[1];
        resources = data[2];
        buildings = data[3];
    }

    static ThorConstruction copyOf(long revision, int[] data, String[] labels)
    {
        if (revision <= 0 || data == null || labels == null || data.length < 4 || data[0] != 1 || data[1] < 0)
            return null;
        int n = data[2], m = data[3];
        if (n < 1 || n > 16 || m < 1 || m > ThorBrowserState.MAX_ROWS
                || data.length != 4 + 2 * n + m * (1 + n) || labels.length != n + 2 * m)
            return null;
        for (int value : data) if (value < 0) return null;
        for (int i = 0; i < labels.length; i++)
            if (labels[i] == null || labels[i].length() > (i < n ? 64 : 384)
                    || i < n && labels[i].isEmpty()) return null;
        ThorConstruction panel = new ThorConstruction(revision, data, labels);
        for (int i = 0; i < n; i++)
            for (int k = 0; k < i; k++)
                if (panel.resourceKey(i) == panel.resourceKey(k)) return null;
        for (int i = 0; i < m; i++)
            for (int k = 0; k < i; k++)
                if (panel.id(i) == panel.id(k)) return null;
        return panel;
    }

    boolean matches(long current, String context, ThorBrowserState browser)
    {
        if (revision != current) return false;
        if (ThorContextIds.BUILD_CONFIRMATION.equals(context)) return buildings == 1;
        if (!ThorContextIds.TOWN_HALL.equals(context) || buildings != browser.rowCount()) return false;
        for (int i = 0; i < buildings; i++) if (id(i) != browser.targets[i]) return false;
        return true;
    }

    private int offset(int row) { return 4 + 2 * resources + row * (1 + resources); }
    int id(int row) { return data[offset(row)]; }
    long buildingKey(int row) { return ThorVisualAssetKey.forBuilding(faction, id(row)); }
    long resourceKey(int i) { return ThorVisualAssetKey.forResource(data[4 + 2 * i]); }
    String resource(int i) { return labels[i]; }
    int have(int i) { return data[5 + 2 * i]; }
    int cost(int row, int i) { return data[offset(row) + 1 + i]; }
    int left(int row, int i) { return have(i) - cost(row, i); }
    String reason(int row) { return labels[resources + row * 2]; }
    String description(int row) { return labels[resources + row * 2 + 1]; }

    String shortage(int row)
    {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < resources; i++)
            if (left(row, i) < 0)
            {
                if (text.length() != 0) text.append(", ");
                text.append(-left(row, i)).append(" ").append(resource(i));
            }
        return text.toString();
    }

    boolean references(long key)
    {
        if (!ThorVisualAssetKey.isValid(key)) return false;
        for (int i = 0; i < buildings; i++) if (buildingKey(i) == key) return true;
        for (int i = 0; i < resources; i++) if (resourceKey(i) == key) return true;
        return false;
    }
}
