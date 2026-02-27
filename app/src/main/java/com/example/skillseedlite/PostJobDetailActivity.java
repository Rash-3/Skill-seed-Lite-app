package com.example.skillseedlite;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.example.skillseedlite.repository.FirebaseJobRepository;
import com.example.skillseedlite.repository.FirebaseStorageRepository;
import com.example.skillseedlite.model.JobDetail;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PostJobDetailActivity extends AppCompatActivity {

    private static final String TAG = "PostJobDetailActivity";

    private EditText etName, etPhone, etAddress, etArea, etWorkingHours;
    private ImageButton btnVoiceName, btnVoicePhone, btnVoiceAddress, btnVoiceWorkingHours;
    private Button btnGetLocation, btnAddWorkSample, btnSave;
    private Spinner spinnerExperience;
    private LinearLayout layoutWorkSamples;
    private ImageView currentImageView;

    private FusedLocationProviderClient fusedLocationClient;

    private static final int REQUEST_CODE_VOICE = 100;
    private static final int REQUEST_IMAGE_CAPTURE = 300;
    private static final int REQUEST_IMAGE_PICK = 301;
    private static final int PERMISSION_REQUEST_CODE = 200;
    private static final int REQUEST_READ_MEDIA_PERMISSION = 401;

    private String currentLanguage = "en"; // default
    private Uri photoUri;

    // We store original URIs (content:// or FileProvider content://). These strings are what will be saved in DB.
    private final List<String> uploadedImageUris = new ArrayList<>();
    private final List<String> workDescriptions = new ArrayList<>();
    private String jobType;
    private boolean galleryPermissionPending = false;
    private final FirebaseStorageRepository storageRepo = new FirebaseStorageRepository(); // kept if you later want uploads

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_post_job_detail);

        SharedPreferences prefs = getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
        currentLanguage = prefs.getString("language", "en");

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Read selected job type from intent
        Intent in = getIntent();
        jobType = in != null ? in.getStringExtra("JOB_TYPE") : null;

        etName = findViewById(R.id.etName);
        etPhone = findViewById(R.id.etPhone);
        etAddress = findViewById(R.id.etAddress);
        etArea = findViewById(R.id.etArea);
        etWorkingHours = findViewById(R.id.etWorkingHours);

        btnVoiceName = findViewById(R.id.btnVoiceName);
        btnVoicePhone = findViewById(R.id.btnVoicePhone);
        btnVoiceAddress = findViewById(R.id.btnVoiceAddress);
        btnVoiceWorkingHours = findViewById(R.id.btnVoiceWorkingHours);

        btnGetLocation = findViewById(R.id.btnGetLocation);
        btnAddWorkSample = findViewById(R.id.btnAddWorkSample);
        btnSave = findViewById(R.id.btnSave);
        spinnerExperience = findViewById(R.id.spinnerExperience);
        layoutWorkSamples = findViewById(R.id.layoutWorkSamples);

        // Spinner localization
        String[] experience = currentLanguage.equals("ta")
                ? new String[]{"1 ஆண்டு", "2 ஆண்டுகள்", "3 ஆண்டுகள்", "4 ஆண்டுகள்", "5+ ஆண்டுகள்"}
                : new String[]{"1 year", "2 years", "3 years", "4 years", "5+ years"};

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, experience);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerExperience.setAdapter(adapter);

        // Voice buttons
        btnVoiceName.setOnClickListener(v -> startVoiceInput(etName));
        btnVoicePhone.setOnClickListener(v -> startVoiceInput(etPhone));
        btnVoiceAddress.setOnClickListener(v -> startVoiceInput(etAddress));
        btnVoiceWorkingHours.setOnClickListener(v -> startVoiceInput(etWorkingHours));

        btnGetLocation.setOnClickListener(v -> checkAndFetchLocation());
        btnAddWorkSample.setOnClickListener(v -> addWorkSample());
        btnSave.setOnClickListener(v -> saveJobDetails());

        // Default sample
        ImageView firstSample = findViewById(R.id.ivWorkSample1);
        if (firstSample != null) {
            firstSample.setOnClickListener(v -> {
                currentImageView = firstSample;
                showImageChooserDialog();
            });
        }
    }

    /** ---------------- VOICE INPUT ---------------- **/
    private void startVoiceInput(EditText target) {
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            String lang = currentLanguage.equals("ta") ? "ta-IN" : "en-IN";
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT,
                    currentLanguage.equals("ta") ? "பேசவும்..." : "Speak now");
            startActivityForResult(intent, REQUEST_CODE_VOICE + target.getId());
        } catch (Exception e) {
            Toast.makeText(this,
                    currentLanguage.equals("ta") ? "குரல் உள்ளீடு இயலவில்லை" : "Voice input not supported",
                    Toast.LENGTH_SHORT).show();
        }
    }

    /** ---------------- LOCATION ---------------- **/
    private void checkAndFetchLocation() {
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        boolean gpsEnabled = lm.isProviderEnabled(LocationManager.GPS_PROVIDER);

        if (!gpsEnabled) {
            new AlertDialog.Builder(this)
                    .setTitle(currentLanguage.equals("ta") ? "இருப்பிடம் தேவையாகும்" : "Location Required")
                    .setMessage(currentLanguage.equals("ta")
                            ? "உங்கள் இருப்பிடத்தைப் பெற GPS ஐ இயக்கவும்"
                            : "Please enable GPS to fetch your location")
                    .setPositiveButton(currentLanguage.equals("ta") ? "அமைப்புகள்" : "Settings",
                            (d, w) -> startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)))
                    .setNegativeButton(currentLanguage.equals("ta") ? "ரத்து செய்" : "Cancel", null)
                    .show();
        } else {
            fetchLocation();
        }
    }

    private void fetchLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, PERMISSION_REQUEST_CODE);
            return;
        }

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                updateAddressFromLocation(location);
            } else {
                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                        .addOnSuccessListener(this::updateAddressFromLocation);
            }
        });
    }

    private void updateAddressFromLocation(Location location) {
        if (location == null) return;
        new Thread(() -> {
            String addressLine = null;
            String area = null;
            try {
                Locale locale = new Locale(currentLanguage.equals("ta") ? "ta" : "en", "IN");
                Geocoder geocoder = new Geocoder(PostJobDetailActivity.this, locale);
                List<Address> list = geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1);
                if (list != null && !list.isEmpty()) {
                    Address a = list.get(0);
                    addressLine = a.getAddressLine(0);
                    area = a.getSubLocality() != null ? a.getSubLocality() : a.getLocality();
                }
            } catch (IOException ignored) {
            }
            final String finalAddress = addressLine;
            final String finalArea = area;
            runOnUiThread(() -> {
                if (finalAddress != null) etAddress.setText(finalAddress);
                if (finalArea != null) etArea.setText(finalArea);
                if (finalAddress == null && finalArea == null) {
                    Toast.makeText(PostJobDetailActivity.this,
                            currentLanguage.equals("ta") ? "இருப்பிடம் பெற முடியவில்லை" : "Unable to fetch address",
                            Toast.LENGTH_SHORT).show();
                }
            });
        }).start();
    }

    /** ---------------- CAMERA / GALLERY ---------------- **/
    private void showImageChooserDialog() {
        String[] options = {
                currentLanguage.equals("ta") ? "புகைப்படம் எடுக்கவும்" : "Take Photo",
                currentLanguage.equals("ta") ? "கேலரியிலிருந்து தேர்ந்தெடுக்கவும்" : "Choose from Gallery"
        };
        new AlertDialog.Builder(this)
                .setTitle(currentLanguage.equals("ta") ? "வேலை மாதிரியைச் சேர்க்கவும்" : "Add Work Sample")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) checkCameraPermissions();
                    else ensureGalleryPermissionAndPick();
                }).show();
    }

    private void checkCameraPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, PERMISSION_REQUEST_CODE);
        } else openCamera();
    }

    private void openCamera() {
        try {
            File photoFile = File.createTempFile("IMG_", ".jpg", getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES));
            photoUri = FileProvider.getUriForFile(this, getPackageName() + ".provider", photoFile);

            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

            if (intent.resolveActivity(getPackageManager()) != null) {
                startActivityForResult(intent, REQUEST_IMAGE_CAPTURE);
            } else {
                Toast.makeText(this,
                        currentLanguage.equals("ta") ? "கேமரா கிடைக்கவில்லை" : "No camera app found",
                        Toast.LENGTH_SHORT).show();
            }
        } catch (IOException e) {
            Toast.makeText(this,
                    currentLanguage.equals("ta") ? "புகைப்படம் எடுக்க இயலவில்லை" : "Failed to open camera",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void openGallery() {
        Intent pick = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(pick, REQUEST_IMAGE_PICK);
    }

    private void ensureGalleryPermissionAndPick() {
        if (hasGalleryPermission()) {
            openGallery();
            return;
        }
        galleryPermissionPending = true;
        String permission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? Manifest.permission.READ_MEDIA_IMAGES
                : Manifest.permission.READ_EXTERNAL_STORAGE;
        ActivityCompat.requestPermissions(this, new String[]{permission}, REQUEST_READ_MEDIA_PERMISSION);
    }

    private boolean hasGalleryPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** ---------------- ADD WORK SAMPLE ---------------- **/
    private void addWorkSample() {
        LinearLayout sampleLayout = new LinearLayout(this);
        sampleLayout.setOrientation(LinearLayout.VERTICAL);
        sampleLayout.setPadding(0, 12, 0, 12);

        ImageView img = new ImageView(this);
        img.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 400));
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        img.setImageResource(R.drawable.ic_launcher_background);
        img.setOnClickListener(v -> {
            currentImageView = img;
            showImageChooserDialog();
        });
        sampleLayout.addView(img);

        EditText desc = new EditText(this);
        desc.setHint(currentLanguage.equals("ta") ? "வேலை விவரம்" : "Work Description");
        sampleLayout.addView(desc);

        layoutWorkSamples.addView(sampleLayout);
    }

    /** ---------------- RESULT HANDLING ---------------- **/
    @Override
    protected void onActivityResult(int req, int res, @Nullable Intent data) {
        super.onActivityResult(req, res, data);
        if (res == RESULT_OK) {
            if (req >= REQUEST_CODE_VOICE && data != null && data.hasExtra(RecognizerIntent.EXTRA_RESULTS)) {
                List<String> result = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (result != null && !result.isEmpty()) {
                    int targetId = req - REQUEST_CODE_VOICE;
                    EditText target = findViewById(targetId);
                    if (target != null) target.setText(result.get(0));
                }
            } else if (req == REQUEST_IMAGE_CAPTURE && currentImageView != null && photoUri != null) {
                queueImageForUpload(photoUri);
            } else if (req == REQUEST_IMAGE_PICK && data != null && currentImageView != null) {
                Uri selected = data.getData();
                if (selected != null) queueImageForUpload(selected);
            }
        }
    }

    /** ---------------- SAVE DETAILS ---------------- **/
    private void saveJobDetails() {
        SharedPreferences prefs = getSharedPreferences("JobDetails", MODE_PRIVATE);
        SharedPreferences.Editor e = prefs.edit();
        e.putString("name", etName.getText().toString());
        e.putString("phone", etPhone.getText().toString());
        e.putString("address", etAddress.getText().toString());
        e.putString("area", etArea.getText().toString());
        e.putString("hours", etWorkingHours.getText().toString());
        e.putString("experience", spinnerExperience.getSelectedItem().toString());
        e.putString("jobType", jobType);

        workDescriptions.clear();
        for (int i = 0; i < layoutWorkSamples.getChildCount(); i++) {
            LinearLayout child = (LinearLayout) layoutWorkSamples.getChildAt(i);
            if (child.getChildCount() == 2 && child.getChildAt(1) instanceof EditText) {
                workDescriptions.add(((EditText) child.getChildAt(1)).getText().toString());
            }
        }

        e.putString("images", String.join(",", uploadedImageUris));
        e.putString("descriptions", String.join("||", workDescriptions));
        e.apply();

        // No pending uploads because we save original URIs directly
        JobDetail job = new JobDetail(
                etName.getText().toString(),
                etPhone.getText().toString(),
                etAddress.getText().toString(),
                etArea.getText().toString(),
                etWorkingHours.getText().toString(),
                spinnerExperience.getSelectedItem().toString(),
                jobType,
                new ArrayList<>(uploadedImageUris),
                new ArrayList<>(workDescriptions),
                System.currentTimeMillis()
        );
        new FirebaseJobRepository().saveJob(job, success -> { /* no-op to preserve existing flow */ });

        Toast.makeText(this,
                currentLanguage.equals("ta")
                        ? "விவரங்கள் வெற்றிகரமாக சேமிக்கப்பட்டது!"
                        : "Details saved successfully!",
                Toast.LENGTH_LONG).show();

        Intent intent = new Intent(PostJobDetailActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * IMPORTANT:
     * We no longer copy the selected image into internal app files (which produced file:/// URIs).
     * We keep the original selected URI (content:// or FileProvider content://) and save it as-is.
     */
    private void queueImageForUpload(Uri uri) {
        if (currentImageView == null || uri == null) return;

        // Preview the image immediately
        currentImageView.setImageURI(uri);

        // Save the original URI string (content:// or FileProvider content://)
        uploadedImageUris.add(uri.toString());

        // If you still want to attempt an upload in the background (optional),
        // you can call storageRepo.uploadImage(...) here — but do NOT overwrite the saved content:// string.
        //
        // Example (commented intentionally):
        // storageRepo.uploadImage(this, uri, etPhone.getText().toString().trim(), (success, downloadUrl) -> {
        //     // ignore downloadUrl for saving; keep content:// in uploadedImageUris
        // });
    }

    /** ---------------- PERMISSION RESULT ---------------- **/
    @Override
    public void onRequestPermissionsResult(int req, @NonNull String[] p, @NonNull int[] g) {
        super.onRequestPermissionsResult(req, p, g);
        if (req == PERMISSION_REQUEST_CODE) {
            boolean granted = true;
            for (int r : g) if (r != PackageManager.PERMISSION_GRANTED) granted = false;
            if (granted) openCamera();
            else Toast.makeText(this,
                    currentLanguage.equals("ta") ? "அனுமதிகள் தேவை" : "Permissions required",
                    Toast.LENGTH_SHORT).show();
        } else if (req == REQUEST_READ_MEDIA_PERMISSION) {
            galleryPermissionPending = false;
            boolean granted = true;
            for (int r : g) if (r != PackageManager.PERMISSION_GRANTED) granted = false;
            if (granted) {
                openGallery();
            } else {
                Toast.makeText(this,
                        currentLanguage.equals("ta") ? "கேலரியை அணுக அனுமதி தேவை" : "Gallery access required",
                        Toast.LENGTH_SHORT).show();
            }
        }
    }
}
