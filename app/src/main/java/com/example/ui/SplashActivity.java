package com.example.ui;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.R;

public class SplashActivity extends AppCompatActivity {

    private View containerLogo;
    private TextView tvSplashTitle;
    private TextView tvSplashSubtitle;
    private TextView tvSplashStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Enable immersive edge-to-edge layout styling
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        );
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);

        setContentView(R.layout.activity_splash);

        // Bind UI
        containerLogo = findViewById(R.id.container_logo);
        tvSplashTitle = findViewById(R.id.tv_splash_title);
        tvSplashSubtitle = findViewById(R.id.tv_splash_subtitle);
        tvSplashStatus = findViewById(R.id.tv_splash_status);

        // Stage initial invisible assets for animation
        containerLogo.setAlpha(0f);
        containerLogo.setScaleX(0.7f);
        containerLogo.setScaleY(0.7f);

        tvSplashTitle.setAlpha(0f);
        tvSplashTitle.setTranslationY(30f);

        tvSplashSubtitle.setAlpha(0f);
        tvSplashSubtitle.setTranslationY(20f);

        // Trigger orchestrated spring-like deceleration animation transitions
        containerLogo.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(1000)
                .setInterpolator(new DecelerateInterpolator(1.8f))
                .start();

        tvSplashTitle.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(400)
                .setDuration(800)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        tvSplashSubtitle.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(700)
                .setDuration(800)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        // Orchestrate background status messages
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (!isFinishing()) {
                tvSplashStatus.setText("Syncing Home Screen Widgets...");
            }
        }, 1100);

        // Complete initialization check and direct user session
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            SharedPreferences preferences = getSharedPreferences("smart_tracker_prefs", Context.MODE_PRIVATE);
            int userId = preferences.getInt("current_user_id", -1);

            Intent targetIntent;
            if (userId != -1) {
                targetIntent = new Intent(SplashActivity.this, MainActivity.class);
            } else {
                targetIntent = new Intent(SplashActivity.this, LoginActivity.class);
            }

            intentAppTransition(targetIntent);
        }, 2200);
    }

    private void intentAppTransition(Intent intent) {
        startActivity(intent);
        // Custom fade transition animation for premium app entrance
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }
}
