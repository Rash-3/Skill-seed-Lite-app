package com.example.skillseedlite;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.skillseedlite.adapter.WorkGridAdapter;
import com.example.skillseedlite.model.JobDetail;
import com.example.skillseedlite.model.WorkModel;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.List;

public class ProfileActivity extends AppCompatActivity {

    // UI COMPONENTS
    private TextView tvUserName, tvUserPhone, tvUserAddress;
    private TextView tvJobsCompleted, tvRating, tvExperience, tvWorkingHours;

    private ImageView ivProfilePic;
    private GridView gridJobWorks;     // First grid
    private GridView gridUserWorks;    // Second grid
    private Button btnAddWork;

    // TWO LISTS FOR TWO GRIDS
    private final List<WorkModel> jobWorkList = new ArrayList<>();
    private final List<WorkModel> userWorkList = new ArrayList<>();

    private WorkGridAdapter jobAdapter;
    private WorkGridAdapter userAdapter;

    private String ownerPhone;
    private String pendingUserKey;

    // GALLERY ONLY
    private static final int REQUEST_GALLERY = 102;

    private Uri selectedImageUri;
    private AlertDialog currentDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String lang = getSharedPreferences("AppPrefs", MODE_PRIVATE)
                .getString("language", "en");
        LocaleHelper.setLocale(this, lang);

        setContentView(R.layout.activity_profile);

        initViews();
        loadFallbackProfileFromPrefs();

        ownerPhone = getIntent().getStringExtra("phone");
        pendingUserKey = getIntent().getStringExtra("userKey");

        if (TextUtils.isEmpty(ownerPhone)) {
            ownerPhone = getSharedPreferences("AppPrefs", MODE_PRIVATE)
                    .getString("currentPhone", "");
        }

        if (!TextUtils.isEmpty(ownerPhone)) startProfileLoad(ownerPhone);
        else if (!TextUtils.isEmpty(pendingUserKey)) resolvePhoneFromUsername(pendingUserKey);

