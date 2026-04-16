package com.example.appbctn.receiver;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import java.util.Calendar;

public class ReminderManager {
    public static void setupReminders(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;
        
        // 1. Uống nước (Mỗi 2 tiếng)
        Intent waterIntent = new Intent(context, ReminderReceiver.class);
        waterIntent.putExtra("REMINDER_TYPE", "WATER");
        PendingIntent waterPi = PendingIntent.getBroadcast(
                context, 1001, waterIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                
        alarmManager.setInexactRepeating(AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + AlarmManager.INTERVAL_HOUR * 2,
                AlarmManager.INTERVAL_HOUR * 2, waterPi);

        // 2. Nhắc nhở Ăn uống & Ngủ
        scheduleDailyAlarm(context, alarmManager, 2001, "MEAL", 7, 30); // Bữa sáng
        scheduleDailyAlarm(context, alarmManager, 2002, "MEAL", 12, 0); // Bữa trưa
        scheduleDailyAlarm(context, alarmManager, 2003, "MEAL", 19, 0); // Bữa tối
        
        scheduleDailyAlarm(context, alarmManager, 3001, "SLEEP", 22, 30); // Ngủ
    }

    private static void scheduleDailyAlarm(Context context, AlarmManager alarmManager, int requestCode, String type, int hour, int minute) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra("REMINDER_TYPE", type);
        PendingIntent pi = PendingIntent.getBroadcast(
                context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);

        if (calendar.getTimeInMillis() < System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        // Lặp báo thức mỗi ngày
        alarmManager.setInexactRepeating(AlarmManager.RTC_WAKEUP,
                calendar.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY, pi);
    }
}
