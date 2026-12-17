package com.example.myspace.ui.splash;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myspace.databinding.ActivitySplashBinding;
import com.example.myspace.ui.auth.AuthActivity;
import com.example.myspace.ui.onboarding.OnboardingActivity;
import com.example.myspace.util.Constants;

public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DELAY_MS = 1500;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivitySplashBinding binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        new Handler(Looper.getMainLooper()).postDelayed(this::checkNavigationTarget, SPLASH_DELAY_MS);
    }

    private void checkNavigationTarget() {
        SharedPreferences prefs = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE);
        boolean onboardingCompleted = prefs.getBoolean(Constants.PREF_KEY_ONBOARDING_COMPLETE, false);

        Intent intent;
        if (!onboardingCompleted) {
            intent = new Intent(SplashActivity.this, OnboardingActivity.class);
        } else {
            // Always face Login Dashboard / Entrance Screen when entering the app
            intent = new Intent(SplashActivity.this, AuthActivity.class);
        }

        startActivity(intent);
        finish();
    }
}