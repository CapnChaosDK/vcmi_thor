package eu.vcmi.vcmi;

/** Local controls around the map. Only native action IDs and stable hero IDs leave the panel. */
final class ThorAdventureDashboard
{
    static final int HERO = 30, NEXT = 40, SLEEP = 41, SPELLS = 42, TOWNS = 43, END = 44;
    static final float MAP_LEFT = .285f, MAP_RIGHT = .795f;

    static boolean isControl(int control)
    {
        return control >= HERO && control < HERO + ThorHeroRoster.MAX_HEROES || control >= NEXT && control <= END;
    }

    static int action(int control)
    {
        switch (control)
        {
            case NEXT: return ThorActionIds.NEXT_HERO;
            case SLEEP: return ThorActionIds.TOGGLE_HERO_SLEEP;
            case END: return ThorActionIds.END_TURN;
            default: return control >= HERO && control < HERO + ThorHeroRoster.MAX_HEROES
                    ? ThorActionIds.SELECT_HERO : ThorActionIds.NONE;
        }
    }

    static boolean enabled(int control, ThorHeroRoster heroes, long mask, boolean spells)
    {
        if (control == TOWNS || control == SPELLS)
            return control == TOWNS || spells;
        int action = action(control);
        return action != ThorActionIds.NONE && (mask & ThorActionIds.maskFor(action)) != 0
                && (action != ThorActionIds.SELECT_HERO || control - HERO < heroes.ids.length);
    }

    static ThorMapGesture.Release request(int control, ThorHeroRoster heroes, long mask)
    {
        if (!enabled(control, heroes, mask, false) || action(control) == ThorActionIds.NONE)
            return ThorMapGesture.Release.NONE;
        return new ThorMapGesture.Release(action(control), action(control) == ThorActionIds.SELECT_HERO
                ? heroes.ids[control - HERO] : ThorActionIds.NO_TARGET, -1);
    }

    // Fractions of the same inset frame used by the map transform and pointer mapping.
    static float[] bounds(int control, boolean route)
    {
        if (!isControl(control))
            throw new IllegalArgumentException();
        boolean hero = control < NEXT;
        int row = hero ? (control - HERO) / 2 : control - NEXT;
        float left = hero ? .035f + (control - HERO) % 2 * .121f : MAP_RIGHT + .010f;
        float height = ((route ? ThorMapControls.MAP_BOTTOM_WITH_ACTIONS : ThorMapControls.MAP_BOTTOM)
                - ThorMapControls.mapTop(true)) / (hero ? 4 : 5);
        float top = ThorMapControls.mapTop(true) + row * height;
        return new float[]{left, top, hero ? left + .112f : .965f, top + height - .009f};
    }

    static float fraction(int current, int maximum)
    {
        return maximum <= 0 ? 0f : Math.max(0f, Math.min(1f, (float) current / maximum));
    }
}
