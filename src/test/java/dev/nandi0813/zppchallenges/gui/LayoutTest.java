package dev.nandi0813.zppchallenges.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class LayoutTest {

    @Test
    void iconsAreCentered() {
        assertEquals(List.of(4), Layout.columns(1));
        assertEquals(List.of(3, 5), Layout.columns(2));
        assertEquals(List.of(2, 3, 4, 5, 6), Layout.columns(5));
        assertEquals(List.of(1, 2, 3, 5, 6, 7), Layout.columns(6));
    }

    @Test
    void everyPageSizeFitsWithoutOverlap() {
        for (int count = 0; count <= Layout.PAGE; count++) {
            List<Integer> slots = Layout.slots(count, 1, 3);
            assertEquals(count, new HashSet<>(slots).size());
            for (int slot : slots) assertEquals(true, slot % 9 >= 1 && slot % 9 <= 7);
        }
        assertEquals(List.of(11, 12, 14, 15, 29, 30, 32, 33), Layout.slots(8, 1, 3));
    }
}
