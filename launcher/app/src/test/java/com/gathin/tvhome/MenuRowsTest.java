package com.gathin.tvhome;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class MenuRowsTest {
    private static final int UP = -1, DOWN = 1;

    @Test public void theNeighbourIsNext() {
        boolean[] rows = {true, true, true};
        assertEquals(2, MenuRows.next(rows, 1, DOWN));
        assertEquals(0, MenuRows.next(rows, 1, UP));
    }

    @Test public void bothEndsWrap() {
        boolean[] rows = {true, true, true};
        assertEquals(0, MenuRows.next(rows, 2, DOWN));
        assertEquals(2, MenuRows.next(rows, 0, UP));
    }

    @Test public void separatorsAreSkipped() {
        boolean[] rows = {true, false, true};
        assertEquals(2, MenuRows.next(rows, 0, DOWN));
        assertEquals(0, MenuRows.next(rows, 2, UP));
    }

    @Test public void hiddenRowsAtTheEndsAreSkipped() {
        boolean[] rows = {false, true, true, false};
        assertEquals(1, MenuRows.next(rows, 2, DOWN));
        assertEquals(2, MenuRows.next(rows, 1, UP));
    }

    @Test public void theOnlyUsableRowStaysPut() {
        boolean[] rows = {false, true, false};
        assertEquals(1, MenuRows.next(rows, 1, DOWN));
        assertEquals(1, MenuRows.next(rows, 1, UP));
    }
}
