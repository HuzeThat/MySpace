package com.example.myspace;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myspace.databinding.ActivityMainBinding;
import com.example.myspace.service.AuthManager;
import com.example.myspace.ui.auth.AuthActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigationrail.NavigationRailView;

public class MainActivity extends AppCompatActivity {

    public static boolean isSystemPickerActive = false;
    public static boolean isUploadingActive = false;
    private long stopTimestamp = 0;
    private long backPressedTimestamp = 0;

    private NavController navController;
    private BottomNavigationView bottomNav;
    private NavigationRailView navRail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AuthManager.getInstance().isSignedIn(this)) {
            startActivity(new Intent(this, AuthActivity.class));
            finish();
            return;
        }
        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);

        if (navHostFragment != null) {
            navController = navHostFragment.getNavController();

            bottomNav = findViewById(R.id.bottom_navigation);
            if (bottomNav != null) {
                bottomNav.setOnItemSelectedListener(item -> {
                    int itemId = item.getItemId();
                    if (navController != null) {
                        if (itemId == R.id.homeFragment) {
                            navController.navigate(R.id.homeFragment);
                            return true;
                        } else if (itemId == R.id.filesFragment) {
                            navController.navigate(R.id.filesFragment);
                            return true;
                        } else if (itemId == R.id.backupFragment) {
                            navController.navigate(R.id.backupFragment);
                            return true;
                        } else if (itemId == R.id.profileFragment) {
                            navController.navigate(R.id.profileFragment);
                            return true;
                        }
                    }
                    return false;
                });
            }

            navRail = findViewById(R.id.navigation_rail);
            if (navRail != null) {
                navRail.setOnItemSelectedListener(item -> {
                    int itemId = item.getItemId();
                    if (navController != null) {
                        if (itemId == R.id.homeFragment) {
                            navController.navigate(R.id.homeFragment);
                            return true;
                        } else if (itemId == R.id.filesFragment) {
                            navController.navigate(R.id.filesFragment);
                            return true;
                        } else if (itemId == R.id.backupFragment) {
                            navController.navigate(R.id.backupFragment);
                            return true;
                        } else if (itemId == R.id.profileFragment) {
                            navController.navigate(R.id.profileFragment);
                            return true;
                        }
                    }
                    return false;
                });
            }
        }

        setupDoubleBackToExit();
    }

    private void setupDoubleBackToExit() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (navController != null && navController.getCurrentDestination() != null) {
                    int currentId = navController.getCurrentDestination().getId();

                    if (currentId != R.id.homeFragment) {
                        navController.navigate(R.id.homeFragment);
                        if (bottomNav != null) {
                            bottomNav.setSelectedItemId(R.id.homeFragment);
                        }
                        if (navRail != null) {
                            navRail.setSelectedItemId(R.id.homeFragment);
                        }
                    } else {
                        if (System.currentTimeMillis() - backPressedTimestamp < 2000) {
                            finish();
                        } else {
                            backPressedTimestamp = System.currentTimeMillis();
                            Toast.makeText(MainActivity.this, "Press back again to exit", Toast.LENGTH_SHORT).show();
                        }
                    }
                } else {
                    finish();
                }
            }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        stopTimestamp = System.currentTimeMillis();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (isSystemPickerActive || isUploadingActive) {
            stopTimestamp = 0;
            return;
        }

        if (stopTimestamp > 0 && (System.currentTimeMillis() - stopTimestamp) > 300000) {
            stopTimestamp = 0;
            Intent intent = new Intent(MainActivity.this, AuthActivity.class);
            startActivity(intent);
            finish();
        }
    }
}