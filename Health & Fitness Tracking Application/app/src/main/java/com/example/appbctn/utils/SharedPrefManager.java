package com.example.appbctn.utils;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Quản lý trạng thái người dùng: đã onboard chưa, ID, tài khoản, remember me
 */
public class SharedPrefManager {
    private static final String PREF_NAME       = "health_tracker_prefs";
    private static final String KEY_IS_SETUP    = "is_setup_done";
    private static final String KEY_HAS_ACCOUNT = "has_account";
    private static final String KEY_USER_ID     = "user_id";
    private static final String KEY_USER_NAME   = "user_name";
    private static final String KEY_USER_EMAIL  = "user_email";
    private static final String KEY_REMEMBER_ME = "remember_me";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_STEP_TRACKER = "step_tracker_enabled";

    private static SharedPrefManager instance;
    private final SharedPreferences prefs;

    private SharedPrefManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized SharedPrefManager getInstance(Context context) {
        if (instance == null) {
            instance = new SharedPrefManager(context.getApplicationContext());
        }
        return instance;
    }

    // ===== Setup / Onboarding =====

    public boolean isSetupDone() {
        return prefs.getBoolean(KEY_IS_SETUP, false);
    }

    public void setSetupDone(boolean done) {
        prefs.edit().putBoolean(KEY_IS_SETUP, done).apply();
    }

    // ===== Account =====

    /** Đã tạo tài khoản chưa (Register) */
    public boolean hasAccount() {
        return prefs.getBoolean(KEY_HAS_ACCOUNT, false);
    }

    public void setHasAccount(boolean has) {
        prefs.edit().putBoolean(KEY_HAS_ACCOUNT, has).apply();
    }

    // ===== Login session =====

    /** Đang đăng nhập (session active) */
    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    public void setLoggedIn(boolean loggedIn) {
        prefs.edit().putBoolean(KEY_IS_LOGGED_IN, loggedIn).apply();
    }

    // ===== Remember Me =====

    public boolean isRememberMe() {
        return prefs.getBoolean(KEY_REMEMBER_ME, false);
    }

    public void setRememberMe(boolean remember) {
        prefs.edit().putBoolean(KEY_REMEMBER_ME, remember).apply();
    }

    // ===== User Info =====

    public int getUserId() {
        return prefs.getInt(KEY_USER_ID, -1);
    }

    public void setUserId(int id) {
        prefs.edit().putInt(KEY_USER_ID, id).apply();
    }

    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, "");
    }

    public void setUserName(String name) {
        prefs.edit().putString(KEY_USER_NAME, name).apply();
    }

    public String getUserEmail() {
        return prefs.getString(KEY_USER_EMAIL, "");
    }

    public void setUserEmail(String email) {
        prefs.edit().putString(KEY_USER_EMAIL, email).apply();
    }

    // ===== App Settings =====
    public boolean isStepTrackerEnabled() {
        return prefs.getBoolean(KEY_STEP_TRACKER, true);
    }

    public void setStepTrackerEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_STEP_TRACKER, enabled).apply();
    }

    // ===== Logout =====

    /**
     * Đăng xuất nhưng giữ tài khoản (nếu remember_me=false → về Login)
     */
    public void logout() {
        boolean remember = isRememberMe();
        String email = getUserEmail();
        String name  = getUserName();
        prefs.edit().clear().apply();
        setHasAccount(true);
        if (remember) {
            setRememberMe(true);
            setUserEmail(email);
            setUserName(name);
        }
    }

    /** Xóa hoàn toàn (Reset app) */
    public void clear() {
        prefs.edit().clear().apply();
    }
}
