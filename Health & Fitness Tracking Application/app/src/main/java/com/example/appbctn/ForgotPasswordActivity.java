package com.example.appbctn;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;

import com.example.appbctn.database.AuthDatabase;
import com.example.appbctn.utils.AppExecutors;

import java.util.Random;

public class ForgotPasswordActivity extends AppCompatActivity {

    private EditText etEmail, etOtp, etNewPass;
    private Button btnSendOtp, btnResetPass;
    private LinearLayout llOtpSection;
    private TextView tvDesc;

    private String generatedOtp = "";
    private String validatedEmail = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        etEmail = findViewById(R.id.et_forgot_email);
        etOtp = findViewById(R.id.et_otp_code);
        etNewPass = findViewById(R.id.et_new_password);
        btnSendOtp = findViewById(R.id.btn_send_otp);
        btnResetPass = findViewById(R.id.btn_reset_password);
        llOtpSection = findViewById(R.id.ll_otp_section);
        tvDesc = findViewById(R.id.tv_desc);

        btnSendOtp.setOnClickListener(v -> requestOtp());
        btnResetPass.setOnClickListener(v -> resetPassword());
    }

    private void requestOtp() {
        String email = etEmail.getText().toString().trim();
        if (TextUtils.isEmpty(email)) {
            Toast.makeText(this, "Vui lòng nhập Email", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSendOtp.setEnabled(false);
        AppExecutors.getInstance().diskIO().execute(() -> {
            int exists = AuthDatabase.getInstance(this).accountDao().checkEmailExists(email);

            AppExecutors.getInstance().mainThread().execute(() -> {
                btnSendOtp.setEnabled(true);
                if (exists > 0) {
                    validatedEmail = email;
                    generatedOtp = String.valueOf(new Random().nextInt(900000) + 100000); // Sinh OTP 6 số
                    
                    sendMockPushNotification(generatedOtp);
                    Toast.makeText(this, "OTP đã được gửi về Thư tín (Mô phỏng)", Toast.LENGTH_LONG).show();

                    // Chuyển UI
                    btnSendOtp.setVisibility(View.GONE);
                    etEmail.setEnabled(false);
                    tvDesc.setText("OTP đã được gửi đi! Vui lòng kiểm tra Hộp Thư/Thông Báo của bạn.");
                    llOtpSection.setVisibility(View.VISIBLE);

                } else {
                    Toast.makeText(this, "Tài khoản không tồn tại trên hệ thống!", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void resetPassword() {
        String enteredOtp = etOtp.getText().toString().trim();
        String newPass = etNewPass.getText().toString().trim();

        if (!enteredOtp.equals(generatedOtp)) {
            Toast.makeText(this, "Mã OTP không chính xác!", Toast.LENGTH_SHORT).show();
            return;
        }
        if (newPass.length() < 6) {
            Toast.makeText(this, "Mật khẩu quá yếu (Yêu cầu > 6 ký tự).", Toast.LENGTH_SHORT).show();
            return;
        }

        btnResetPass.setEnabled(false);
        AppExecutors.getInstance().diskIO().execute(() -> {
            AuthDatabase.getInstance(this).accountDao().updatePassword(validatedEmail, newPass);

            AppExecutors.getInstance().mainThread().execute(() -> {
                Toast.makeText(this, "Đặt lại mật khẩu THÀNH CÔNG! Vui lòng đăng nhập lại.", Toast.LENGTH_LONG).show();
                startActivity(new Intent(this, LoginActivity.class));
                finishAffinity();
            });
        });
    }

    private void sendMockPushNotification(String otp) {
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        String channelId = "auth_channel";
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "Thông báo Hệ Thống", NotificationManager.IMPORTANCE_HIGH);
            manager.createNotificationChannel(channel);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_email)
                .setContentTitle("Hệ thống App BCTN - Khôi phục MK")
                .setContentText("Mã Xác Thực (OTP) của bạn là: " + otp)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        manager.notify(8888, builder.build());
    }
}
