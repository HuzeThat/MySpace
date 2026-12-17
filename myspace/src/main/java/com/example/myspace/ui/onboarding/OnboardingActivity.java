package com.example.myspace.ui.onboarding;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.example.myspace.databinding.ActivityOnboardingBinding;
import com.example.myspace.ui.auth.AuthActivity;
import com.example.myspace.util.Constants;
import com.example.myspace.util.PermissionUtils;

public class OnboardingActivity extends AppCompatActivity {

    private ActivityOnboardingBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOnboardingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnSkip.setOnClickListener(v -> completeOnboarding());
        binding.btnGetStarted.setOnClickListener(v -> {
            if (!PermissionUtils.hasStoragePermissions(this)) {
                ActivityCompat.requestPermissions(this,
                        PermissionUtils.getRequiredStoragePermissions(),
                        Constants.PERMISSION_REQUEST_CODE_STORAGE);
            } else {
                completeOnboarding();
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == Constants.PERMISSION_REQUEST_CODE_STORAGE) {
            completeOnboarding();
        }
    }

    private void completeOnboarding() {
        SharedPreferences prefs = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE);
        prefs.edit().putBoolean(Constants.PREF_KEY_ONBOARDING_COMPLETE, true).apply();

        // Always navigate directly to the Login page (AuthActivity)
        Intent intent = new Intent(OnboardingActivity.this, AuthActivity.class);
        startActivity(intent);
        finish();
    }
}