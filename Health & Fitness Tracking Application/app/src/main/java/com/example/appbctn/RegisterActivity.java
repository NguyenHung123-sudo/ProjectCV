package com.example.appbctn;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.appbctn.database.Account;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.database.AuthDatabase;
import com.example.appbctn.utils.AppExecutors;
import com.example.appbctn.utils.SharedPrefManager;

public class RegisterActivity extends AppCompatActivity {

    private EditText etName, etEmail, etPhone, etPass, etConfirmPass;
    private Button btnRegister;
    private TextView tvLoginNow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etName = findViewById(R.id.et_reg_name);
        etEmail = findViewById(R.id.et_reg_email);
        etPhone = findViewById(R.id.et_reg_phone);
        etPass = findViewById(R.id.et_reg_password);
        etConfirmPass = findViewById(R.id.et_reg_confirm_password);
        btnRegister = findViewById(R.id.btn_register);
        tvLoginNow = findViewById(R.id.tv_login_now);

        btnRegister.setOnClickListener(v -> attemptRegister());
        tvLoginNow.setOnClickListener(v -> finish());
    }

    private void attemptRegister() {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String pass = etPass.getText().toString().trim();
        String confirmPass = etConfirmPass.getText().toString().trim();

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(email) || TextUtils.isEmpty(phone)
                || TextUtils.isEmpty(pass) || TextUtils.isEmpty(confirmPass)) {
            Toast.makeText(this, "Vui lòng nhập đủ các thông tin", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Email không hợp lệ!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (phone.length() < 9 || phone.length() > 11) {
            Toast.makeText(this, "Số điện thoại sai định dạng!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (pass.length() < 6) {
            Toast.makeText(this, "Mật khẩu quá yếu (Yêu cầu > 6 ký tự).", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!pass.equals(confirmPass)) {
            Toast.makeText(this, "Mật khẩu xác nhận không khớp!", Toast.LENGTH_SHORT).show();
            return;
        }

        btnRegister.setEnabled(false);
        AppExecutors.getInstance().diskIO().execute(() -> {
            com.example.appbctn.database.AccountDao dao = AuthDatabase.getInstance(this).accountDao();
            int emailCount = dao.checkEmailExists(email);
            if (emailCount > 0) {
                AppExecutors.getInstance().mainThread().execute(() -> {
                    Toast.makeText(this, "Email này đã được đăng ký!", Toast.LENGTH_LONG).show();
                    btnRegister.setEnabled(true);
                });
                return;
            }

            // Tạo Account mới
            Account acc = new Account(email, pass, name, phone);
            dao.insert(acc);

            // Set login session
            SharedPrefManager prefs = SharedPrefManager.getInstance(this);
            prefs.setLoggedIn(true);
            prefs.setUserEmail(email);
            prefs.setUserName(name);
            prefs.setRememberMe(true);

            // Làm sạch cache DB cũ
            AppDatabase.clearInstance();

            AppExecutors.getInstance().mainThread().execute(() -> {
                Toast.makeText(this, "Đăng ký thành công!", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, OnboardingActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        });
    }
}
