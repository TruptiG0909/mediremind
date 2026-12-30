package com.androidstudio.mediremind.activities;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.AlphaAnimation;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.androidstudio.mediremind.R;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DURATION = 2000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable launchMain = this::openMain;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Fade-in animation
        TextView tvTitle = findViewById(R.id.tv_app_name);
        TextView tvSub   = findViewById(R.id.tv_tagline);

        AlphaAnimation fadeIn = new AlphaAnimation(0f, 1f);
        fadeIn.setDuration(1000);
        fadeIn.setFillAfter(true);
        tvTitle.startAnimation(fadeIn);
        tvSub.startAnimation(fadeIn);

        handler.postDelayed(launchMain, SPLASH_DURATION);
    }

    private void openMain() {
        startActivity(new Intent(SplashActivity.this, MainActivity.class));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN,
                    android.R.anim.fade_in, android.R.anim.fade_out);
        } else {
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        }
        finish();
    }

    @Override
    protected void onDestroy() {
        // If the user backs out during the splash, don't launch MainActivity afterwards.
        handler.removeCallbacks(launchMain);
        super.onDestroy();
    }
}
