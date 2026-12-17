package com.example.myspace.service;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.myspace.util.Constants;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.Map;

public class AuthManager {

    private static AuthManager instance;

    private AuthManager() {
        ensureFirebaseAuthSession();
    }

    public static synchronized AuthManager getInstance() {
        if (instance == null) {
            instance = new AuthManager();
        }
        return instance;
    }

    private void ensureFirebaseAuthSession() {
        try {
            FirebaseAuth auth = FirebaseAuth.getInstance();
            if (auth != null && auth.getCurrentUser() == null) {
                auth.signInAnonymously();
            }
        } catch (Exception ignored) {
        }
    }

    private FirebaseAuth getFirebaseAuth() {
        try {
            FirebaseAuth auth = FirebaseAuth.getInstance();
            if (auth != null && auth.getCurrentUser() == null) {
                auth.signInAnonymously();
            }
            return auth;
        } catch (Exception ignored) {
            return null;
        }
    }

    public FirebaseUser getCurrentUser() {
        FirebaseAuth auth = getFirebaseAuth();
        return auth != null ? auth.getCurrentUser() : null;
    }

    public String getUserId(Context context) {
        return getActiveUserEmail(context);
    }

    public void clearAllRegisteredAccounts(Context context) {
        if (context == null) return;
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        Map<String, ?> allEntries = prefs.getAll();
        if (allEntries != null) {
            for (Map.Entry<String, ?> entry : allEntries.entrySet()) {
                String key = entry.getKey();
                if (key.startsWith("user_account_pwd_") || key.equals("device_saved_google_accounts") || key.equals("active_user_email")) {
                    editor.remove(key);
                }
            }
        }
        editor.commit();
        signOut(context);
    }

    public boolean hasAppPassword(Context context, String email) {
        if (email == null) return false;
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
        String key = "user_account_pwd_" + email.trim().toLowerCase();
        return prefs.contains(key);
    }

    public boolean hasCustomPassword(Context context, String email) {
        if (email == null) return false;
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
        String key = "user_account_pwd_" + email.trim().toLowerCase();
        String pwd = prefs.getString(key, "");
        return !pwd.isEmpty() && !pwd.startsWith("GoogleVerified_");
    }

    public void setActiveUserEmail(Context context, String email) {
        if (email == null || email.trim().isEmpty()) return;
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putString("active_user_email", email.trim().toLowerCase())
                .putBoolean("is_user_authenticated", true)
                .commit();
        ensureFirebaseAuthSession();
    }

    public boolean registerAccount(Context context, String email, String password) {
        if (email == null || password == null) return false;
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
        String cleanEmail = email.trim().toLowerCase();
        String key = "user_account_pwd_" + cleanEmail;

        prefs.edit()
                .putString(key, password.trim())
                .putString("active_user_email", cleanEmail)
                .putBoolean("is_user_authenticated", true)
                .commit();

        ensureFirebaseAuthSession();
        return true;
    }

    public boolean resetPasswordDirectly(Context context, String email, String newPassword) {
        if (email == null || newPassword == null || newPassword.trim().length() < 6) return false;
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
        String cleanEmail = email.trim().toLowerCase();
        String key = "user_account_pwd_" + cleanEmail;

        prefs.edit().putString(key, newPassword.trim()).commit();
        return true;
    }

    public String authenticateAccount(Context context, String email, String password) {
        if (email == null || password == null) return "Email and Password are required";
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);

        String cleanEmail = email.trim().toLowerCase();
        String key = "user_account_pwd_" + cleanEmail;

        if (!prefs.contains(key)) {
            // First-time registration for this email
            registerAccount(context, cleanEmail, password);
            return null;
        }

        String storedPassword = prefs.getString(key, "");
        if (!storedPassword.equals(password.trim())) {
            return "Incorrect password. Please try again.";
        }

        prefs.edit()
                .putString("active_user_email", cleanEmail)
                .putBoolean("is_user_authenticated", true)
                .commit();

        ensureFirebaseAuthSession();
        return null;
    }

    public String changePassword(Context context, String oldPassword, String newPassword) {
        if (oldPassword == null || newPassword == null) return "Fields cannot be empty";
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
        String activeEmail = getActiveUserEmail(context);
        if (activeEmail.trim().isEmpty()) return "No active account";
        String key = "user_account_pwd_" + activeEmail.trim().toLowerCase();

        String storedPassword = prefs.getString(key, "");
        if (!storedPassword.equals(oldPassword.trim())) {
            return "Current password is incorrect";
        }

        if (newPassword.trim().length() < 6) {
            return "New password must be at least 6 characters";
        }

        prefs.edit().putString(key, newPassword.trim()).commit();
        return null;
    }

    public String getActiveUserEmail(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString("active_user_email", "").trim().toLowerCase();
    }

    public boolean isSignedIn(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean("is_user_authenticated", false) && !getActiveUserEmail(context).isEmpty();
    }

    public void signOut(Context context) {
        FirebaseAuth auth = getFirebaseAuth();
        if (auth != null) {
            try {
                auth.signOut();
            } catch (Exception ignored) {
            }
        }
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putBoolean("is_user_authenticated", false)
                .remove("active_user_email")
                .commit();
    }
}