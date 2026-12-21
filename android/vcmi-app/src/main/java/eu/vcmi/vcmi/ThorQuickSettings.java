package eu.vcmi.vcmi;

import android.content.Context;

/** Display-only translations. Requests always use the native target and revision. */
final class ThorQuickSettings
{
    private ThorQuickSettings() {}

    static String label(Context context, String key, boolean selected)
    {
        int name;
        switch (key)
        {
            case "muteVolumes": return context.getString(R.string.thor_quick_mute);
            case "restoreVolumes": return context.getString(R.string.thor_quick_restore);
            case "saveButton": return context.getString(R.string.thor_context_save_game);
            case "loadButton": return context.getString(R.string.thor_context_load_game);
            case "restartButton": return context.getString(R.string.thor_quick_restart);
            case "mainMenuButton": return context.getString(R.string.thor_context_main_menu);
            case "quitButton": return context.getString(R.string.thor_menu_quit);
            case "settingsTabs:0": return context.getString(R.string.thor_quick_audio);
            case "settingsTabs:1": return context.getString(R.string.thor_quick_adventure);
            case "settingsTabs:2": return context.getString(R.string.thor_context_battle);
            case "quickCombatCheckbox": name = R.string.thor_quick_combat; break;
            case "heroReminderCheckbox": name = R.string.thor_quick_reminder; break;
            case "showGridCheckbox": name = R.string.thor_quick_grid; break;
            case "viewGridCheckbox": name = R.string.thor_quick_grid; break;
            case "showMovePathCheckbox": name = R.string.thor_quick_path; break;
            case "movementShadowCheckbox": name = R.string.thor_quick_shadow; break;
            case "showHealthBarCheckbox": name = R.string.thor_quick_health; break;
            case "showQuickSpellCheckbox": name = R.string.thor_quick_spell; break;
            default: return preset(context, key);
        }
        return context.getString(name) + "  ·  " + context.getString(selected
                ? R.string.thor_quick_on : R.string.thor_quick_off);
    }

    static int volume(String key)
    {
        if (!(key.startsWith("musicSlider:") || key.startsWith("soundVolumeSlider:"))
                || !(key.endsWith("-") || key.endsWith("+"))) return -1;
        try
        {
            int value = Integer.parseInt(key.substring(key.indexOf(':') + 1, key.length() - 1));
            return value >= 0 && value <= 100 ? value : -1;
        }
        catch (NumberFormatException invalid) { return -1; }
    }

    private static String preset(Context context, String key)
    {
        String unavailable = context.getString(R.string.thor_quick_unavailable);
        int split = key.indexOf(':');
        if (split < 0) return unavailable;
        String group = key.substring(0, split);
        String raw = key.substring(split + 1);
        int value = volume(key);
        if (value >= 0)
            return context.getString(group.equals("musicSlider") ? R.string.thor_quick_music
                    : R.string.thor_quick_effects) + "  " + value + "%";
        try
        {
            value = Integer.parseInt(raw);
        }
        catch (NumberFormatException invalid) { return unavailable; }
        int name;
        String display;
        switch (group)
        {
            case "heroMovementSpeedPicker":
            case "enemyMovementSpeedPicker":
                name = group.startsWith("hero") ? R.string.thor_quick_hero : R.string.thor_quick_enemy;
                display = value <= 0 ? context.getString(R.string.thor_quick_instant) : (10000 / value) + "%";
                break;
            case "animationSpeedPicker":
                name = R.string.thor_quick_animation;
                display = (value * 100L / 3) + "%";
                break;
            case "queueSizePicker":
                name = R.string.thor_quick_queue;
                if (value < -1 || value > 2) return unavailable;
                display = context.getString(new int[]{R.string.thor_quick_off, R.string.thor_quick_auto,
                        R.string.thor_quick_small, R.string.thor_quick_large}[value + 1]);
                break;
            default: return unavailable;
        }
        return context.getString(name) + "  ·  " + display + "  ↻";
    }
}
