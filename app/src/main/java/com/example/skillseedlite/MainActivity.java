package com.example.skillseedlite;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.skillseedlite.model.JobDetail;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private EditText etSearch;
    private ImageView ivMic;

    private LinearLayout navJobs, navNotifications, navProfile;
    private TextView nearbyJobsLabel;
    private LinearLayout jobsContainer;

    private FusedLocationProviderClient fusedLocationClient;
    private static final int REQ_LOCATION = 201;
    private static final int VOICE_REQUEST_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String lang = getSharedPreferences("AppPrefs", MODE_PRIVATE)
                .getString("language", "en");
        LocaleHelper.setLocale(this, lang);

        setContentView(R.layout.activity_main);

        etSearch = findViewById(R.id.etSearch);
        ivMic = findViewById(R.id.ivMic);

        LinearLayout btnPostJob = findViewById(R.id.btnPostJob);
        LinearLayout btnFindJob = findViewById(R.id.btnFindJob);

        navJobs = findViewById(R.id.navJobs);
        navNotifications = findViewById(R.id.navNotifications);
        navProfile = findViewById(R.id.navProfile);

        nearbyJobsLabel = findViewById(R.id.nearbyJobsLabel);
        jobsContainer = findViewById(R.id.jobsContainer);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Auto request location permission
        checkLocationPermissionAndStart();

        // Navigation listeners
        btnPostJob.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, PostJobActivity.class)));
        btnFindJob.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, FindJobActivity.class)));
        navJobs.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, MyJobsActivity.class)));
        navNotifications.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, NotificationsActivity.class)));

        // ⭐ UPDATED - Pass current user's phone number to ProfileActivity
        navProfile.setOnClickListener(v -> {
            String currentPhone = getSharedPreferences("AppPrefs", MODE_PRIVATE)
                    .getString("currentPhone", "");

            Intent profileIntent = new Intent(MainActivity.this, ProfileActivity.class);
            profileIntent.putExtra("phone", currentPhone);
            startActivity(profileIntent);
        });

        // Search
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                String searchQuery = etSearch.getText().toString().trim();
                if (!searchQuery.isEmpty()) searchUserOrJob(searchQuery);
                return true;
            }
            return false;
        });

        // Voice search
        ivMic.setOnClickListener(v -> {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ta-IN");
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.voice_prompt_search));

            try {
                startActivityForResult(intent, VOICE_REQUEST_CODE);
            } catch (Exception e) {
                Toast.makeText(this, getString(R.string.toast_voice_input_not_supported), Toast.LENGTH_SHORT).show();
            }
        });

        nearbyJobsLabel.setOnClickListener(v -> checkLocationPermissionAndStart());
    }

    private void checkLocationPermissionAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {

            requestAndLoadNearby();

        } else {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    REQ_LOCATION);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            requestAndLoadNearby();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == VOICE_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            ArrayList<String> result = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);

            if (result != null && !result.isEmpty()) {
                String searchText = result.get(0);
                etSearch.setText(searchText);
                searchUserOrJob(searchText);
            }
        }
    }

    private void requestAndLoadNearby() {

        jobsContainer.removeAllViews();
        TextView loadingText = new TextView(this);
        loadingText.setText("Finding nearby jobs...");
        loadingText.setPadding(32, 32, 32, 32);
        jobsContainer.addView(loadingText);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        loadNearbyForLocation(location);
                    } else {

                        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                                != PackageManager.PERMISSION_GRANTED) {
                            return;
                        }

                        fusedLocationClient.getCurrentLocation(
                                Priority.PRIORITY_HIGH_ACCURACY, null
                        ).addOnSuccessListener(this::loadNearbyForLocation);
                    }
                });
    }

    private void loadNearbyForLocation(Location location) {
        if (location == null) return;

        new Thread(() -> {
            String area = null;
            try {
                Geocoder geocoder = new Geocoder(MainActivity.this, new Locale("en", "IN"));
                List<Address> list = geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1);
                if (!list.isEmpty()) {
                    Address a = list.get(0);
                    area = a.getSubLocality() != null ? a.getSubLocality() : a.getLocality();
                }
            } catch (Exception ignored) {}

            String finalArea = area;
            runOnUiThread(() -> {
                if (finalArea == null) {
                    Toast.makeText(this, getString(R.string.toast_unable_detect_area), Toast.LENGTH_SHORT).show();
                } else {
                    fetchJobsByArea(finalArea);
                }
            });

        }).start();
    }

    private void fetchJobsByArea(String myArea) {
        jobsContainer.removeAllViews();

        FirebaseDatabase.getInstance().getReference("jobs").get()
                .addOnSuccessListener(snapshot -> {

                    List<JobDetail> results = new ArrayList<>();

                    for (DataSnapshot phoneBucket : snapshot.getChildren()) {
                        String ownerPhone = phoneBucket.getKey();

                        for (DataSnapshot jobSnap : phoneBucket.getChildren()) {
                            JobDetail job = jobSnap.getValue(JobDetail.class);

                            if (job != null && job.getArea() != null &&
                                    job.getArea().toLowerCase().contains(myArea.toLowerCase())) {

                                job.setOwnerPhone(ownerPhone);
                                job.setJobId(jobSnap.getKey());
                                results.add(job);
                            }
                        }
                    }

                    renderNearby(results);
                });
    }

    private void searchUserOrJob(String query) {
        FirebaseDatabase.getInstance().getReference("users")
                .orderByChild("name")
                .startAt(query).endAt(query + "\uf8ff")
                .addListenerForSingleValueEvent(new ValueEventListener() {

                    @Override
                    public void onDataChange(DataSnapshot dataSnapshot) {

                        if (dataSnapshot.exists()) {

                            String userPhone = dataSnapshot.getChildren().iterator().next().getKey();

                            Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
                            intent.putExtra("phone", userPhone);
                            startActivity(intent);

                        } else {
                            searchJobs(query);
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError databaseError) {
                        Toast.makeText(MainActivity.this, getString(R.string.toast_search_failed), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void searchJobs(String query) {

        FirebaseDatabase.getInstance().getReference("jobs")
                .addListenerForSingleValueEvent(new ValueEventListener() {

                    @Override
                    public void onDataChange(DataSnapshot dataSnapshot) {

                        List<JobDetail> results = new ArrayList<>();

                        for (DataSnapshot phoneBucket : dataSnapshot.getChildren()) {
                            String ownerPhone = phoneBucket.getKey();

                            for (DataSnapshot jobSnap : phoneBucket.getChildren()) {
                                JobDetail job = jobSnap.getValue(JobDetail.class);

                                if (job != null && job.getJobType() != null &&
                                        job.getJobType().toLowerCase().contains(query.toLowerCase())) {

                                    job.setOwnerPhone(ownerPhone);
                                    job.setJobId(jobSnap.getKey());
                                    results.add(job);
                                }
                            }
                        }

                        if (results.isEmpty()) {
                            Toast.makeText(MainActivity.this,
                                    getString(R.string.toast_no_jobs_found, query),
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            renderNearby(results);
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError databaseError) {
                        Toast.makeText(MainActivity.this, getString(R.string.toast_search_failed), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void renderNearby(List<JobDetail> jobs) {

        jobsContainer.removeAllViews();

        if (jobs == null || jobs.isEmpty()) {
            showNoJobsMessage("No nearby jobs found");
            return;
        }

        LinearLayout layout = new LinearLayout(MainActivity.this);
        layout.setOrientation(LinearLayout.VERTICAL);

        for (JobDetail job : jobs) {

            LinearLayout card = new LinearLayout(MainActivity.this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_card);

            int margin = (int) (8 * getResources().getDisplayMetrics().density);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT);

            params.setMargins(margin, margin, margin, margin);

            card.setLayoutParams(params);
            card.setPadding(margin * 2, margin * 2, margin * 2, margin * 2);
            card.setElevation(4);

            TextView jobType = new TextView(MainActivity.this);
            jobType.setText(job.getJobType());
            jobType.setTextSize(18);

            TextView area = new TextView(MainActivity.this);
            area.setText(job.getArea());

            card.addView(jobType);
            card.addView(area);

            card.setOnClickListener(v -> {
                Intent i = new Intent(MainActivity.this, JobViewActivity.class);

                i.putExtra("name", job.getName());
                i.putExtra("ownerPhone", job.getOwnerPhone());
                i.putExtra("jobType", job.getJobType());
                i.putExtra("area", job.getArea());
                i.putExtra("experience", job.getExperience());

                String image = null;
                if (job.getImages() != null && !job.getImages().isEmpty()) {
                    image = job.getImages().get(job.getImages().size() - 1);
                }

                i.putExtra("image", image);
                i.putExtra("jobId", job.getJobId());

                startActivity(i);
            });

            layout.addView(card);
        }

        jobsContainer.addView(layout);
    }

    private void showNoJobsMessage(String msg) {
        jobsContainer.removeAllViews();
        TextView noJobs = new TextView(this);
        noJobs.setText(msg);
        noJobs.setPadding(32, 32, 32, 32);
        jobsContainer.addView(noJobs);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQ_LOCATION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                requestAndLoadNearby();
            } else {
                Toast.makeText(this, getString(R.string.toast_location_permission_required), Toast.LENGTH_SHORT).show();
            }
        }
    }
}
