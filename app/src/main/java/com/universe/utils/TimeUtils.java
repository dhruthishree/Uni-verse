package com.universe.utils;

/**
 * NEW UTILITY — Converts epoch milliseconds to a human-readable relative time string.
 *
 * Usage:
 *   String rel = TimeUtils.getRelativeTime(post.getTimestamp());
 *   // Returns: "Just now", "5m ago", "2h ago", "3d ago", "1w ago", "2mo ago", "1y ago"
 */
public class TimeUtils {

    public static String getRelativeTime(long timestampMillis) {
        long diff = System.currentTimeMillis() - timestampMillis;

        if (diff < 60_000) return "Just now";

        long minutes = diff / 60_000;
        if (minutes < 60) return minutes + "m ago";

        long hours = minutes / 60;
        if (hours < 24) return hours + "h ago";

        long days = hours / 24;
        if (days < 7) return days + "d ago";

        long weeks = days / 7;
        if (weeks < 4) return weeks + "w ago";

        long months = days / 30;
        if (months < 12) return months + "mo ago";

        return (days / 365) + "y ago";
    }
}
