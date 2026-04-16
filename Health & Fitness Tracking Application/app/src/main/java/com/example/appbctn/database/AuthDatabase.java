package com.example.appbctn.database;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {Account.class}, version = 1, exportSchema = false)
public abstract class AuthDatabase extends RoomDatabase {
    private static volatile AuthDatabase INSTANCE;
    public abstract AccountDao accountDao();

    public static AuthDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AuthDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AuthDatabase.class,
                            "auth_global_db")
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
