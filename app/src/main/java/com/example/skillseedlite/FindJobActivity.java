package com.example.skillseedlite;

import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import com.example.skillseedlite.model.JobDetail;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.database.DatabaseError;
import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FindJobActivity extends AppCompatActivity {

    private EditText etSearchJobs;
    private ImageView ivSearchJobs;
    private LinearLayout jobsListContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Apply saved language before loading UI
        String lang = getSharedPreferences("AppPrefs", MODE_PRIVATE)
                .getString("language", "en");
        LocaleHelper.setLocale(this, lang);

        setContentView(R.layout.activity_find_job);
        setTitle("Find a Job");

        etSearchJobs = findViewById(R.id.etSearchJobs);
        ivSearchJobs = findViewById(R.id.ivSearchJobs);
        jobsListContainer = findViewById(R.id.jobsListContainer);

        // Load all jobs initially
        loadAllJobs();

        if (ivSearchJobs != null) {
            ivSearchJobs.setOnClickListener(v -> {
                String q = etSearchJobs.getText() != null ? etSearchJobs.getText().toString().trim() : "";
                if (q.isEmpty()) loadAllJobs(); else searchJobsByType(q);
            });
        }

        etSearchJobs.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String q = etSearchJobs.getText() != null ? etSearchJobs.getText().toString().trim() : "";
                if (q.isEmpty()) loadAllJobs(); else searchJobsByType(q);
                return true;
            }
            return false;
        });
    }

    private void loadAllJobs() {
        jobsListContainer.removeAllViews();
        FirebaseDatabase.getInstance().getReference("jobs").get().addOnSuccessListener(snapshot -> {
            List<JobItem> all = new ArrayList<>();
            for (DataSnapshot phoneBucket : snapshot.getChildren()) {
                String ownerPhone = phoneBucket.getKey();
                for (DataSnapshot jobSnap : phoneBucket.getChildren()) {
                    JobDetail job = jobSnap.getValue(JobDetail.class);
                    if (job != null) all.add(new JobItem(ownerPhone, jobSnap.getKey(), job));
                }
            }
            renderJobs(all);
        }).addOnFailureListener(e -> Toast.makeText(this, "Failed to load jobs", Toast.LENGTH_SHORT).show());
    }

    private void searchJobsByType(String query) {
        jobsListContainer.removeAllViews();
        FirebaseDatabase.getInstance().getReference("jobs").get().addOnSuccessListener(snapshot -> {
            List<JobItem> results = new ArrayList<>();
            String q = query.toLowerCase(Locale.ROOT);
            for (DataSnapshot phoneBucket : snapshot.getChildren()) {
                String ownerPhone = phoneBucket.getKey();
                for (DataSnapshot jobSnap : phoneBucket.getChildren()) {
                    JobDetail job = jobSnap.getValue(JobDetail.class);
                    if (job != null) {
                        String type = job.getJobType() != null ? job.getJobType() : "";
                        if (type.toLowerCase(Locale.ROOT).contains(q)) results.add(new JobItem(ownerPhone, jobSnap.getKey(), job));
                    }
                }
            }
            if (results.isEmpty()) {
                Toast.makeText(this, "No jobs found for '" + query + "'", Toast.LENGTH_SHORT).show();
            }
            renderJobs(results);
        }).addOnFailureListener(e -> Toast.makeText(this, "Search failed", Toast.LENGTH_SHORT).show());
    }

    private void renderJobs(List<JobItem> jobs) {
        jobsListContainer.removeAllViews();
        if (jobs == null || jobs.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("No jobs available");
            jobsListContainer.addView(tv);
            return;
        }
        for (JobItem item : jobs) {
            JobDetail j = item.job;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(16, 16, 16, 16);

            // Thumbnail
            ImageView thumb = new ImageView(this);
            LinearLayout.LayoutParams imgParams = new LinearLayout.LayoutParams(160, 160); // ~80dp
            imgParams.rightMargin = 24;
            thumb.setLayoutParams(imgParams);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);

            List<String> imgs = j.getImages();
            String lastUrl = null;
            if (imgs != null && !imgs.isEmpty()) {
                lastUrl = imgs.get(imgs.size() - 1);
            }
            if (lastUrl != null && !lastUrl.isEmpty()) {
                Glide.with(this)
                        .load(lastUrl)
                        .placeholder(R.drawable.sample_work)
                        .centerCrop()
                        .into(thumb);
            } else {
                // Fallback: fetch owner's most recent work image from Firebase
                thumb.setImageResource(R.drawable.sample_work);
                if (item.ownerPhone != null && !item.ownerPhone.isEmpty()) {
                    FirebaseDatabase.getInstance().getReference("jobs").child(item.ownerPhone)
                            .addListenerForSingleValueEvent(new ValueEventListener() {
                                @Override public void onDataChange(DataSnapshot snapshot) {
                                    String recent = null;
                                    long bestTs = Long.MIN_VALUE;
                                    for (DataSnapshot jobSnap : snapshot.getChildren()) {
                                        JobDetail jd = jobSnap.getValue(JobDetail.class);
                                        if (jd == null) continue;
                                        long ts = jd.getTimestamp();
                                        List<String> imgs = jd.getImages();
                                        if (imgs != null && !imgs.isEmpty() && ts > bestTs) {
                                            bestTs = ts;
                                            recent = imgs.get(imgs.size() - 1);
                                        }
                                    }
                                    if (recent != null && !recent.isEmpty()) {
                                        Glide.with(FindJobActivity.this)
                                                .load(recent)
                                                .placeholder(R.drawable.sample_work)
                                                .centerCrop()
                                                .into(thumb);
                                    }
                                }
                                @Override public void onCancelled(DatabaseError error) { }
                            });
                }
            }

            // Text container
            LinearLayout column = new LinearLayout(this);
            column.setOrientation(LinearLayout.VERTICAL);

            TextView tNameType = new TextView(this);
            tNameType.setText((j.getJobType() != null ? j.getJobType() : "Job") + " • " + (j.getName() != null ? j.getName() : ""));
            TextView tMeta = new TextView(this);
            tMeta.setText((j.getArea() != null ? j.getArea() : "") + (j.getExperience() != null ? ("  •  " + j.getExperience()) : ""));

            column.addView(tNameType);
            column.addView(tMeta);

            row.addView(thumb);
            row.addView(column);

            // Open detail page on click
            final String imageForIntent = lastUrl;
            row.setOnClickListener(v -> {
                Intent i = new Intent(FindJobActivity.this, JobViewActivity.class);
                i.putExtra("name", j.getName());
                i.putExtra("ownerPhone", item.ownerPhone);
                i.putExtra("jobType", j.getJobType());
                i.putExtra("area", j.getArea());
                i.putExtra("experience", j.getExperience());
                i.putExtra("image", imageForIntent);
                i.putExtra("jobId", item.jobId);
                startActivity(i);
            });

            jobsListContainer.addView(row);
        }
    }

    private static class JobItem {
        final String ownerPhone;
        final String jobId;
        final JobDetail job;
        JobItem(String ownerPhone, String jobId, JobDetail job) {
            this.ownerPhone = ownerPhone;
            this.jobId = jobId;
            this.job = job;
        }
    }
}
