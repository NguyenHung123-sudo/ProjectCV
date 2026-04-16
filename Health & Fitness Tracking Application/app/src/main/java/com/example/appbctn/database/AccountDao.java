package com.example.appbctn.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao
public interface AccountDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insert(Account account);

    /** Upsert: Insert hoặc replace nếu đã tồn tại (dùng cho Social Login) */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(Account account);

    @Query("SELECT * FROM accounts WHERE email = :email AND password = :password LIMIT 1")
    Account login(String email, String password);

    @Query("SELECT * FROM accounts WHERE email = :email LIMIT 1")
    Account findByEmail(String email);

    @Query("SELECT COUNT(*) FROM accounts WHERE email = :email")
    int checkEmailExists(String email);

    @Query("SELECT COUNT(*) FROM accounts WHERE phone = :phone")
    int checkPhoneExists(String phone);

    @Query("UPDATE accounts SET password = :newPassword WHERE email = :email")
    void updatePassword(String email, String newPassword);
}
