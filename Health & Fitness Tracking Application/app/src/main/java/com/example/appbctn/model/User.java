package com.example.appbctn.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "users")
public class User {
    @PrimaryKey(autoGenerate = true)
    public int id;

    // === Thông tin cá nhân ===
    public String name;
    public int age;
    public String gender;       // "male" / "female"
    public float height;        // cm
    public float weight;        // kg
    public int activityLevel;   // 1=Ít, 2=Vừa, 3=Nhiều
    public String goal;         // "lose_0.5" / "lose_1" / "maintain" / "gain"

    // === Mục tiêu sức khoẻ ===
    public int targetCalories;
    public int targetWaterMl;
    public float targetProtein; // g/day
    public float targetCarbs;   // g/day
    public float targetFat;     // g/day
    public int stepGoal;        // bước chân/ngày (default 10000)

    // === Xác thực tài khoản ===
    public String email;
    public String passwordHash;         // SHA-256(password + salt)
    public String salt;                 // random UUID per user
    public String securityQuestion;     // câu hỏi bảo mật
    public String securityAnswerHash;   // SHA-256(answer.toLowerCase())

    // === Cài đặt ===
    public boolean mealReminderEnabled;   // bật nhắc bữa ăn
    public boolean waterReminderEnabled;  // bật nhắc uống nước
    public int streakDays;                // số ngày liên tiếp mở app
    public String lastOpenDate;           // "yyyy-MM-dd"
    public String avatarUri;              // đường dẫn ảnh đại diện
}
