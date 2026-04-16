package com.example.appbctn;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.appbctn.database.Account;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.database.AuthDatabase;
import com.example.appbctn.model.User;
import com.example.appbctn.utils.AppExecutors;
import com.example.appbctn.utils.SharedPrefManager;

import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import java.util.concurrent.Executor;
import android.widget.ImageView;

// Google Sign-In
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;

// Facebook Login
import com.facebook.CallbackManager;
import com.facebook.FacebookCallback;
import com.facebook.FacebookException;
import com.facebook.FacebookSdk;
import com.facebook.login.LoginManager;
import com.facebook.login.LoginResult;

import java.util.Arrays;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";

    // Views
    private EditText etEmail, etPassword;
    private CheckBox cbRemember;
    private Button btnLogin, btnGoogleLogin, btnFacebookLogin;
    private TextView tvRegister, tvForgot;
    private ImageView btnBiometricLogin;

    // Google Sign-In
    private GoogleSignInClient googleSignInClient;
    private ActivityResultLauncher<Intent> googleSignInLauncher;

    // Facebook
    private CallbackManager facebookCallbackManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        initViews();
        setupGoogleSignIn();
        setupFacebookLogin();
        setupClickListeners();

        // Nạp sẵn email nếu trước đó remember me
        String savedEmail = SharedPrefManager.getInstance(this).getUserEmail();
        if (!TextUtils.isEmpty(savedEmail)) {
            etEmail.setText(savedEmail);
            cbRemember.setChecked(SharedPrefManager.getInstance(this).isRememberMe());
        }
        
        // Hiện nút vân tay (Log status thiết bị)
        checkBiometricSupport();
    }

    // =========================================================
    //  INIT
    // =========================================================

    private void initViews() {
        etEmail          = findViewById(R.id.et_login_email);
        etPassword       = findViewById(R.id.et_login_password);
        cbRemember       = findViewById(R.id.cb_remember_me);
        btnLogin         = findViewById(R.id.btn_login);
        btnGoogleLogin   = findViewById(R.id.btn_google_login);
        btnFacebookLogin = findViewById(R.id.btn_facebook_login);
        tvRegister       = findViewById(R.id.tv_register);
        tvForgot         = findViewById(R.id.tv_forgot_password);
        btnBiometricLogin = findViewById(R.id.btn_biometric_login);
    }

    private void setupClickListeners() {
        btnLogin.setOnClickListener(v -> handleEmailLogin());

        tvRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        tvForgot.setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)));

        btnGoogleLogin.setOnClickListener(v -> startGoogleSignIn());

        btnFacebookLogin.setOnClickListener(v -> startFacebookLogin());
        
        btnBiometricLogin.setOnClickListener(v -> showBiometricPrompt());
    }

    // =========================================================
    //  EMAIL / PASSWORD LOGIN (giữ nguyên logic cũ)
    // =========================================================

    private void handleEmailLogin() {
        String email    = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
            return;
        }

        setAllButtonsEnabled(false);
        AppExecutors.getInstance().diskIO().execute(() -> {
            Account acc = AuthDatabase.getInstance(this).accountDao().login(email, password);

            AppExecutors.getInstance().mainThread().execute(() -> {
                setAllButtonsEnabled(true);
                if (acc != null) {
                    saveSessionAndRedirect(acc.email, acc.name);
                } else {
                    Toast.makeText(this, "Sai email hoặc mật khẩu!", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    // =========================================================
    //  BIOMETRIC LOGIN
    // =========================================================

    private void checkBiometricSupport() {
        BiometricManager biometricManager = BiometricManager.from(this);
        int status = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
        if (status != BiometricManager.BIOMETRIC_SUCCESS) {
            Log.w(TAG, "Biometric status code: " + status);
        }
    }

    private void showBiometricPrompt() {
        String savedEmail = SharedPrefManager.getInstance(LoginActivity.this).getUserEmail();
        if (TextUtils.isEmpty(savedEmail)) {
            Toast.makeText(this, "Vui lòng đăng nhập bằng mật khẩu 1 lần và tích 'Ghi nhớ đăng nhập' để sử dụng vân tay!", Toast.LENGTH_LONG).show();
            return;
        }

        BiometricManager biometricManager = BiometricManager.from(this);
        int status = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
        if (status != BiometricManager.BIOMETRIC_SUCCESS) {
            Toast.makeText(this, "Thiết bị chưa thiết lập khả năng bảo mật vân tay/gương mặt, hoặc không hỗ trợ!", Toast.LENGTH_LONG).show();
            return;
        }

        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt biometricPrompt = new BiometricPrompt(LoginActivity.this,
                executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                Toast.makeText(getApplicationContext(),
                        "Lỗi xác thực: " + errString, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                String email = SharedPrefManager.getInstance(LoginActivity.this).getUserEmail();
                String name = SharedPrefManager.getInstance(LoginActivity.this).getUserName();
                Toast.makeText(getApplicationContext(),
                        "Xác thực vân tay thành công!", Toast.LENGTH_SHORT).show();
                // Bỏ qua kiểm tra mật khẩu, trực tiếp vào app
                saveSessionAndRedirect(email, name != null ? name : "Người dùng");
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                Toast.makeText(getApplicationContext(), "Vân tay không khớp!",
                        Toast.LENGTH_SHORT).show();
            }
        });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Đăng nhập bằng Sinh trắc học")
                .setSubtitle("Sử dụng vân tay hoặc khuôn mặt để truy cập vào tài khoản")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build();

        biometricPrompt.authenticate(promptInfo);
    }

    // =========================================================
    //  GOOGLE SIGN-IN
    // =========================================================

    private void setupGoogleSignIn() {
        // web_client_id lấy từ google-services.json (OAuth 2.0 client ID loại Web)
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.google_web_client_id))
                .requestEmail()
                .requestProfile()
                .build();

        googleSignInClient = GoogleSignIn.getClient(this, gso);

        // Đăng ký callback nhận kết quả sign-in
        googleSignInLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> handleGoogleSignInResult(result)
        );
    }

    private void startGoogleSignIn() {
        // Sign out trước để luôn hiện màn chọn tài khoản
        googleSignInClient.signOut().addOnCompleteListener(this, task -> {
            Intent signInIntent = googleSignInClient.getSignInIntent();
            googleSignInLauncher.launch(signInIntent);
        });
    }

    private void handleGoogleSignInResult(ActivityResult result) {
        Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
        try {
            GoogleSignInAccount account = task.getResult(ApiException.class);
            if (account != null) {
                String email    = account.getEmail();
                String name     = account.getDisplayName();
                String googleId = account.getId();

                if (email == null) email = "google_" + googleId + "@google.com";
                if (name  == null) name  = "Người dùng Google";

                Log.d(TAG, "Google Sign-In OK: " + email);
                upsertSocialAccountAndLogin(email, name, "GOOGLE_" + googleId);
            }
        } catch (ApiException e) {
            Log.e(TAG, "Google Sign-In thất bại, code=" + e.getStatusCode(), e);
            String msg = getGoogleErrorMessage(e.getStatusCode());
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        }
    }

    private String getGoogleErrorMessage(int statusCode) {
        switch (statusCode) {
            case 12500: return "Google Play Services chưa được cập nhật. Vui lòng cập nhật rồi thử lại.";
            case 12501: return "Bạn đã huỷ đăng nhập Google.";
            case 10:    return "Lỗi Developer: Web Client ID chưa được cấu hình đúng trong google-services.json.";
            default:    return "Đăng nhập Google thất bại (code " + statusCode + "). Vui lòng thử lại.";
        }
    }

    // =========================================================
    //  FACEBOOK LOGIN
    // =========================================================

    private void setupFacebookLogin() {
        facebookCallbackManager = CallbackManager.Factory.create();

        LoginManager.getInstance().registerCallback(facebookCallbackManager,
                new FacebookCallback<LoginResult>() {
                    @Override
                    public void onSuccess(LoginResult loginResult) {
                        handleFacebookSuccess(loginResult);
                    }

                    @Override
                    public void onCancel() {
                        Toast.makeText(LoginActivity.this,
                                "Đã huỷ đăng nhập Facebook.", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(FacebookException error) {
                        Log.e(TAG, "Facebook Login error", error);
                        Toast.makeText(LoginActivity.this,
                                "Đăng nhập Facebook thất bại: " + error.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void startFacebookLogin() {
        LoginManager.getInstance().logInWithReadPermissions(
                this,
                facebookCallbackManager,
                Arrays.asList("email", "public_profile")
        );
    }

    private void handleFacebookSuccess(LoginResult loginResult) {
        // Lấy thông tin user từ Graph API
        com.facebook.GraphRequest request = com.facebook.GraphRequest.newMeRequest(
                loginResult.getAccessToken(),
                (object, response) -> {
                    try {
                        String fbId  = object.getString("id");
                        String name  = object.has("name")  ? object.getString("name")  : "Người dùng Facebook";
                        String email = object.has("email") ? object.getString("email") : "fb_" + fbId + "@facebook.com";

                        Log.d(TAG, "Facebook Login OK: " + email);
                        upsertSocialAccountAndLogin(email, name, "FB_" + fbId);
                    } catch (Exception e) {
                        Log.e(TAG, "Lỗi parse Facebook user data", e);
                        // Dùng token ID làm fallback nếu Graph API lỗi
                        String fbId = loginResult.getAccessToken().getUserId();
                        upsertSocialAccountAndLogin(
                                "fb_" + fbId + "@facebook.com",
                                "Người dùng Facebook",
                                "FB_" + fbId
                        );
                    }
                }
        );

        Bundle params = new Bundle();
        params.putString("fields", "id,name,email");
        request.setParameters(params);
        request.executeAsync();
    }

    // =========================================================
    //  SHARED LOGIC: Upsert Account → Save Session → Redirect
    // =========================================================

    /**
     * Tạo hoặc cập nhật Account trong Room DB dành cho social login,
     * rồi lưu session và chuyển sang màn hình tiếp theo.
     *
     * @param email    Email từ provider (hoặc email giả)
     * @param name     Tên hiển thị
     * @param socialId Unique ID dịch vụ (dùng làm "password" để phân biệt)
     */
    private void upsertSocialAccountAndLogin(String email, String name, String socialId) {
        setAllButtonsEnabled(false);
        AppExecutors.getInstance().diskIO().execute(() -> {
            Account acc = new Account(email, socialId, name, "");
            AuthDatabase.getInstance(this).accountDao().upsert(acc);

            AppExecutors.getInstance().mainThread().execute(() -> {
                setAllButtonsEnabled(true);
                saveSessionAndRedirect(email, name);
            });
        });
    }

    /**
     * Lưu SharedPreferences session và chuyển màn hình
     */
    private void saveSessionAndRedirect(String email, String name) {
        SharedPrefManager prefs = SharedPrefManager.getInstance(this);
        prefs.setLoggedIn(true);
        prefs.setUserEmail(email);
        prefs.setUserName(name);
        prefs.setRememberMe(cbRemember.isChecked());

        // KHÔNG gọi AppDatabase.clearInstance() ở đây vì sẽ làm mất dữ liệu user
        // → gây ra vòng lặp: Google login → không tìm được User → về Onboarding → lặp lại

        checkUserAndRedirect();
    }

    private void checkUserAndRedirect() {
        AppExecutors.getInstance().diskIO().execute(() -> {
            User user = AppDatabase.getInstance(this).userDao().getUser();
            AppExecutors.getInstance().mainThread().execute(() -> {
                Intent intent;
                // Nếu đã setup xong (isSetupDone = true) → vào Main, dù user có null hay không
                // Nếu chưa setup → vào Onboarding để nhập thông tin lần đầu
                if (SharedPrefManager.getInstance(this).isSetupDone() && user != null) {
                    intent = new Intent(this, MainActivity.class);
                } else {
                    intent = new Intent(this, OnboardingActivity.class);
                }
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        });
    }

    // =========================================================
    //  HELPERS
    // =========================================================

    private void setAllButtonsEnabled(boolean enabled) {
        btnLogin.setEnabled(enabled);
        btnGoogleLogin.setEnabled(enabled);
        btnFacebookLogin.setEnabled(enabled);
    }

    /**
     * BẮT BUỘC: Facebook SDK cần onActivityResult để xử lý callback
     */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        facebookCallbackManager.onActivityResult(requestCode, resultCode, data);
        super.onActivityResult(requestCode, resultCode, data);
    }
}
