package com.example.appbctn.worker;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.IBinder;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.example.appbctn.MainActivity;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.model.StepLog;
import com.example.appbctn.utils.AppExecutors;
import com.example.appbctn.utils.DateUtils;

public class StepTrackerService extends Service implements SensorEventListener {

    private static final String CHANNEL_ID = "step_tracker_channel";
    private SensorManager sensorManager;
    private Sensor accelSensor;
    
    private int currentDaySteps = 0;
    private String trackingDate = "";
    
    // Thuật toán đếm bước bằng Gia tốc kế (Accelerometer)
    private long lastStepTime = 0;
    
    // Inactivity Alert
    private android.os.Handler inactivityHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable inactivityRunnable;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (accelSensor != null) {
                // Tốc độ bình thường để lấy mẫu ổn định
                sensorManager.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_NORMAL);
            } else {
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> 
                    android.widget.Toast.makeText(getApplicationContext(), "⚠️ Điện thoại không có cảm biến gia tốc!", android.widget.Toast.LENGTH_LONG).show()
                );
            }
        }
        setupInactivityAlert();
    }
    
    private void setupInactivityAlert() {
        inactivityRunnable = new Runnable() {
            @Override
            public void run() {
                long currentTime = System.currentTimeMillis();
                
                // Nếu chưa có bước nào trong phiên, ta tính từ lúc bật Service
                if (lastStepTime == 0) lastStepTime = currentTime;
                
                // Cảnh báo nếu ngồi tĩnh quá 2 tiếng (2 * 3600 * 1000 ms)
                long idleTime = currentTime - lastStepTime;
                if (idleTime > 2 * 3600 * 1000) {
                    java.util.Calendar calendar = java.util.Calendar.getInstance();
                    int hour = calendar.get(java.util.Calendar.HOUR_OF_DAY);
                    
                    // Chỉ báo thức vào ban ngày (từ 8h đến 21h)
                    if (hour >= 8 && hour <= 21) {
                        showInactivityNotification();
                        // Để không nhắc liên yục, giả bộ như ta vừa hoạt động
                        lastStepTime = currentTime; 
                    }
                }
                
                // Lặp lại kiểm tra mỗi 30 phút
                inactivityHandler.postDelayed(this, 30 * 60 * 1000);
            }
        };
        inactivityHandler.postDelayed(inactivityRunnable, 30 * 60 * 1000); // Check lần đầu sau 30 phút
    }

    private void showInactivityNotification() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager == null) return;
        
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);
        
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Bạn đang ngồi quá lâu 🪑")
                .setContentText("Hãy đứng lên vươn vai và đi lại vài vòng cho lưu thông máu nhé!")
                .setContentIntent(pi)
                .setAutoCancel(true);
                
        manager.notify(1999, builder.build());
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(199, createNotification("Đang chạy ngầm để đếm bước chân ..."));
        
        trackingDate = DateUtils.today();
        AppExecutors.getInstance().diskIO().execute(() -> {
            StepLog log = AppDatabase.getInstance(getApplicationContext()).stepLogDao().getByDate(trackingDate);
            if (log != null) {
                currentDaySteps = log.steps;
                updateNotification();
            }
        });

        return START_STICKY;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];
            
            // Trọng lực trái đất ~ 9.8.
            double magnitude = Math.sqrt(x*x + y*y + z*z);
            
            // Khi người dùng bước đi, sẽ có lực tác động kéo magnitude vọt lên trên 10.5 ~ 11.5
            // Ta dùng 11.0 làm ngưỡng phát hiện có lực dập xuống của bước chân.
            if (magnitude > 11.0) {
                long currentTime = System.currentTimeMillis();
                
                // Tránh đếm trùng (hồi chiêu 350ms một bước)
                if (currentTime - lastStepTime > 350) {
                    lastStepTime = currentTime;
                    
                    String today = DateUtils.today();
                    if (!today.equals(trackingDate)) {
                        trackingDate = today;
                        currentDaySteps = 0;
                    }
                    
                    currentDaySteps++;
                    
                    // Lưu vào DB
                    saveSteps(today, currentDaySteps);
                    updateNotification();
                }
            }
        }
    }

    private void saveSteps(String date, int steps) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            com.example.appbctn.database.StepLogDao dao = AppDatabase.getInstance(getApplicationContext()).stepLogDao();
            StepLog existing = dao.getByDate(date);
            if (existing != null) {
                dao.updateSteps(date, steps);
            } else {
                StepLog log = new StepLog();
                log.date = date;
                log.steps = steps;
                dao.insert(log);
            }
        });
    }

    private void updateNotification() {
        Notification notification = createNotification("Hôm nay: " + currentDaySteps + " bước 👟");
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.notify(199, notification);
        }
    }

    private Notification createNotification(String text) {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this,
                0, notificationIntent, PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Máy đếm bước chân rảnh tay")
                .setContentText(text)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                CHANNEL_ID, "Step Tracker Service", NotificationManager.IMPORTANCE_LOW);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(serviceChannel);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    @Nullable
    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        if (inactivityHandler != null && inactivityRunnable != null) {
            inactivityHandler.removeCallbacks(inactivityRunnable);
        }
    }
}
