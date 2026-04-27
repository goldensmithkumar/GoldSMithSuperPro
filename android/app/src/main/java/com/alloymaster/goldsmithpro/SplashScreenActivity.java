package com.alloymaster.goldsmithpro;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class SplashScreenActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Hide UI for fullscreen immersive experience
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        View logo = findViewById(R.id.imgLogo);
        View title = findViewById(R.id.textTitle);

        // Prepare animations
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(logo, "scaleX", 0.5f, 1.0f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(logo, "scaleY", 0.5f, 1.0f);
        ObjectAnimator alphaLogo = ObjectAnimator.ofFloat(logo, "alpha", 0f, 1f);

        ObjectAnimator alphaTitle = ObjectAnimator.ofFloat(title, "alpha", 0f, 1f);
        alphaTitle.setStartDelay(500);

        AnimatorSet set = new AnimatorSet();
        set.playTogether(scaleX, scaleY, alphaLogo, alphaTitle);
        set.setDuration(1500);
        set.setInterpolator(new android.view.animation.OvershootInterpolator(1.2f));
        set.start();

        // Navigate to Main after 3.5 seconds
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Intent intent = new Intent(SplashScreenActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
            // Smooth transition
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        }, 3500);
    }
}
