package com.example.appbctn.worker;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.app.PendingIntent;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.*;
import com.example.appbctn.MainActivity;
import com.example.appbctn.R;
import java.util.concurrent.TimeUnit;

public class WaterReminderWorker extends Worker {

    private static final String CHANNEL_ID   = "water_reminder_channel";
    private static final int    NOTIF_ID     = 1001;

    public WaterReminderWorker(@NonNull Context ctx, @NonNull WorkerParameters params) {
        super(ctx, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        showNotification();
        return Result.success();
    }

    private void showNotification() {
        NotificationManager manager =
                (NotificationManager) getApplicationContext().getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Nhắc uống nước", NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("Thông báo nhắc nhở uống nước định kỳ");
            manager.createNotificationChannel(channel);
        }

        // Chọn nội dung ngẫu nhiên để không nhàm chán
        String[] messages = {
                "💧 Đã đến giờ uống nước rồi! Hãy uống ít nhất 1 ly nhé.",
                "🥤 Cơ thể bạn cần nước! Hãy uống ngay để khỏe hơn.",
                "💦 Nhắc nhở: Uống đủ nước giúp trao đổi chất tốt hơn!",
                "🌊 Mở app và ghi lại lượng nước vừa uống nhé!"
        };
        int pick = (int)(Math.random() * messages.length);

        Intent intent = new Intent(getApplicationContext(), MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                getApplicationContext(), 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(getApplicationContext(), CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_water)
                .setContentTitle("HealthTrack - Uống nước thôi!")
                .setContentText(messages[pick])
                .setStyle(new NotificationCompat.BigTextStyle().bigText(messages[pick]))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        manager.notify(NOTIF_ID, builder.build());
    }

    /** Đăng ký chạy nhắc nhở mỗi 2 tiếng */
    public static void schedule(Context context) {
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                WaterReminderWorker.class, 2, TimeUnit.HOURS)
                .setInitialDelay(30, TimeUnit.MINUTES)
                .build();

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "water_reminder",
                ExistingPeriodicWorkPolicy.KEEP,
                request
        );
    }

    /** Hủy nhắc nhở */
    public static void cancel(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork("water_reminder");
    }
}
