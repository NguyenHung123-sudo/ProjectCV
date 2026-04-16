package com.example.appbctn;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.ScaleAnimation;
import android.widget.TextView;
import android.widget.ImageView;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import com.example.appbctn.utils.FoodDataLoader;
import com.example.appbctn.utils.SharedPrefManager;

public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DURATION = 1800L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Preload food data in background
        FoodDataLoader.loadIfEmpty(this);

        // Animate logo
        View logoView = findViewById(R.id.iv_logo_icon);
        TextView tvName = findViewById(R.id.tv_app_name);

        ScaleAnimation scale = new ScaleAnimation(0.5f, 1.0f, 0.5f, 1.0f,
                Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
        scale.setDuration(600);

        AlphaAnimation alpha = new AlphaAnimation(0f, 1f);
        alpha.setDuration(600);

        AnimationSet set = new AnimationSet(true);
        set.addAnimation(scale);
        set.addAnimation(alpha);

        if (logoView != null) logoView.startAnimation(set);
        if (tvName != null) tvName.startAnimation(alpha);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Intent intent;
            if (!SharedPrefManager.getInstance(this).isLoggedIn()) {
                intent = new Intent(this, LoginActivity.class);
            } else if (SharedPrefManager.getInstance(this).isSetupDone()) {
                intent = new Intent(this, MainActivity.class);
            } else {
                intent = new Intent(this, OnboardingActivity.class);
            }
            startActivity(intent);
            finish();
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        }, SPLASH_DURATION);
    }
}
