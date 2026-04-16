package com.example.appbctn.database;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.example.appbctn.model.User;

@Dao
public interface UserDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(User user);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertGetId(User user);

    @Update
    void update(User user);

    @Query("DELETE FROM users")
    void deleteAll();

    @Query("SELECT * FROM users LIMIT 1")
    User getUser();

    @Query("SELECT * FROM users LIMIT 1")
    LiveData<User> getUserLive();

    /** Tìm theo email — dùng cho Login & Forgot Password */
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    User findByEmail(String email);

    /** Kiểm tra email đã tồn tại chưa — dùng khi Register */
    @Query("SELECT COUNT(*) FROM users WHERE email = :email")
    int countByEmail(String email);

    /** Cập nhật streak + lastOpenDate */
    @Query("UPDATE users SET streakDays = :streak, lastOpenDate = :date WHERE id = :userId")
    void updateStreak(int userId, int streak, String date);
}
