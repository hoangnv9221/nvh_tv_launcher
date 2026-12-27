package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.time.LocalDate;
import org.junit.Test;

public class HolidayThemeTest {

    private static void on(String theme, String... dates) {
        for (String date : dates) assertEquals(date, theme, HolidayTheme.on(LocalDate.parse(date)));
    }

    /** The theme covers first..last and neither the day before nor the day after. */
    private static void window(String theme, String first, String last) {
        LocalDate from = LocalDate.parse(first), to = LocalDate.parse(last);
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) assertEquals(d.toString(), theme, HolidayTheme.on(d));
        assertNotEquals(theme, HolidayTheme.on(from.minusDays(1)));
        assertNotEquals(theme, HolidayTheme.on(to.plusDays(1)));
    }

    @Test
    public void newYearsDaysOfTheLunarCalendar() {
        on(HolidayTheme.TET, "2023-01-22", "2024-02-10", "2025-01-29", "2026-02-17", "2027-02-06", "2028-01-26",
                "2029-02-13", "2030-02-02", "2031-01-23", "2032-02-11", "2033-01-31", "2034-02-19", "2035-02-08");
    }

    @Test
    public void tetRunsFromTheFifteenthOfTheTwelfthMonthToTheTenth() {
        window(HolidayTheme.TET, "2027-01-22", "2027-02-15");   // new year 6 February, the 12th month has 29 days
        window(HolidayTheme.TET, "2023-01-06", "2023-01-31");   // new year 22 January, the 12th month has 30 days
    }

    @Test
    public void hungKingsDay() {
        on(HolidayTheme.HUNG_KINGS, "2023-04-29", "2024-04-18", "2025-04-07", "2026-04-26", "2027-04-16");
        window(HolidayTheme.HUNG_KINGS, "2027-04-11", "2027-04-17");
    }

    @Test
    public void midAutumn() {
        on(HolidayTheme.MID_AUTUMN, "2023-09-29", "2024-09-17", "2025-10-06", "2026-09-25", "2027-09-15");
        window(HolidayTheme.MID_AUTUMN, "2026-09-11", "2026-09-26");
    }

    @Test
    public void aLeapMonthDoesNotRepeatItsHoliday() {
        // 2052 has a leap 8th month: 24 August to 22 September is the 8th, the days after it repeat it.
        LocalDate leap = null;
        int days = 0;
        for (LocalDate d = LocalDate.of(2052, 1, 1); d.getYear() == 2052; d = d.plusDays(1)) {
            int[] l = Lunar.fromSolar(d.getDayOfMonth(), d.getMonthValue(), d.getYear(), 7);
            if (HolidayTheme.MID_AUTUMN.equals(HolidayTheme.on(d))) days++;
            if (l[1] == 8 && l[3] == 1 && l[0] == 15) leap = d;
        }
        assertEquals(16, days);
        assertEquals(HolidayTheme.AUTUMN, HolidayTheme.on(leap));
    }

    @Test
    public void everyLunarHolidayComesOnceAYear() {
        for (int year = 2024; year <= 2060; year++) {
            int hung = 0, moon = 0, tet = 0;
            for (LocalDate d = LocalDate.of(year, 1, 1); d.getYear() == year; d = d.plusDays(1)) {
                String theme = HolidayTheme.on(d);
                if (theme.equals(HolidayTheme.HUNG_KINGS)) hung++;
                if (theme.equals(HolidayTheme.MID_AUTUMN)) moon++;
                if (theme.equals(HolidayTheme.TET)) tet++;
            }
            assertEquals("" + year, 7, hung);
            assertEquals("" + year, 16, moon);
            assertTrue(year + ": " + tet, tet == 25 || tet == 26);
        }
    }

    @Test
    public void solarHolidays() {
        window(HolidayTheme.HALLOWEEN, "2026-10-15", "2026-10-31");
        window(HolidayTheme.CHRISTMAS, "2026-12-01", "2026-12-26");
        window(HolidayTheme.NATIONAL_DAY, "2026-08-28", "2026-09-03");
        window(HolidayTheme.REUNIFICATION, "2027-04-25", "2027-05-02");
    }

    @Test
    public void newYearCrossesTheYearBoundary() {
        window(HolidayTheme.NEW_YEAR, "2026-12-27", "2027-01-02");
        window(HolidayTheme.NEW_YEAR, "2027-12-27", "2028-01-02");
    }

    @Test
    public void lunarHolidaysWinOverSolarOnes() {
        on(HolidayTheme.HUNG_KINGS, "2026-04-26", "2026-04-27");       // 10 and 11 of the 3rd month, inside 25/4 to 2/5
        on(HolidayTheme.REUNIFICATION, "2026-04-28", "2026-04-30", "2026-05-01");
        on(HolidayTheme.MID_AUTUMN, "2027-09-02");                      // the 8th month has begun
    }

    @Test
    public void seasonsFillTheRest() {
        on(HolidayTheme.WINTER, "2026-11-15", "2027-01-10");
        on(HolidayTheme.SPRING, "2027-03-01", "2027-04-20");
        on(HolidayTheme.SUMMER, "2027-05-03", "2027-07-31");
        on(HolidayTheme.AUTUMN, "2026-08-05", "2026-10-10");
    }

    @Test
    public void everyDateHasAKnownTheme() {
        for (LocalDate d = LocalDate.of(2024, 1, 1); d.getYear() < 2040; d = d.plusDays(1)) {
            assertTrue(d.toString(), HolidayTheme.ALL.contains(HolidayTheme.on(d)));
        }
    }

    @Test
    public void aHandChoiceWinsAndOffIsOff() {
        LocalDate christmas = LocalDate.of(2026, 12, 25);
        assertEquals(HolidayTheme.TET, HolidayTheme.resolve(true, HolidayTheme.TET, christmas));
        assertEquals("", HolidayTheme.resolve(true, HolidayTheme.CHOICE_OFF, christmas));
        assertEquals(HolidayTheme.CHRISTMAS, HolidayTheme.resolve(true, null, christmas));
        assertEquals(HolidayTheme.CHRISTMAS, HolidayTheme.resolve(true, "removed-theme", christmas));
        assertEquals("", HolidayTheme.resolve(false, HolidayTheme.TET, christmas));
    }

    @Test
    public void everyThemeHasItsPictureInTheApk() {
        for (String theme : HolidayTheme.ALL) {
            File picture = new File("src/main/assets/wallpapers", HolidayTheme.PICTURE_PREFIX + theme + ".webp");
            assertTrue(picture.getPath(), picture.length() > 0);
        }
    }

    @Test
    public void onlyTheFourSeasonsAreSeasons() {
        int seasons = 0;
        for (String theme : HolidayTheme.ALL) if (HolidayTheme.isSeason(theme)) seasons++;
        assertEquals(4, seasons);
        assertFalse(HolidayTheme.isSeason(HolidayTheme.TET));
    }
}
