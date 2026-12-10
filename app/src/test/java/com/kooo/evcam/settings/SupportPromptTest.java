package com.kooo.evcam.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SupportPromptTest {

    private static final long DAY = 24L * 60 * 60 * 1000;
    private static final long T0 = 1_800_000_000_000L;

    @Test
    public void intervalIsSevenDays() {
        assertEquals(7, SupportPrompt.INTERVAL_DAYS);
        assertEquals(7 * DAY, SupportPrompt.INTERVAL_MS);
    }

    @Test
    public void notBeforeFirstRunIsKnown() {
        assertFalse(SupportPrompt.due(T0, 0, 0, false));
    }

    @Test
    public void countsSevenDaysFromFirstRun() {
        assertFalse(SupportPrompt.due(T0, T0, 0, false));
        assertFalse(SupportPrompt.due(T0 + 7 * DAY - 1, T0, 0, false));
        assertTrue(SupportPrompt.due(T0 + 7 * DAY, T0, 0, false));
    }

    @Test
    public void thenSevenDaysFromLastShown() {
        long shown = T0 + 9 * DAY;
        assertFalse(SupportPrompt.due(shown + 6 * DAY, T0, shown, false));
        assertTrue(SupportPrompt.due(shown + 7 * DAY, T0, shown, false));
    }

    @Test
    public void neverAfterOptOut() {
        assertFalse(SupportPrompt.due(T0 + 100 * DAY, T0, 0, true));
    }

    @Test
    public void onlyAtACalmMoment() {
        assertTrue(SupportPrompt.goodMoment(false, false, false));
        assertFalse(SupportPrompt.goodMoment(true, false, false));
        assertFalse(SupportPrompt.goodMoment(false, true, false));
        assertFalse(SupportPrompt.goodMoment(false, false, true));
    }
}
