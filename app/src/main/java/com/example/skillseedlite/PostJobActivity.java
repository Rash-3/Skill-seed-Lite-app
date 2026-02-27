package com.example.skillseedlite;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.LinearLayout;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

public class PostJobActivity extends AppCompatActivity {

    LinearLayout btnTailoring, btnElectrical, btnPottery, btnFarming;
    ImageButton btnBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Apply saved language before loading UI
        String lang = getSharedPreferences("AppPrefs", MODE_PRIVATE)
                .getString("language", "en");
        LocaleHelper.setLocale(this, lang);

        setContentView(R.layout.activity_post_job);

        // Initialize buttons
        btnTailoring = findViewById(R.id.btnTailoring);
        btnElectrical = findViewById(R.id.btnElectrical);
        btnPottery = findViewById(R.id.btnPottery);
        btnFarming = findViewById(R.id.btnFarming);
        btnBack = findViewById(R.id.btnBack);

        // Job click listeners
        btnTailoring.setOnClickListener(v -> openDetailPage(getString(R.string.tailoring)));
        btnElectrical.setOnClickListener(v -> openDetailPage(getString(R.string.electrical_repair)));
        btnPottery.setOnClickListener(v -> openDetailPage(getString(R.string.pottery)));
        btnFarming.setOnClickListener(v -> openDetailPage(getString(R.string.farming_help)));

        // UI Back button
        btnBack.setOnClickListener(v -> goToHome());

        // Device Back button
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                goToHome();
            }
        });
    }

    /** Navigate to job detail page **/
    private void openDetailPage(String jobType) {
        Intent intent = new Intent(PostJobActivity.this, PostJobDetailActivity.class);
        intent.putExtra("JOB_TYPE", jobType);
        startActivity(intent);
    }

    /** Return to main screen **/
    private void goToHome() {
        Intent intent = new Intent(PostJobActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}
