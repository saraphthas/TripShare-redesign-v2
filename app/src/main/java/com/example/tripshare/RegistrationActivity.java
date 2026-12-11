package com.example.tripshare;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;

/**
 * CHANGED:
 * FIX: a name is now required (before, blank names were saved and showed as empty on posts).
 * FIX: the password message said "greater than 6" but 6 was accepted. It now says "at least 6".
 * FIX: the passwords are no longer trimmed (spaces are allowed in passwords).
 * FIX: we wait for the user record to save before opening the app, so the name is there.
 * FIX: "Already have an account?" goes back to the login screen instead of opening a second one.
 */
public class RegistrationActivity extends AppCompatActivity {

    private EditText email, password, name;
    private Button register;
    private LinearProgressIndicator progress;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registration);
        auth = FirebaseAuth.getInstance();

        email = findViewById(R.id.register_email);
        name = findViewById(R.id.register_name);
        password = findViewById(R.id.register_password);
        register = findViewById(R.id.register_button);
        progress = findViewById(R.id.auth_progress);

        register.setOnClickListener(v -> {
            String e = email.getText().toString().trim();
            String n = name.getText().toString().trim();
            String p = password.getText().toString();
            if (n.isEmpty()) {
                name.setError("Enter your name");
                name.requestFocus();
            } else if (!Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
                email.setError("Enter a valid email");
                email.requestFocus();
            } else if (p.length() < 6) {
                password.setError("Use at least 6 characters");
                password.requestFocus();
            } else {
                registerUser(e, p, n);
            }
        });

        findViewById(R.id.homepage).setOnClickListener(v -> finish());
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        register.setEnabled(!loading);
    }

    private void registerUser(String e, String p, String n) {
        setLoading(true);
        auth.createUserWithEmailAndPassword(e, p)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    HashMap<String, Object> data = new HashMap<>();
                    data.put("email", user.getEmail());
                    data.put("uid", user.getUid());
                    data.put("name", n);
                    data.put("onlineStatus", "online");
                    data.put("typingTo", "noOne");
                    data.put("image", "");
                    FirebaseDatabase.getInstance().getReference("Users").child(user.getUid()).setValue(data)
                            .addOnCompleteListener(t -> {
                                setLoading(false);
                                Intent main = new Intent(this, DashboardActivity.class);
                                main.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(main);
                                finish();
                            });
                })
                .addOnFailureListener(err -> {
                    setLoading(false);
                    Snackbar.make(register, TripShareUtils.friendlyError(err), Snackbar.LENGTH_LONG).show();
                });
    }
}
