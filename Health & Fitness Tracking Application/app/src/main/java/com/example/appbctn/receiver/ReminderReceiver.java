package com.example.appbctn.receiver;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;

import com.example.appbctn.MainActivity;

public class ReminderReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "smart_reminder_channel";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            // Khởi động lại các báo thức khi máy vừa bật lại
            ReminderManager.setupReminders(context);
            return;
        }

        String type = intent.getStringExtra("REMINDER_TYPE");
        String title = "Health App";
        String content = "Đến giờ theo dõi sức khỏe rùi!";

        if ("WATER".equals(type)) {
            title = "Uống nước thôi!";
            content = "1 cốc nước giúp bạn tỉnh táo và khỏe mạnh. Uống ngay nhé 💧";
        } else if ("MEAL".equals(type)) {
            title = "Đã tới giờ ăn 🍽️";
            content = "Đừng quên ghi lại nhật ký bữa ăn của bạn nha.";
        } else if ("SLEEP".equals(type)) {
            title = "Giờ ngủ sắp tới 🌙";
            content = "Buông điện thoại xuống và chuẩn bị lên giường thôi.";
        }

        showNotification(context, title, content, type != null ? type.hashCode() : 0);
    }

    private void showNotification(Context context, String title, String content, int id) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Smart Reminders", NotificationManager.IMPORTANCE_DEFAULT);
            manager.createNotificationChannel(channel);
        }

        Intent mainIntent = new Intent(context, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(context, 0, mainIntent, PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(content)
                .setContentIntent(pi)
                .setAutoCancel(true);

        manager.notify(id, builder.build());
    }
}
