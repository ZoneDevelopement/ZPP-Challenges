package dev.nandi0813.zppchallenges.gui;

import java.util.ArrayList;
import java.util.List;

/** Places icons in the middle of the 7 inner columns. */
public final class Layout {

    public static final int PAGE = 14;

    private Layout() {}

    /** Columns 1-7 for up to 7 icons, symmetric around the middle column. */
    static List<Integer> columns(int count) {
        List<Integer> columns = new ArrayList<>();
        int half = count / 2;
        for (int column = 4 - half; column <= 4 + half; column++)
            if (column != 4 || count % 2 == 1) columns.add(column);
        return columns;
    }

    /** Slots for up to 14 icons in two rows; more than 7 are split evenly. */
    static List<Integer> slots(int count, int firstRow, int secondRow) {
        List<Integer> slots = new ArrayList<>();
        int top = count <= 7 ? count : (count + 1) / 2;
        columns(top).forEach(column -> slots.add(firstRow * 9 + column));
        if (count > top) columns(count - top).forEach(column -> slots.add(secondRow * 9 + column));
        return slots;
    }
}
