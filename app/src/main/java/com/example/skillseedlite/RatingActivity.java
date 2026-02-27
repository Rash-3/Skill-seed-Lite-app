package com.example.skillseedlite;

import android.os.Bundle;
import android.widget.Button;
import android.widget.RatingBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.FirebaseDatabase;

public class RatingActivity extends AppCompatActivity {

    private RatingBar ratingBar;
    private String workerPhone;
    private String jobId;
    private String ownerPhone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Apply saved language
        String lang = getSharedPreferences("AppPrefs", MODE_PRIVATE)
                .getString("language", "en");
        LocaleHelper.setLocale(this, lang);

        setContentView(R.layout.activity_rating);

        ratingBar = findViewById(R.id.ratingBar);
        Button btnSubmit = findViewById(R.id.btnSubmitRating);

        workerPhone = getIntent().getStringExtra("workerPhone");
        jobId = getIntent().getStringExtra("jobId");
        ownerPhone = getIntent().getStringExtra("ownerPhone");

        btnSubmit.setOnClickListener(v -> submitRating());
    }

    private void submitRating() {
        float rating = ratingBar.getRating();

        if (rating == 0) {
            Toast.makeText(this, "Please select a rating", Toast.LENGTH_SHORT).show();
            return;
        }

        // Store this rating under worker -> ratings
        FirebaseDatabase.getInstance().getReference("users")
                .child(workerPhone)
                .child("ratings")
                .push()
                .setValue(rating);

        // Update job info
        FirebaseDatabase.getInstance().getReference("jobs")
                .child(ownerPhone)
                .child(jobId)
                .child("rated")
                .setValue(true);

        FirebaseDatabase.getInstance().getReference("jobs")
                .child(ownerPhone)
                .child(jobId)
                .child("rating")
                .setValue(rating)
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {
                        updateWorkerRating(workerPhone);
                        Toast.makeText(this, "Thank you for your feedback!", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Failed to submit rating.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void updateWorkerRating(String workerPhone) {

        FirebaseDatabase.getInstance().getReference("users")
                .child(workerPhone)
                .child("ratings")
                .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {

                    @Override
                    public void onDataChange(com.google.firebase.database.DataSnapshot snapshot) {

                        float total = 0;
                        int count = 0;

                        for (com.google.firebase.database.DataSnapshot ratingSnap : snapshot.getChildren()) {
                            Float r = ratingSnap.getValue(Float.class);
                            if (r != null) {
                                total += r;
                                count++;
                            }
                        }

                        if (count > 0) {
                            float avg = total / count;
                            FirebaseDatabase.getInstance().getReference("users")
                                    .child(workerPhone)
                                    .child("averageRating")
                                    .setValue(avg);
                        }
                    }

                    @Override
                    public void onCancelled(com.google.firebase.database.DatabaseError error) {}
                });
    }
}
