package com.example.mymusicapp.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.mymusicapp.R;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DURATION = 3000; // 2 seconds

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        Log.d("SplashActivity", "Splash started");

        ImageView logo = findViewById(R.id.splash_logo);
        Animation scaleAnimation = AnimationUtils.loadAnimation(this, R.anim.scale_zoom);
        logo.startAnimation(scaleAnimation);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Log.d("SplashActivity", "Navigating to MainActivity");
            startActivity(new Intent(SplashActivity.this, MainActivity.class));
            finish();
        }, SPLASH_DURATION);
    }
}
