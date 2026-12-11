package com.example.tripshare;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;

/**
 * CHANGED:
 * FIX: the screen title said "Create Account" on the login page. The new design has no
 *      action bar; the header now says "Welcome back".
 * FIX: the password recovery box was pre-filled with the word "Email" as real text.
 *      It is now a hint, and the field is pre-filled with whatever you already typed.
 * FIX: an empty password is now caught before calling Firebase.
 * FIX: error messages say what went wrong instead of "Login Failed" / "Error Occurred".
 * CHANGED: the blocking ProgressDialog (deprecated) is replaced by a progress bar.
 * REMOVED: the "new user" database write that ran on login. Accounts are created on the
 *      sign-up screen, so this code never ran.
 */
public class LoginActivity extends AppCompatActivity {

    private EditText email, password;
    private Button loginButton;
    private LinearProgressIndicator progress;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        auth = FirebaseAuth.getInstance();

        email = findViewById(R.id.login_email);
        password = findViewById(R.id.login_password);
        loginButton = findViewById(R.id.login_button);
        progress = findViewById(R.id.auth_progress);

        loginButton.setOnClickListener(v -> {
            String e = email.getText().toString().trim();
            String p = password.getText().toString();
            if (!Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
                email.setError("Enter a valid email");
                email.requestFocus();
            } else if (p.isEmpty()) {
                password.setError("Enter your password");
                password.requestFocus();
            } else {
                loginUser(e, p);
            }
        });

        findViewById(R.id.needs_new_account).setOnClickListener(v ->
                startActivity(new Intent(this, RegistrationActivity.class)));
        findViewById(R.id.forgetp).setOnClickListener(v -> showRecoverPasswordDialog());
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        loginButton.setEnabled(!loading);
    }

    private void showRecoverPasswordDialog() {
        TextInputLayout layout = new TextInputLayout(this);
        layout.setHint(getString(R.string.email));
        TextInputEditText field = new TextInputEditText(layout.getContext());
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        field.setText(email.getText());
        layout.addView(field);
        FrameLayout container = new FrameLayout(this);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);
        container.addView(layout);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Reset your password")
                .setMessage("We will email you a link to choose a new password.")
                .setView(container)
                .setPositiveButton("Send link", (d, w) -> beginRecovery(field.getText().toString().trim()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void beginRecovery(String e) {
        if (!Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
            Snackbar.make(loginButton, "Enter a valid email", Snackbar.LENGTH_LONG).show();
            return;
        }
        setLoading(true);
        auth.sendPasswordResetEmail(e)
                .addOnSuccessListener(r -> {
                    setLoading(false);
                    Snackbar.make(loginButton, "Reset link sent to " + e, Snackbar.LENGTH_LONG).show();
                })
                .addOnFailureListener(err -> {
                    setLoading(false);
                    Snackbar.make(loginButton, TripShareUtils.friendlyError(err), Snackbar.LENGTH_LONG).show();
                });
    }

    private void loginUser(String e, String p) {
        setLoading(true);
        auth.signInWithEmailAndPassword(e, p)
                .addOnSuccessListener(result -> {
                    setLoading(false);
                    Intent main = new Intent(this, DashboardActivity.class);
                    main.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(main);
                    finish();
                })
                .addOnFailureListener(err -> {
                    setLoading(false);
                    Snackbar.make(loginButton, TripShareUtils.friendlyError(err), Snackbar.LENGTH_LONG).show();
                });
    }
}