        btnAddWork.setOnClickListener(v -> showAddWorkDialog());
    }

    // INITIALIZE VIEWS
    private void initViews() {
        tvUserName = findViewById(R.id.tvUserName);
        tvUserPhone = findViewById(R.id.tvUserPhone);
        tvUserAddress = findViewById(R.id.tvUserAddress);
        tvJobsCompleted = findViewById(R.id.tvJobsCompleted);
        tvRating = findViewById(R.id.tvRating);
        tvExperience = findViewById(R.id.tvExperience);
        tvWorkingHours = findViewById(R.id.tvWorkingHours);
        ivProfilePic = findViewById(R.id.ivProfilePic);

        gridJobWorks = findViewById(R.id.gridJobWorks);
        gridUserWorks = findViewById(R.id.gridUserWorks);
        btnAddWork = findViewById(R.id.btnAddWork);

        jobAdapter = new WorkGridAdapter(this, jobWorkList);
        userAdapter = new WorkGridAdapter(this, userWorkList);

        gridJobWorks.setAdapter(jobAdapter);
        gridUserWorks.setAdapter(userAdapter);
    }

    // FALLBACK
    private void loadFallbackProfileFromPrefs() {
        SharedPreferences prefs = getSharedPreferences("JobDetails", MODE_PRIVATE);

        tvUserName.setText(prefs.getString("name", "User Name"));
        tvUserPhone.setText(prefs.getString("phone", "+91 00000 00000"));
        tvUserAddress.setText(prefs.getString("address", "Unknown"));
    }

    // PROFILE LOADING
    private void startProfileLoad(String phone) {
        ownerPhone = phone;
        loadUserDetailsFromJobs();
        loadJobWorks();
        loadUserWorks();
        loadStatsAndExperience();
        loadRatingFromUsersNode();
    }

    private void resolvePhoneFromUsername(String usernameKey) {
        FirebaseDatabase.getInstance().getReference("users")
                .child(usernameKey)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        String phone = snapshot.child("phone").getValue(String.class);
                        if (!TextUtils.isEmpty(phone)) startProfileLoad(phone);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    // BASIC USER DETAILS
    private void loadUserDetailsFromJobs() {
        FirebaseDatabase.getInstance().getReference("jobs")
                .child(ownerPhone)
                .limitToFirst(1)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot ds) {
                        for (DataSnapshot jobSnap : ds.getChildren()) {
                            JobDetail job = jobSnap.getValue(JobDetail.class);
                            if (job == null) continue;

                            if (!TextUtils.isEmpty(job.getName()))
                                tvUserName.setText(job.getName());

                            if (!TextUtils.isEmpty(job.getPhone()))
                                tvUserPhone.setText(job.getPhone());

                            if (!TextUtils.isEmpty(job.getAddress()))
                                tvUserAddress.setText(job.getAddress());

                            if (job.getImages() != null && !job.getImages().isEmpty()) {
                                Glide.with(ProfileActivity.this)
                                        .load(job.getImages().get(0))
                                        .placeholder(R.drawable.ic_profile_placeholder)
                                        .into(ivProfilePic);
                            }
                            return;
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    // FIRST GRID – JOB WORKS
    private void loadJobWorks() {
        FirebaseDatabase.getInstance().getReference("jobs")
                .child(ownerPhone)
                .orderByChild("timestamp")
                .limitToLast(10)
                .addListenerForSingleValueEvent(new ValueEventListener() {

                    @Override
                    public void onDataChange(@NonNull DataSnapshot ds) {
                        jobWorkList.clear();

                        for (DataSnapshot jobSnap : ds.getChildren()) {
                            JobDetail job = jobSnap.getValue(JobDetail.class);
                            if (job == null) continue;

                            if (job.getImages() != null && !job.getImages().isEmpty()) {

                                String lastImg = job.getImages().get(job.getImages().size() - 1);
                                String desc = job.getDescription() != null ? job.getDescription() : "";

                                WorkModel model = new WorkModel(lastImg, job.getJobType(), desc);
                                model.setWorkId(jobSnap.getKey());
                                model.setUserId(ownerPhone);

                                jobWorkList.add(0, model);
                            }

                        }

                        jobAdapter.updateData(jobWorkList);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    // SECOND GRID – USER SAVED WORKS
    private void loadUserWorks() {
        FirebaseDatabase.getInstance().getReference("users")
                .child(ownerPhone)
                .child("works")
                .addListenerForSingleValueEvent(new ValueEventListener() {

                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {

                        userWorkList.clear();

                        for (DataSnapshot ds : snapshot.getChildren()) {
                            WorkModel w = ds.getValue(WorkModel.class);
                            if (w != null) userWorkList.add(w);
                        }

                        userAdapter.updateData(userWorkList);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    // STATS & EXPERIENCE
    private void loadStatsAndExperience() {

        FirebaseDatabase.getInstance().getReference("applications")
                .addListenerForSingleValueEvent(new ValueEventListener() {

                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {

                        int registerCount = 0;

                        for (DataSnapshot owner : snapshot.getChildren()) {
                            for (DataSnapshot job : owner.getChildren()) {
                                for (DataSnapshot app : job.getChildren()) {

                                    String phone = app.child("applicantPhone").getValue(String.class);

                                    if (phone != null && phone.equals(ownerPhone)) {
                                        registerCount++;
                                    }
                                }
                            }
                        }

                        tvJobsCompleted.setText(String.valueOf(registerCount));
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });

        FirebaseDatabase.getInstance().getReference("jobs")
                .child(ownerPhone)
                .orderByChild("timestamp")
                .limitToLast(1)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot ds) {
                        for (DataSnapshot snap : ds.getChildren()) {
                            JobDetail j = snap.getValue(JobDetail.class);
                            if (j == null) continue;

                            tvExperience.setText(
                                    !TextUtils.isEmpty(j.getExperience()) ?
                                            j.getExperience() : "Not specified"
                            );

                            tvWorkingHours.setText(
                                    !TextUtils.isEmpty(j.getHours()) ?
                                            j.getHours() : "Not specified"
                            );
                            return;
                        }

                        tvExperience.setText("Not specified");
                        tvWorkingHours.setText("Not specified");
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    private void loadRatingFromUsersNode() {
        FirebaseDatabase.getInstance().getReference("users")
                .child(ownerPhone)
                .child("averageRating")
                .addListenerForSingleValueEvent(new ValueEventListener() {

                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Float avg = snapshot.getValue(Float.class);
                        tvRating.setText(avg != null ? String.format("%.1f", avg) : "0.0");
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        tvRating.setText("0.0");
                    }
                });
    }

    // ADD WORK DIALOG (GALLERY ONLY)
    private void showAddWorkDialog() {

        selectedImageUri = null;  // Reset every time dialog opens

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_add_work, null);

        ImageView ivPreview = view.findViewById(R.id.ivPreview);
        EditText etDescription = view.findViewById(R.id.etDescription);
        Button btnSelectImage = view.findViewById(R.id.btnSelectImage);
        Button btnSave = view.findViewById(R.id.btnSave);

        builder.setView(view);
        currentDialog = builder.create();
        currentDialog.show();

        // GALLERY ONLY
        btnSelectImage.setOnClickListener(v -> openGallery());

        btnSave.setOnClickListener(v -> {

            if (selectedImageUri == null) {
                Toast.makeText(this, "Select an image!", Toast.LENGTH_SHORT).show();
                return;
            }

            String desc = etDescription.getText().toString().trim();

            if (desc.isEmpty()) {
                Toast.makeText(this, "Enter description!", Toast.LENGTH_SHORT).show();
                return;
            }

            uploadWorkToFirebase(selectedImageUri, desc);
        });
    }

    // OPEN GALLERY
    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        startActivityForResult(intent, REQUEST_GALLERY);
    }

    // HANDLE GALLERY RESULT
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null) return;

        if (requestCode == REQUEST_GALLERY) {
            selectedImageUri = data.getData();

            if (currentDialog != null && selectedImageUri != null) {
                ImageView ivPreview = currentDialog.findViewById(R.id.ivPreview);
                if (ivPreview != null) {
                    Glide.with(this).load(selectedImageUri).into(ivPreview);
                }
            }
        }
    }

    // UPLOAD IMAGE & SAVE WORK
    private void uploadWorkToFirebase(Uri uri, String description) {

        String phone = getSharedPreferences("AppPrefs", MODE_PRIVATE)
                .getString("currentPhone", "");

        // 1) Immediately tell user it's saved
        Toast.makeText(ProfileActivity.this,
                "Saved successfully!",
                Toast.LENGTH_SHORT).show();

        // 2) Close dialog immediately
        if (currentDialog != null)
            currentDialog.dismiss();

        // 3) Add temporary local work entry to list so it appears instantly
        WorkModel temp = new WorkModel(
                uri.toString(),    // use local uri temporarily
                "Work",
                description
        );
        temp.setUserId(phone);
        userWorkList.add(0, temp);
        userAdapter.updateData(userWorkList);

        // 4) Now perform async upload to Firebase (in background)
        StorageReference ref = FirebaseStorage.getInstance()
                .getReference("work_images")
                .child(phone)
                .child("IMG_" + System.currentTimeMillis() + ".jpg");

        ref.putFile(uri)
                .addOnSuccessListener(taskSnapshot ->
                        ref.getDownloadUrl().addOnSuccessListener(downloadUri -> {

                            WorkModel work = new WorkModel(
                                    downloadUri.toString(),
                                    "Work",
                                    description
                            );
                            work.setUserId(phone);

                            FirebaseDatabase.getInstance().getReference("users")
                                    .child(phone)
                                    .child("works")
                                    .push()
                                    .setValue(work);
                        })
                );
    }

}
