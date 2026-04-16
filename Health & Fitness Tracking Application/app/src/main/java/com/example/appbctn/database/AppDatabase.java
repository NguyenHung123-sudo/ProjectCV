package com.example.appbctn.database;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import com.example.appbctn.model.*;

@Database(entities = {
        User.class,
        FoodItem.class,
        MealLog.class,
        WaterLog.class,
        WeightEntry.class,
        ExerciseLog.class,
        StepLog.class,
        SleepLog.class,
        MedicationLog.class,
        HeartRateLog.class
}, version = 8, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    private static volatile AppDatabase INSTANCE;

    public abstract UserDao userDao();
    public abstract FoodItemDao foodItemDao();
    public abstract MealLogDao mealLogDao();
    public abstract WaterLogDao waterLogDao();
    public abstract WeightEntryDao weightEntryDao();
    public abstract ExerciseLogDao exerciseLogDao();
    public abstract StepLogDao stepLogDao();
    public abstract SleepLogDao sleepLogDao();
    public abstract MedicationLogDao medicationLogDao();
    public abstract HeartRateLogDao heartRateLogDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    String email = com.example.appbctn.utils.SharedPrefManager.getInstance(context).getUserEmail();
                    String dbName = "health_tracker_db";
                    if (email != null && !email.isEmpty()) {
                        dbName += "_" + email.replace("@", "_").replace(".", "_");
                    }
                    
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            dbName)
                            .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
    
    // Migration từ v5 lên v6: Thêm cột barcode vào food_items
    static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE food_items ADD COLUMN barcode TEXT");
        }
    };

    // Migration từ v6 lên v7: Thêm bảng HeartRateLog
    static final Migration MIGRATION_6_7 = new Migration(6, 7) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `heart_rate_logs` (`date` TEXT NOT NULL, `avgHeartRate` INTEGER NOT NULL, `maxHeartRate` INTEGER NOT NULL, `minHeartRate` INTEGER NOT NULL, PRIMARY KEY(`date`))");
        }
    };
    
    // Migration từ v7 lên v8: Thêm avatar Uri
    static final Migration MIGRATION_7_8 = new Migration(7, 8) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE users ADD COLUMN avatarUri TEXT");
        }
    };
    
    // Gọi hàm này khi Logout để reset lại kết nối DB cho tài khoản mới
    public static void clearInstance() {
        if (INSTANCE != null) {
            if (INSTANCE.isOpen()) {
                INSTANCE.close();
            }
            INSTANCE = null;
        }
    }
}
