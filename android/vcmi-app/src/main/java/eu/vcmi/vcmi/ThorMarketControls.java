package eu.vcmi.vcmi;

/** View controls have disjoint resource, quantity and footer ranges. */
final class ThorMarketControls
{
    static final int SELL_FIRST = 1, BUY_FIRST = 10, LESS_TEN = 19, LESS = 20,
            MORE = 21, MORE_TEN = 22, MAX = 23, TRADE = 24, RESET = 25, CLOSE = 26,
            REVIEW = 27, SLIDER = 28, MODES = 29;
    static int command(final int control)
    {
        if (control >= SELL_FIRST && control < BUY_FIRST) return ThorExtendedCommands.MARKET_SELL;
        if (control >= BUY_FIRST && control < LESS_TEN) return ThorExtendedCommands.MARKET_BUY;
        if (control >= LESS_TEN && control <= MAX) return ThorExtendedCommands.MARKET_AMOUNT;
        if (control == TRADE) return ThorExtendedCommands.MARKET_TRADE;
        if (control == RESET) return ThorExtendedCommands.MARKET_RESET;
        if (control == CLOSE) return ThorExtendedCommands.MARKET_CLOSE;
        if (control == MODES) return ThorExtendedCommands.MARKET_MODES;
        return 0;
    }
    static int target(final int control, final ThorMarketState state)
    {
        if (control >= SELL_FIRST && control < LESS_TEN)
        {
            final int row = control < BUY_FIRST ? control - SELL_FIRST : control - BUY_FIRST;
            return row < state.count() ? state.id(row) : -1;
        }
        if (control >= LESS_TEN && control <= MAX)
        {
            final int delta = control == LESS_TEN ? -10 : control == LESS ? -1 : control == MORE ? 1 : 10;
            return control == MAX ? state.maximum()
                    : (int) Math.max(0L, Math.min(state.maximum(), (long) state.amount() + delta));
        }
        return -1;
    }
    static boolean enabled(final int control, final ThorMarketState state)
    {
        final int target = target(control, state);
        return state.allows(command(control), target)
                && (command(control) != ThorExtendedCommands.MARKET_AMOUNT || target != state.amount());
    }
    static boolean available(int control, ThorMarketState state, boolean reviewing)
    {
        if (control == REVIEW) return enabled(TRADE, state);
        if (reviewing) return control == TRADE && enabled(TRADE, state);
        if (control == SLIDER) return state.allows(ThorExtendedCommands.MARKET_AMOUNT, 0);
        return control != TRADE && enabled(control, state);
    }

    static float[] bounds(int control, ThorPresentationLayout layout, int count)
    {
        if (!layout.hasContent() || control < SELL_FIRST || control > MODES) return null;
        float left = layout.margin + layout.bevel * 3, width = layout.right - layout.bevel * 3 - left;
        float height = layout.contentHeight, gap = width * .012f;
        int columns, index;
        float top;
        if (control < LESS_TEN)
        {
            boolean give = control < BUY_FIRST;
            int row = control - (give ? SELL_FIRST : BUY_FIRST);
            if (row >= count) return null;
            columns = count > 8 ? 5 : 4;
            index = row % columns;
            top = (give ? .10f : .35f) + (row / columns) * .106f;
        }
        else if (control == SLIDER)
        {
            columns = 1;
            index = 0;
            top = .672f;
        }
        else
        {
            columns = 5;
            if (control <= MAX)
            {
                index = control - LESS_TEN;
                top = .782f;
            }
            else
            {
                index = control == CLOSE ? 0 : control == MODES ? 1 : control == RESET ? 2 : control == REVIEW ? 3 : 4;
                top = .892f;
            }
        }
        float w = (width - gap * (columns - 1)) / columns;
        float x = left + index * (w + gap), y = layout.margin + top * height;
        return new float[]{x, y, x + w, y + height * .098f};
    }

    static int sliderAmount(float x, float[] box, int maximum)
    {
        double fraction = ((double) (x - box[0]) / (box[2] - box[0]) - .05) / .90;
        return (int) Math.round(Math.max(0, Math.min(1, fraction)) * maximum);
    }

    static int at(float x, float y, ThorPresentationLayout layout, int count)
    {
        for (int control = SELL_FIRST; control <= MODES; ++control)
        {
            float[] b = bounds(control, layout, count);
            if (b != null && x >= b[0] && x < b[2] && y >= b[1] && y < b[3]) return control;
        }
        return 0;
    }
}
