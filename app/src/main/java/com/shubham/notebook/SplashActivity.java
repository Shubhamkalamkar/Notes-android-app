package com.shubham.notebook;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SplashActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable navigateRunnable = () -> {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        FirebaseAuth auth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = auth.getCurrentUser();

        if (utility.isUserAuthorized(currentUser)) {
            startActivity(new Intent(SplashActivity.this, MainActivity.class));
        } else {
            if (currentUser != null) {
                auth.signOut();
            }
            startActivity(new Intent(SplashActivity.this, LoginActivity.class));
        }
        finish();
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        utility.applySystemBarInsets(this, findViewById(R.id.root_layout), false);

        handler.postDelayed(navigateRunnable, 1000);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(navigateRunnable);
        super.onDestroy();
    }
}
