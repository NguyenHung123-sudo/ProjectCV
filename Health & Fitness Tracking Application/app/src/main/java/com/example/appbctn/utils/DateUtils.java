package com.example.appbctn.utils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class DateUtils {
    // Note: Creating new instances locally instead of static to ensure thread safety
    private static SimpleDateFormat getDateFormat() { return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()); }
    private static SimpleDateFormat getTimeFormat() { return new SimpleDateFormat("HH:mm", Locale.getDefault()); }
    private static SimpleDateFormat getDisplayFormat() { return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()); }
    private static SimpleDateFormat getDayLabelFormat() { return new SimpleDateFormat("EEE", new Locale("vi","VN")); }

    public static String today() {
        return getDateFormat().format(new java.util.Date());
    }

    public static String currentTime() {
        return getTimeFormat().format(new java.util.Date());
    }

    public static String toDisplayDate(String dateStr) {
        try {
            java.util.Date d = getDateFormat().parse(dateStr);
            return getDisplayFormat().format(d);
        } catch (Exception e) { return dateStr; }
    }

    /** Lấy ngày cách today n ngày về trước */
    public static String daysAgo(int n) {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.add(java.util.Calendar.DAY_OF_YEAR, -n);
        return getDateFormat().format(cal.getTime());
    }

    /** Nhãn ngày ngắn: "T2", "T3"... cho biểu đồ */
    public static String shortDayLabel(String dateStr) {
        try {
            java.util.Date d = getDateFormat().parse(dateStr);
            return getDayLabelFormat().format(d);
        } catch (Exception e) { return dateStr; }
    }

    public static boolean isToday(String dateStr) {
        return today().equals(dateStr);
    }
}
