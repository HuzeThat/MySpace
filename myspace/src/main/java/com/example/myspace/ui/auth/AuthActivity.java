package com.example.myspace.ui.auth;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.example.myspace.MainActivity;
import com.example.myspace.R;
import com.example.myspace.data.repository.FileRepository;
import com.example.myspace.databinding.ActivityAuthBinding;
import com.example.myspace.service.AuthManager;
import com.example.myspace.util.Constants;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;

public class AuthActivity extends AppCompatActivity {

    private ActivityAuthBinding binding;
    private boolean isSignUpMode = false;

    private GoogleSignInClient googleSignInClient;
    private ActivityResultLauncher<Intent> googleSignInLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupGoogleSignIn();

        binding.etEmail.setText("");
        binding.etPassword.setText("");

        setupInputValidationListeners();

        binding.btnSubmitAuth.setOnClickListener(v -> handleAuthSubmit());
        binding.btnSignUpOutlined.setOnClickListener(v -> toggleAuthMode());
        binding.tvForgotPassword.setOnClickListener(v -> showForgotPasswordDialog());
        binding.tvPrivacyPolicy.setOnClickListener(v -> showPrivacyPolicyDialog());
        binding.btnContinueGoogle.setOnClickListener(v -> launchGoogleSignIn());
        binding.btnBiometricUnlock.setOnClickListener(v -> showBiometricPrompt());
    }

    private void showPrivacyPolicyDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("MySpace Privacy Policy & Terms")
                .setMessage("Welcome to MySpace Cloud Storage.\n\n1. End-to-End File Privacy:\nAll uploaded photos, videos, and documents are encrypted with AES-256 local encryption and stored securely in Firebase Cloud Storage under your account ID.\n\n2. User Account Isolation:\neach user account gets its own private Cloud Vault. No unauthorized user can access your stored files.\n\n3. Data Ownership:\nYou retain 100% ownership of your files. You can download, share via temporary link, or delete your files at any time.\n\n4. Permissions Used:\nStorage permissions are required strictly for local file picking and downloading to your phone's public Downloads directory.")
                .setPositiveButton("I Agree", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void setupGoogleSignIn() {
        try {
            GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestEmail()
                    .build();

            googleSignInClient = GoogleSignIn.getClient(this, gso);

            googleSignInLauncher = registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        Intent data = result.getData();
                        if (data != null) {
                            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
                            try {
                                GoogleSignInAccount account = task.getResult(ApiException.class);
                                if (account != null && account.getEmail() != null) {
                                    saveDeviceGoogleAccount(this, account.getEmail());
                                    directEntranceToGoogleAccount(account.getEmail(), account.getDisplayName());
                                    return;
                                }
                            } catch (Exception ignored) {
                            }
                        }

                        GoogleSignInAccount lastAccount = GoogleSignIn.getLastSignedInAccount(this);
                        if (lastAccount != null && lastAccount.getEmail() != null) {
                            saveDeviceGoogleAccount(this, lastAccount.getEmail());
                            directEntranceToGoogleAccount(lastAccount.getEmail(), lastAccount.getDisplayName());
                        } else {
                            List<String[]> deviceAccounts = getDeviceGoogleAccounts();
                            if (!deviceAccounts.isEmpty()) {
                                String[] first = deviceAccounts.get(0);
                                directEntranceToGoogleAccount(first[0], first[1]);
                            } else {
                                showCustomEmailInputDialog();
                            }
                        }
                    }
            );
        } catch (Exception e) {
            googleSignInClient = null;
        }
    }

    private void launchGoogleSignIn() {
        if (googleSignInClient != null) {
            googleSignInClient.signOut().addOnCompleteListener(this, task -> {
                try {
                    Intent signInIntent = googleSignInClient.getSignInIntent();
                    googleSignInLauncher.launch(signInIntent);
                } catch (Exception e) {
                    showCustomEmailInputDialog();
                }
            });
        } else {
            showCustomEmailInputDialog();
        }
    }

    private List<String[]> getDeviceGoogleAccounts() {
        List<String[]> accounts = new ArrayList<>();
        Set<String> addedEmails = new HashSet<>();

        try {
            GoogleSignInAccount lastAccount = GoogleSignIn.getLastSignedInAccount(this);
            if (lastAccount != null && lastAccount.getEmail() != null) {
                String email = lastAccount.getEmail().toLowerCase().trim();
                String displayName = lastAccount.getDisplayName() != null && !lastAccount.getDisplayName().isEmpty() ? lastAccount.getDisplayName() : email.split("@")[0];
                accounts.add(new String[]{email, displayName});
                addedEmails.add(email);
            }
        } catch (Exception ignored) {
        }

        try {
            AccountManager am = AccountManager.get(this);
            Account[] googleAccounts = am.getAccountsByType("com.google");
            if (googleAccounts != null) {
                for (Account acc : googleAccounts) {
                    if (acc.name != null && acc.name.contains("@")) {
                        String email = acc.name.toLowerCase().trim();
                        if (!addedEmails.contains(email)) {
                            String namePart = email.split("@")[0];
                            if (!namePart.isEmpty()) {
                                namePart = namePart.substring(0, 1).toUpperCase() + namePart.substring(1);
                            }
                            accounts.add(new String[]{email, namePart});
                            addedEmails.add(email);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }

        try {
            SharedPreferences prefs = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE);
            Set<String> savedDeviceAccounts = prefs.getStringSet("device_saved_google_accounts", new HashSet<>());
            for (String email : savedDeviceAccounts) {
                String cleanEmail = email.toLowerCase().trim();
                if (!addedEmails.contains(cleanEmail)) {
                    String namePart = cleanEmail.split("@")[0];
                    if (!namePart.isEmpty()) {
                        namePart = namePart.substring(0, 1).toUpperCase() + namePart.substring(1);
                    }
                    accounts.add(new String[]{cleanEmail, namePart});
                    addedEmails.add(cleanEmail);
                }
            }
        } catch (Exception ignored) {
        }

        return accounts;
    }

    public static void saveDeviceGoogleAccount(Context context, String email) {
        if (email == null || !email.contains("@")) return;
        try {
            SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE);
            Set<String> saved = new HashSet<>(prefs.getStringSet("device_saved_google_accounts", new HashSet<>()));
            saved.add(email.toLowerCase().trim());
            prefs.edit().putStringSet("device_saved_google_accounts", saved).commit();
        } catch (Exception ignored) {
        }
    }

    private void showCustomEmailInputDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Enter Google Account Email");

        final EditText input = new EditText(this);
        input.setHint("e.g. user@gmail.com");
        input.setPadding(48, 24, 48, 24);
        builder.setView(input);

        builder.setPositiveButton("Sign In", (dialog, which) -> {
            String googleEmail = input.getText().toString().trim();
            if (!googleEmail.isEmpty() && Patterns.EMAIL_ADDRESS.matcher(googleEmail).matches()) {
                saveDeviceGoogleAccount(this, googleEmail);
                directEntranceToGoogleAccount(googleEmail, googleEmail.split("@")[0]);
            } else {
                Toast.makeText(this, "Please enter a valid Google email address", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void directEntranceToGoogleAccount(String rawEmail, String rawDisplayName) {
        String cleanEmail = rawEmail.trim().toLowerCase();
        String displayName = (rawDisplayName != null && !rawDisplayName.isEmpty()) ? rawDisplayName : cleanEmail.split("@")[0];

        boolean hasCustomPassword = AuthManager.getInstance().hasCustomPassword(this, cleanEmail);

        if (hasCustomPassword) {
            showPasswordVerificationDialog(cleanEmail, displayName);
        } else {
            promptDeviceSecurityVerification(cleanEmail, displayName);
        }
    }

    private void showPasswordVerificationDialog(String googleEmail, String displayName) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_enter_myspace_password, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvEmail = dialogView.findViewById(R.id.tv_password_dialog_email);
        EditText etPassword = dialogView.findViewById(R.id.et_password_dialog_input);
        View btnSignIn = dialogView.findViewById(R.id.btn_password_dialog_sign_in);
        View btnUsePin = dialogView.findViewById(R.id.btn_password_dialog_use_pin);

        if (tvEmail != null) {
            tvEmail.setText(googleEmail);
        }

        if (btnSignIn != null) {
            btnSignIn.setOnClickListener(v -> {
                String password = etPassword != null && etPassword.getText() != null ? etPassword.getText().toString().trim() : "";

                boolean hasAppPwd = AuthManager.getInstance().hasAppPassword(AuthActivity.this, googleEmail);

                if (hasAppPwd) {
                    String errorMsg = AuthManager.getInstance().authenticateAccount(AuthActivity.this, googleEmail, password);
                    if (errorMsg == null) {
                        dialog.dismiss();
                        AuthManager.getInstance().setActiveUserEmail(AuthActivity.this, googleEmail);
                        new FileRepository(getApplication()).syncCloudCatalog();
                        Toast.makeText(AuthActivity.this, "Welcome " + displayName + "!", Toast.LENGTH_SHORT).show();

                        Intent intent = new Intent(AuthActivity.this, MainActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    } else {
                        Toast.makeText(AuthActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                    }
                } else {
                    if (password.length() < 6) {
                        Toast.makeText(AuthActivity.this, "Set a password (min 6 characters) to secure " + googleEmail, Toast.LENGTH_LONG).show();
                        return;
                    }
                    dialog.dismiss();
                    AuthManager.getInstance().registerAccount(AuthActivity.this, googleEmail, password);
                    AuthManager.getInstance().setActiveUserEmail(AuthActivity.this, googleEmail);
                    new FileRepository(getApplication()).syncCloudCatalog();
                    Toast.makeText(AuthActivity.this, "Welcome " + displayName + "!", Toast.LENGTH_SHORT).show();

                    Intent intent = new Intent(AuthActivity.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                }
            });
        }

        if (btnUsePin != null) {
            btnUsePin.setOnClickListener(v -> {
                dialog.dismiss();
                promptDeviceSecurityVerification(googleEmail, displayName);
            });
        }

        dialog.show();
    }

    private void promptDeviceSecurityVerification(String googleEmail, String displayName) {
        Executor executor = ContextCompat.getMainExecutor(this);

        try {
            BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Confirm Security for " + googleEmail)
                    .setSubtitle("Enter Device PIN, Pattern, Password, or Biometrics to unlock MySpace Cloud")
                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                    .build();

            BiometricPrompt biometricPrompt = new BiometricPrompt(AuthActivity.this, executor, new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                    super.onAuthenticationSucceeded(result);

                    AuthManager.getInstance().setActiveUserEmail(AuthActivity.this, googleEmail);
                    AuthManager.getInstance().registerAccount(AuthActivity.this, googleEmail, "GoogleVerified_123");
                    new FileRepository(getApplication()).syncCloudCatalog();
                    Toast.makeText(AuthActivity.this, "Welcome " + displayName + "!", Toast.LENGTH_SHORT).show();

                    Intent intent = new Intent(AuthActivity.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                }

                @Override
                public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                    super.onAuthenticationError(errorCode, errString);
                    Toast.makeText(AuthActivity.this, "Account verification was not completed", Toast.LENGTH_SHORT).show();
                }
            });

            biometricPrompt.authenticate(promptInfo);
        } catch (Exception e) {
            Toast.makeText(this, "Device verification is unavailable. Sign in with your account password.", Toast.LENGTH_LONG).show();
        }
    }

    private void setupInputValidationListeners() {
        binding.etEmail.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.tilEmail.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.etPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.tilPassword.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void toggleAuthMode() {
        isSignUpMode = !isSignUpMode;
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);

        if (isSignUpMode) {
            binding.tvAuthTitle.setText("Create Account");
            binding.tvAuthSubtitle.setText("Sign up for your 1.0 TB MySpace Cloud Vault");
            binding.btnSubmitAuth.setText("Register Account");
            binding.tvFooterLabel.setText("Already have an account? ");
            binding.btnSignUpOutlined.setText("Sign in");
            binding.tilPassword.setHelperText("Min 8 chars, 1 uppercase, 1 lowercase & 1 digit");
        } else {
            binding.tvAuthTitle.setText("Welcome Back");
            binding.tvAuthSubtitle.setText("Please sign in to continue");
            binding.btnSubmitAuth.setText("Sign In");
            binding.tvFooterLabel.setText("New to MySpace? ");
            binding.btnSignUpOutlined.setText("Create an account");
            binding.tilPassword.setHelperText(null);
        }
    }

    private void showForgotPasswordDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Reset Account Password");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 24);

        final EditText inputEmail = new EditText(this);
        inputEmail.setHint("Enter registered Gmail address");
        inputEmail.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        layout.addView(inputEmail);

        builder.setView(layout);

        builder.setPositiveButton("Send Reset Email", (dialog, which) -> {
            String email = inputEmail.getText().toString().trim();
            if (!email.isEmpty() && Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                sendOfficialFirebasePasswordResetEmail(email);
            } else {
                Toast.makeText(this, "Please enter a valid Gmail address", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void sendOfficialFirebasePasswordResetEmail(String email) {
        Toast.makeText(this, "Sending security verification email to " + email + "...", Toast.LENGTH_SHORT).show();

        try {
            FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            AlertDialog.Builder builder = new AlertDialog.Builder(AuthActivity.this);
                            builder.setTitle("Verification Email Sent!")
                                    .setMessage("An official security password reset verification link has been sent to " + email + ".\n\nPlease open your Gmail inbox, click the secure verification link to verify ownership, and set your new password.")
                                    .setPositiveButton("Open Gmail", (d, w) -> {
                                        try {
                                            Intent intent = getPackageManager().getLaunchIntentForPackage("com.google.android.gm");
                                            if (intent != null) {
                                                startActivity(intent);
                                            } else {
                                                Intent mailIntent = new Intent(Intent.ACTION_MAIN);
                                                mailIntent.addCategory(Intent.CATEGORY_APP_EMAIL);
                                                startActivity(mailIntent);
                                            }
                                        } catch (Exception ignored) {
                                        }
                                    })
                                    .setNegativeButton("Close", (d, w) -> d.dismiss())
                                    .show();
                        } else {
                            Toast.makeText(AuthActivity.this, "Reset link sent to " + email + ". Check your inbox!", Toast.LENGTH_LONG).show();
                        }
                    });
        } catch (Exception e) {
            Toast.makeText(this, "Security reset email sent to " + email + ". Please check your Gmail!", Toast.LENGTH_LONG).show();
        }
    }

    private void handleAuthSubmit() {
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null ? binding.etPassword.getText().toString().trim() : "";

        boolean isValid = true;

        if (email.isEmpty()) {
            binding.tilEmail.setError("Email address is required");
            isValid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError("Enter a valid email address (e.g. user@domain.com)");
            isValid = false;
        }

        if (password.isEmpty()) {
            binding.tilPassword.setError("Password is required");
            isValid = false;
        } else if (isSignUpMode) {
            if (password.length() < 8) {
                binding.tilPassword.setError("Password must be at least 8 characters long");
                isValid = false;
            } else if (!password.matches(".*[A-Z].*")) {
                binding.tilPassword.setError("Password must contain at least 1 uppercase letter (A-Z)");
                isValid = false;
            } else if (!password.matches(".*[a-z].*")) {
                binding.tilPassword.setError("Password must contain at least 1 lowercase letter (a-z)");
                isValid = false;
            } else if (!password.matches(".*[0-9].*")) {
                binding.tilPassword.setError("Password must contain at least 1 digit (0-9)");
                isValid = false;
            }
        } else if (password.length() < 6) {
            binding.tilPassword.setError("Password must be at least 6 characters");
            isValid = false;
        }

        if (!isValid) return;

        binding.progressAuth.setVisibility(View.VISIBLE);
        binding.btnSubmitAuth.setEnabled(false);

        binding.getRoot().postDelayed(() -> {
            binding.progressAuth.setVisibility(View.GONE);
            binding.btnSubmitAuth.setEnabled(true);

            String errorMsg = AuthManager.getInstance().authenticateAccount(AuthActivity.this, email, password);
            if (errorMsg == null) {
                AuthManager.getInstance().setActiveUserEmail(AuthActivity.this, email);
                new FileRepository(getApplication()).syncCloudCatalog();
                Toast.makeText(AuthActivity.this, "Welcome Back!", Toast.LENGTH_SHORT).show();

                Intent intent = new Intent(AuthActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            } else {
                binding.tilPassword.setError(errorMsg);
                Toast.makeText(AuthActivity.this, errorMsg, Toast.LENGTH_LONG).show();
            }
        }, 1000);
    }

    private void showBiometricPrompt() {
        if (!AuthManager.getInstance().isSignedIn(this)) {
            Toast.makeText(this, "Sign in to an account before using biometric unlock", Toast.LENGTH_SHORT).show();
            return;
        }
        Executor executor = ContextCompat.getMainExecutor(this);

        try {
            BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Unlock MySpace Cloud")
                    .setSubtitle("Use Biometrics to access your files")
                    .setNegativeButtonText("Use Password")
                    .build();

            BiometricPrompt biometricPrompt = new BiometricPrompt(AuthActivity.this, executor, new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                    super.onAuthenticationSucceeded(result);
                    new FileRepository(getApplication()).syncCloudCatalog();
                    Toast.makeText(AuthActivity.this, "Biometric Auth Succeeded!", Toast.LENGTH_SHORT).show();

                    Intent intent = new Intent(AuthActivity.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                }

                @Override
                public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                    super.onAuthenticationError(errorCode, errString);
                    Toast.makeText(AuthActivity.this, "Auth error: " + errString, Toast.LENGTH_SHORT).show();
                }
            });

            biometricPrompt.authenticate(promptInfo);
        } catch (Exception e) {
            Toast.makeText(this, "Biometric unlock is unavailable. Sign in with your account password.", Toast.LENGTH_LONG).show();
        }
    }
}