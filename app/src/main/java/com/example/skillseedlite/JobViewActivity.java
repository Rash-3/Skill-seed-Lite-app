package com.example.skillseedlite;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.firebase.database.FirebaseDatabase;

public class JobViewActivity extends AppCompatActivity {

    private ImageView ivJobImage;
    private TextView tvJobTypeName, tvAreaExp;
    private Button btnApply, btnViewProfile;

    private String ownerPhone;
    private String jobType;
    private String jobId;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Apply saved language before loading UI
        String lang = getSharedPreferences("AppPrefs", MODE_PRIVATE)
                .getString("language", "en");
        LocaleHelper.setLocale(this, lang);

        setContentView(R.layout.activity_job_view);
        setTitle("Job Details");

        ivJobImage = findViewById(R.id.ivJobImage);
        tvJobTypeName = findViewById(R.id.tvJobTypeName);
        tvAreaExp = findViewById(R.id.tvAreaExp);
        btnApply = findViewById(R.id.btnApply);
        btnViewProfile = findViewById(R.id.btnViewProfile);

        String name = getIntent().getStringExtra("name");
        ownerPhone = getIntent().getStringExtra("ownerPhone");
        jobType = getIntent().getStringExtra("jobType");
        String area = getIntent().getStringExtra("area");
        String exp = getIntent().getStringExtra("experience");
        String image = getIntent().getStringExtra("image");
        jobId = getIntent().getStringExtra("jobId");

        tvJobTypeName.setText((jobType != null ? jobType : "Job") + " • " + (name != null ? name : ""));
        tvAreaExp.setText((area != null ? area : "") + (exp != null ? ("  •  " + exp) : ""));
        if (image != null && !image.isEmpty()) {
            Glide.with(this).load(image).placeholder(R.drawable.sample_work).centerCrop().into(ivJobImage);
        } else {
            ivJobImage.setImageResource(R.drawable.sample_work);
        }

        btnApply.setOnClickListener(v -> showApplyDialog());

        btnViewProfile.setOnClickListener(v -> {
            if (ownerPhone == null || ownerPhone.isEmpty()) {
                Toast.makeText(this, "Profile not available", Toast.LENGTH_SHORT).show();
                return;
            }
            android.content.Intent intent = new android.content.Intent(JobViewActivity.this, ProfileActivity.class);
            intent.putExtra("phone", ownerPhone);
            startActivity(intent);
        });
    }

    private void showApplyDialog() {
        final EditText etName = new EditText(this);
        etName.setHint("Your name");
        final EditText etPhone = new EditText(this);
        etPhone.setHint("Your phone");
        etPhone.setInputType(InputType.TYPE_CLASS_PHONE);
        final EditText etNote = new EditText(this);
        etNote.setHint("Your need / note");

        // Container
        androidx.appcompat.widget.LinearLayoutCompat layout = new androidx.appcompat.widget.LinearLayoutCompat(this);
        layout.setOrientation(androidx.appcompat.widget.LinearLayoutCompat.VERTICAL);
        int p = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(p, p, p, p);
        layout.addView(etName);
        layout.addView(etPhone);
        layout.addView(etNote);

        new AlertDialog.Builder(this)
                .setTitle("Register for this job")
                .setView(layout)
                .setPositiveButton("Submit", (d, w) -> submitApplication(etName.getText().toString().trim(), etPhone.getText().toString().trim(), etNote.getText().toString().trim()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void submitApplication(String applicantName, String applicantPhone, String note) {
        if (ownerPhone == null || ownerPhone.isEmpty()) {
            Toast.makeText(this, "Invalid job owner", Toast.LENGTH_SHORT).show();
            return;
        }
        if (jobId == null || jobId.isEmpty()) {
            Toast.makeText(this, "Invalid job", Toast.LENGTH_SHORT).show();
            return;
        }
        if (applicantName.isEmpty() || applicantPhone.isEmpty()) {
            Toast.makeText(this, "Enter name and phone", Toast.LENGTH_SHORT).show();
            return;
        }
        long ts = System.currentTimeMillis();
        // Write application under owner and this job
        FirebaseDatabase.getInstance().getReference("applications").child(ownerPhone).child(jobId).push()
                .setValue(new Application(applicantName, applicantPhone, jobType, jobId, note, ts, "pending"))
                .addOnCompleteListener(t -> {
                    // Write notification under owner
                    String message = applicantName + " applied for your " + (jobType != null ? jobType : "job");
                    FirebaseDatabase.getInstance().getReference("notifications").child(ownerPhone).push()
                            .setValue(new Notification(message, ts, "NEW_APPLICATION", applicantPhone, jobId))
                            .addOnCompleteListener(t2 -> {
                                if (t.isSuccessful() && t2.isSuccessful()) {
                                    Toast.makeText(this, "Applied successfully", Toast.LENGTH_LONG).show();
                                    finish();
                                } else {
                                    Toast.makeText(this, "Failed to apply", Toast.LENGTH_SHORT).show();
                                }
                            });
                });
    }

    // Simple data holders
    public static class Application {
        public String applicantName;
        public String applicantPhone;
        public String jobType;
        public String jobId;
        public String note;
        public long timestamp;
        public String status; // pending/accepted
        public Application() {}
        public Application(String a, String p, String j, String jid, String n, long t, String s) {
            applicantName=a; applicantPhone=p; jobType=j; jobId=jid; note=n; timestamp=t; status=s;
        }
    }
    public static class Notification {
        public String message;
        public long timestamp;
        public String type; // "NEW_APPLICATION", "APPLICATION_ACCEPTED", "RATING_REQUEST"
        public String workerPhone; // For rating requests
        public String jobId; // For rating requests
        
        public Notification() {}
        
        public Notification(String message, long timestamp, String type, String workerPhone, String jobId) {
            this.message = message;
            this.timestamp = timestamp;
            this.type = type;
            this.workerPhone = workerPhone;
            this.jobId = jobId;
        }
    }
}
