package com.shubham.notebook;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.common.SignInButton;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

public class LoginActivity extends AppCompatActivity {

    TextInputLayout emailInputLayout, passwordInputLayout;
    EditText emailEditText, passwordEditText;
    Button loginBtn;
    ProgressBar progressBar;
    TextView createAccountBtnTextView, forgotPasswordTextView;
    SignInButton googleLoginBtn;

    FirebaseAuth firebaseAuth;
    GoogleSignInClient googleSignInClient;

    private final ActivityResultLauncher<Intent> googleSignInLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != Activity.RESULT_OK || result.getData() == null) {
                    changeInProgress(false);
                    return;
                }
                Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                try {
                    GoogleSignInAccount account = task.getResult(ApiException.class);
                    String idToken = account != null ? account.getIdToken() : null;
                    if (idToken == null || idToken.isEmpty()) {
                        changeInProgress(false);
                        utility.showToast(this, "Google sign in failed: missing token");
                        return;
                    }
                    firebaseAuthWithGoogle(idToken);
                } catch (ApiException e) {
                    changeInProgress(false);
                    utility.showToast(this, "Google sign in failed: " + e.getStatusCode());
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        utility.applySystemBarInsets(this, findViewById(R.id.root_layout), true);

        emailInputLayout = findViewById(R.id.email_input_layout);
        passwordInputLayout = findViewById(R.id.password_input_layout);
        emailEditText = findViewById(R.id.email_edit_text);
        passwordEditText = findViewById(R.id.password_edit_text);
        loginBtn = findViewById(R.id.login_btn);
        progressBar = findViewById(R.id.progress_bar);
        createAccountBtnTextView = findViewById(R.id.create_account_text_view_button);
        forgotPasswordTextView = findViewById(R.id.forgot_password_text_view);
        googleLoginBtn = findViewById(R.id.google_login_btn);

        firebaseAuth = FirebaseAuth.getInstance();
        googleSignInClient = utility.getGoogleSignInClient(this);

        loginBtn.setOnClickListener(v -> loginUser());
        createAccountBtnTextView.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, CreateAccountActivity.class)));
        forgotPasswordTextView.setOnClickListener(v -> showForgotPasswordDialog());

        googleLoginBtn.setOnClickListener(v -> {
            changeInProgress(true);
            Intent signInIntent = googleSignInClient.getSignInIntent();
            googleSignInLauncher.launch(signInIntent);
        });
    }

    private void firebaseAuthWithGoogle(String idToken) {
        changeInProgress(true);
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        firebaseAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    changeInProgress(false);
                    if (task.isSuccessful()) {
                        navigateToMain();
                    } else {
                        utility.showToast(LoginActivity.this,
                                utility.getErrorMessage(task.getException(), "Authentication failed."));
                    }
                });
    }

    void loginUser() {
        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString();

        if (!validateData(email, password)) {
            return;
        }
        loginAccountInFirebase(email, password);
    }

    void loginAccountInFirebase(String email, String password) {
        changeInProgress(true);
        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    changeInProgress(false);
                    if (task.isSuccessful()) {
                        FirebaseUser user = firebaseAuth.getCurrentUser();
                        if (user != null && user.isEmailVerified()) {
                            navigateToMain();
                        } else {
                            firebaseAuth.signOut();
                            utility.showToast(LoginActivity.this,
                                    "Email not verified. Please verify your email (check spam folder).");
                        }
                    } else {
                        utility.showToast(LoginActivity.this,
                                utility.getErrorMessage(task.getException(), "Login failed."));
                    }
                });
    }

    private void showForgotPasswordDialog() {
        final EditText resetEmailInput = new EditText(this);
        resetEmailInput.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        resetEmailInput.setHint(R.string.reset_password_hint);
        String existingEmail = emailEditText.getText().toString().trim();
        if (!existingEmail.isEmpty()) {
            resetEmailInput.setText(existingEmail);
        }

        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        android.widget.FrameLayout container = new android.widget.FrameLayout(this);
        container.setPadding(padding, padding / 2, padding, 0);
        container.addView(resetEmailInput);

        new AlertDialog.Builder(this)
                .setTitle(R.string.reset_password_title)
                .setView(container)
                .setPositiveButton(R.string.send_reset_link, (dialog, which) -> {
                    String email = resetEmailInput.getText().toString().trim();
                    if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                        utility.showToast(LoginActivity.this, "Please enter a valid email address");
                        return;
                    }
                    firebaseAuth.sendPasswordResetEmail(email)
                            .addOnCompleteListener(task -> {
                                if (task.isSuccessful()) {
                                    utility.showToast(LoginActivity.this,
                                            "Password reset link sent to your email");
                                } else {
                                    utility.showToast(LoginActivity.this,
                                            utility.getErrorMessage(task.getException(), "Could not send reset email"));
                                }
                            });
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void navigateToMain() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    void changeInProgress(boolean inProgress) {
        if (inProgress) {
            progressBar.setVisibility(View.VISIBLE);
            loginBtn.setVisibility(View.GONE);
            googleLoginBtn.setEnabled(false);
            createAccountBtnTextView.setEnabled(false);
            forgotPasswordTextView.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            loginBtn.setVisibility(View.VISIBLE);
            googleLoginBtn.setEnabled(true);
            createAccountBtnTextView.setEnabled(true);
            forgotPasswordTextView.setEnabled(true);
        }
    }

    boolean validateData(String email, String password) {
        emailInputLayout.setError(null);
        passwordInputLayout.setError(null);

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInputLayout.setError("Email is invalid");
            return false;
        }
        if (!utility.isValidPassword(password)) {
            passwordInputLayout.setError("Password must be at least 6 characters");
            return false;
        }
        return true;
    }
}
