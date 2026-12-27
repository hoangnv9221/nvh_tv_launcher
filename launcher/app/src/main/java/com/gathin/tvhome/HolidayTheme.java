package com.gathin.tvhome;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Which holiday or season theme Home wears on a date (config holiday_themes). Lunar holidays come first, then
 * solar ones, then the season, so every date has a theme. Lunar dates are Vietnamese (UTC+7) whatever the
 * locale: the holidays are Vietnamese ones. Pure date logic, no Android.
 */
final class HolidayTheme {
    static final String TET = "tet";
    static final String HUNG_KINGS = "hung";
    static final String MID_AUTUMN = "midautumn";
    static final String NEW_YEAR = "newyear";
    static final String REUNIFICATION = "reunification";
    static final String NATIONAL_DAY = "national";
    static final String HALLOWEEN = Festival.HALLOWEEN;
    static final String CHRISTMAS = "christmas";
    static final String SPRING = "spring";
    static final String SUMMER = "summer";
    static final String AUTUMN = "autumn";
    static final String WINTER = "winter";

    /** Every theme, in the order of the arrays holiday_names and holiday_greetings (res/values/holiday.xml). */
    static final List<String> ALL = Collections.unmodifiableList(Arrays.asList(
            NEW_YEAR, TET, HUNG_KINGS, REUNIFICATION, NATIONAL_DAY, MID_AUTUMN, HALLOWEEN, CHRISTMAS,
            SPRING, SUMMER, AUTUMN, WINTER));

    /** The hand choice in Launcher settings that turns the themes off; no choice at all is automatic. */
    static final String CHOICE_OFF = "off";

    /** Theme pictures for the holidays are wallpapers/holiday-{theme}.webp (or .jpg, .png). */
    static final String PICTURE_PREFIX = "holiday-";

    private static final double VIETNAM = 7;

    private HolidayTheme() {
    }

    /** The theme to show: a hand choice, or the date's when nothing (or something unknown) was chosen; "" for none. */
    static String resolve(boolean enabled, String choice, LocalDate today) {
        if (!enabled || CHOICE_OFF.equals(choice)) return "";
        return ALL.contains(choice) ? choice : on(today);
    }

    /** The date's theme: never null or empty. */
    static String on(LocalDate date) {
        String lunar = lunarHoliday(Lunar.fromSolar(date.getDayOfMonth(), date.getMonthValue(), date.getYear(), VIETNAM));
        if (lunar != null) return lunar;
        String solar = solarHoliday(date.getMonthValue(), date.getDayOfMonth());
        return solar != null ? solar : season(date.getMonthValue());
    }

    /** {day, month, year, leap} of the lunar calendar. A leap month repeats a month, not its holiday. */
    private static String lunarHoliday(int[] lunar) {
        if (lunar[3] == 1) return null;
        int day = lunar[0], month = lunar[1];
        if (month == 12 && day >= 15 || month == 1 && day <= 10) return TET;
        if (month == 3 && day >= 5 && day <= 11) return HUNG_KINGS;     // 10/3
        if (month == 8 && day <= 16) return MID_AUTUMN;                 // 15/8
        return null;
    }

    private static String solarHoliday(int month, int day) {
        int md = month * 100 + day;
        if (md >= 1227 || md <= 102) return NEW_YEAR;
        if (md >= 425 && md <= 502) return REUNIFICATION;   // 30/4 and 1/5
        if (md >= 828 && md <= 903) return NATIONAL_DAY;    // 2/9
        if (md >= 1015 && md <= 1031) return HALLOWEEN;
        if (md >= 1201 && md <= 1226) return CHRISTMAS;
        return null;
    }

    /** Spring February to April, summer May to July, autumn August to October, winter November to January. */
    private static String season(int month) {
        if (month >= 2 && month <= 4) return SPRING;
        if (month >= 5 && month <= 7) return SUMMER;
        if (month >= 8 && month <= 10) return AUTUMN;
        return WINTER;
    }

    static boolean isSeason(String theme) {
        return SPRING.equals(theme) || SUMMER.equals(theme) || AUTUMN.equals(theme) || WINTER.equals(theme);
    }

    /** The focus glow's colour, 0xAARRGGBB. */
    static int accent(String theme) {
        switch (theme) {
            case TET: return 0xFFFFC53D;
            case HUNG_KINGS: return 0xFFE8A54B;
            case MID_AUTUMN: return 0xFFFFB04A;
            case NEW_YEAR: return 0xFFFFD98A;
            case REUNIFICATION:
            case NATIONAL_DAY: return 0xFFFFCB3D;
            case HALLOWEEN: return Festival.PUMPKIN;
            case CHRISTMAS: return 0xFFFF6B5E;
            case SPRING: return 0xFFA4E05C;
            case SUMMER: return 0xFF4FD6E8;
            case AUTUMN: return 0xFFFF9A4D;
            default: return 0xFF9CCBFF;
        }
    }

    /** What drifts down Home for a few seconds, a {@link DriftView} kind. */
    static int drift(String theme) {
        switch (theme) {
            case TET: return DriftView.PETALS;
            case SPRING: return DriftView.YOUNG_LEAVES;
            case CHRISTMAS:
            case WINTER: return DriftView.SNOW;
            case MID_AUTUMN:
            case AUTUMN: return DriftView.LEAVES;
            case SUMMER: return DriftView.FIREFLIES;
            default: return DriftView.SPARKS;
        }
    }

    /** Whether a file in the theme's wallpapers/ belongs to a holiday theme rather than to its own collection. */
    static boolean isPicture(String fileName) {
        return fileName.startsWith(PICTURE_PREFIX);
    }
}
