package com.corthon.core.utils;

/**
 * Formats a number of seconds as "2h 15m".
 */
public final class TimeFormat {

    private TimeFormat() {
    }

    public static String format(long totalSeconds) {
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        return hours + "h " + minutes + "m";
    }
}
