package com.example.skillseedlite;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Apply saved language (if already chosen) before loading splash UI
        String lang = getSharedPreferences("AppPrefs", MODE_PRIVATE)
                .getString("language", "en");
        LocaleHelper.setLocale(this, lang);

        setContentView(R.layout.activity_splash); // your lavender splash layout

        TextView countdownText = findViewById(R.id.countdownText);
        long durationMs = 3000; // 3 seconds
        new CountDownTimer(durationMs, 1000) {
            public void onTick(long millisUntilFinished) {
                long seconds = (millisUntilFinished + 999) / 1000;
                if (countdownText != null) {
                    countdownText.setText("Continuing in " + seconds + "s...");
                }
            }
            public void onFinish() {
                Intent intent = new Intent(SplashActivity.this, LanguageActivity.class);
                startActivity(intent);
                finish();
            }
        }.start();
    }
}
