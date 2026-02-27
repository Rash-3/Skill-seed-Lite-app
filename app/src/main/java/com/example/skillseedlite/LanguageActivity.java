package com.example.skillseedlite;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class LanguageActivity extends AppCompatActivity {

    Button btnEnglish, btnTamil;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_language);

        btnEnglish = findViewById(R.id.btnEnglish);
        btnTamil = findViewById(R.id.btnTamil);

        btnEnglish.setOnClickListener(v -> setLanguage("en"));
        btnTamil.setOnClickListener(v -> setLanguage("ta"));
    }

    private void setLanguage(String langCode) {
        // Save language in SharedPreferences
        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        prefs.edit().putString("language", langCode).apply();

        // Apply selected locale immediately
        LocaleHelper.setLocale(this, langCode);

        // Go to login fresh
        Intent intent = new Intent(LanguageActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }
}
