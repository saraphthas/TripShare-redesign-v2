package com.example.tripshare;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

/** CHANGED: same logic, tidied. Uses a main-thread Handler (new Handler() is deprecated). */
public class SplashScreen extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash_screen);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            boolean signedIn = FirebaseAuth.getInstance().getCurrentUser() != null;
            Intent next = new Intent(this, signedIn ? DashboardActivity.class : LoginActivity.class);
            next.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(next);
            finish();
        }, 900);
    }
}
