package com.example.skillseedlite;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.skillseedlite.model.JobDetail;
import com.example.skillseedlite.model.Notification;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class MyJobsActivity extends AppCompatActivity {

    private LinearLayout jobsOwnerContainer;
    private String currentPhone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String lang = getSharedPreferences("AppPrefs", MODE_PRIVATE)
                .getString("language", "en");
        LocaleHelper.setLocale(this, lang);

        setContentView(R.layout.activity_my_jobs);
        setTitle("My Jobs");

        jobsOwnerContainer = findViewById(R.id.jobsOwnerContainer);

        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        currentPhone = prefs.getString("currentPhone", "");

        if (currentPhone == null || currentPhone.isEmpty()) {
            Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        loadMyJobsAndApplications();
    }

    private void loadMyJobsAndApplications() {
        jobsOwnerContainer.removeAllViews();

        FirebaseDatabase.getInstance().getReference("jobs")
                .child(currentPhone)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.hasChildren()) {
                        TextView tv = new TextView(this);
                        tv.setText("You have not posted any jobs.");
                        jobsOwnerContainer.addView(tv);
                        return;
                    }

                    for (DataSnapshot jobSnap : snapshot.getChildren()) {
                        String jobId = jobSnap.getKey();
                        JobDetail job = jobSnap.getValue(JobDetail.class);
                        addJobBlock(jobId, job);
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load jobs", Toast.LENGTH_SHORT).show()
                );
    }

    private void addJobBlock(String jobId, JobDetail job) {
        if (job == null) return;

        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (12 * getResources().getDisplayMetrics().density);
        block.setPadding(pad, pad, pad, pad);
        block.setBackgroundResource(R.drawable.job_block_background);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );

        int margin = (int) (8 * getResources().getDisplayMetrics().density);
        params.setMargins(margin, margin, margin, margin);
        block.setLayoutParams(params);

        TextView header = new TextView(this);
        String completedText = job.isCompleted() ? " 👍 Completed" : "";

        header.setText(
                (job.getJobType() != null ? job.getJobType() : "Job")
                        + (job.getName() != null ? " • " + job.getName() : "")
                        + completedText
        );

        header.setTextSize(18);
        block.addView(header);

        if (job.isCompleted()) {
            TextView statusText = new TextView(this);
            statusText.setText("Status: Completed");
            if (job.isRated()) {
                statusText.append(" • Rated: " + job.getRating() + "★");
            }
            block.addView(statusText);
        }

        FirebaseDatabase.getInstance().getReference("jobs")
                .child(currentPhone).child(jobId)
                .child("accepted").get()
                .addOnSuccessListener(accSnap -> {
                    if (accSnap.exists()) {
                        String accName = String.valueOf(accSnap.child("applicantName").getValue());
                        String accPhone = String.valueOf(accSnap.child("applicantPhone").getValue());
                        String accNote = String.valueOf(accSnap.child("note").getValue());

                        TextView accepted = new TextView(this);
                        accepted.setText("Accepted: " + accName + " (" + accPhone + ")\n" +
                                (accNote != null ? accNote : ""));
                        block.addView(accepted);

                        Button deleteBtn = new Button(this);
                        deleteBtn.setText("Delete Accepted Applicant");
                        deleteBtn.setOnClickListener(v -> deleteAcceptedApplicant(jobId, job));
                        block.addView(deleteBtn);
                    }
                });

        TextView appsHeader = new TextView(this);
        appsHeader.setText("Applications:");
        block.addView(appsHeader);

        LinearLayout appsContainer = new LinearLayout(this);
        appsContainer.setOrientation(LinearLayout.VERTICAL);
        block.addView(appsContainer);

        FirebaseDatabase.getInstance().getReference("applications")
                .child(currentPhone).child(jobId)
                .get()
                .addOnSuccessListener(appsSnap -> {
                    if (!appsSnap.hasChildren()) {
                        TextView tv = new TextView(this);
                        tv.setText("No applications yet.");
                        appsContainer.addView(tv);
                    } else {
                        for (DataSnapshot appSnap : appsSnap.getChildren()) {
                            String appKey = appSnap.getKey();
                            String name = String.valueOf(appSnap.child("applicantName").getValue());
                            String phone = String.valueOf(appSnap.child("applicantPhone").getValue());
                            String note = String.valueOf(appSnap.child("note").getValue());
                            String status = String.valueOf(appSnap.child("status").getValue());

                            LinearLayout row = new LinearLayout(this);
                            row.setOrientation(LinearLayout.VERTICAL);

                            TextView tv = new TextView(this);
                            tv.setText(name + " (" + phone + ")\n"
                                    + (note != null ? note : "")
                                    + ("accepted".equals(status) ? "\n[ACCEPTED]" : ""));
                            row.addView(tv);

                            if (!"accepted".equals(status)) {
                                Button acceptBtn = new Button(this);
                                acceptBtn.setText("Accept");
                                acceptBtn.setOnClickListener(v ->
                                        acceptApplicant(jobId, appKey, name, phone, note)
                                );
                                row.addView(acceptBtn);
                            }
                            appsContainer.addView(row);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    TextView tv = new TextView(this);
                    tv.setText("Failed to load applications");
                    appsContainer.addView(tv);
                });

        if (!job.isCompleted() && job.getAcceptedApplicantPhone() != null) {
            Button completeBtn = new Button(this);
            completeBtn.setText("Mark as Complete");
            completeBtn.setOnClickListener(v -> markJobAsComplete(jobId, job));
            block.addView(completeBtn);
        }

        jobsOwnerContainer.addView(block);
    }

    private void acceptApplicant(String jobId, String appKey, String name, String phone, String note) {

        FirebaseDatabase.getInstance().getReference("jobs")
                .child(currentPhone).child(jobId).child("accepted")
                .setValue(new Accepted(name, phone, note))
                .addOnCompleteListener(t1 -> {

                    if (!t1.isSuccessful()) {
                        Toast.makeText(this, "Failed to accept", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    FirebaseDatabase.getInstance().getReference("applications")
                            .child(currentPhone).child(jobId).child(appKey)
                            .child("status").setValue("accepted")
                            .addOnCompleteListener(t2 -> {

                                if (t2.isSuccessful()) {
                                    Toast.makeText(this, "Applicant accepted", Toast.LENGTH_SHORT).show();
                                    loadMyJobsAndApplications();
                                } else {
                                    Toast.makeText(this, "Failed to update status", Toast.LENGTH_SHORT).show();
                                }
                            });
                });
    }

    private void deleteAcceptedApplicant(String jobId, JobDetail job) {

        FirebaseDatabase.getInstance().getReference("jobs")
                .child(currentPhone).child(jobId).child("accepted")
                .addListenerForSingleValueEvent(new ValueEventListener() {

                    @Override
                    public void onDataChange(DataSnapshot acceptedSnap) {

                        if (!acceptedSnap.exists()) {
                            Toast.makeText(MyJobsActivity.this, "No accepted applicant", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        String workerPhone = acceptedSnap.child("applicantPhone").getValue(String.class);
                        String jobType = job.getJobType();

                        if (workerPhone == null || workerPhone.isEmpty()) {
                            Toast.makeText(MyJobsActivity.this, "Error: Worker phone missing", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        FirebaseDatabase.getInstance().getReference("jobs")
                                .child(currentPhone).child(jobId).child("accepted")
                                .removeValue()
                                .addOnCompleteListener(task -> {

                                    if (task.isSuccessful()) {
                                        sendRatingRequestToWorker(workerPhone, currentPhone, jobType, jobId);
                                        Toast.makeText(MyJobsActivity.this, "Accepted applicant removed", Toast.LENGTH_SHORT).show();
                                        loadMyJobsAndApplications();
                                    } else {
                                        Toast.makeText(MyJobsActivity.this, "Failed to delete", Toast.LENGTH_SHORT).show();
                                    }
                                });
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {}
                });
    }

    private void markJobAsComplete(String jobId, JobDetail job) {

        if (job.getAcceptedApplicantPhone() == null) {
            Toast.makeText(this, "No accepted applicant", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseDatabase.getInstance().getReference("jobs")
                .child(currentPhone).child(jobId)
                .child("completed").setValue(true)
                .addOnCompleteListener(task -> {

                    if (!task.isSuccessful()) {
                        Toast.makeText(this, "Failed to mark complete", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    FirebaseDatabase.getInstance().getReference("jobs")
                            .child(currentPhone).child(jobId)
                            .child("completedBy")
                            .setValue(job.getAcceptedApplicantPhone());

                    sendRatingNotification(
                            job.getPostedByPhone(),
                            job.getAcceptedApplicantPhone(),
                            job.getJobType(),
                            jobId
                    );

                    Toast.makeText(this, "Job marked as complete", Toast.LENGTH_SHORT).show();
                    loadMyJobsAndApplications();
                });
    }

    // ✅ FIXED — Your broken section was here!
    private void sendRatingNotification(String posterPhone, String workerPhone, String jobType, String jobId) {

        if (posterPhone == null) return;

        FirebaseDatabase.getInstance().getReference("users")
                .child(workerPhone).child("name")
                .addListenerForSingleValueEvent(new ValueEventListener() {

                    @Override
                    public void onDataChange(DataSnapshot snapshot) {

                        String workerName = snapshot.getValue(String.class);
                        if (workerName == null) workerName = "a worker";

                        String message = "Rate your experience with " + workerName + " for " + jobType;

                        FirebaseDatabase.getInstance().getReference("notifications")
                                .child(posterPhone)
                                .push()
                                .setValue(new Notification(
                                        message,
                                        System.currentTimeMillis(),
                                        "RATING_REQUEST",
                                        workerPhone,
                                        jobId,
                                        posterPhone
                                ));
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {}
                });
    }

    private void sendRatingRequestToWorker(String workerPhone, String posterPhone, String jobType, String jobId) {

        String message = "Please rate the job poster for the job: " + jobType;

        FirebaseDatabase.getInstance().getReference("notifications")
                .child(workerPhone)
                .push()
                .setValue(new Notification(
                        message,
                        System.currentTimeMillis(),
                        "WORKER_RATE_POSTER",
                        posterPhone,
                        jobId,
                        workerPhone
                ));
    }

    public static class Accepted {
        public String applicantName;
        public String applicantPhone;
        public String note;

        public Accepted() {}

        public Accepted(String n, String p, String no) {
            applicantName = n;
            applicantPhone = p;
            note = no;
        }
    }
}
