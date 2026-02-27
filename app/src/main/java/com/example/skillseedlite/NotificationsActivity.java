package com.example.skillseedlite;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.annotation.NonNull;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Locale;

public class NotificationsActivity extends AppCompatActivity {

    private LinearLayout notificationsContainer;
    private String currentPhone;
    private DatabaseReference notificationsRef;
    private ValueEventListener notificationsListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String lang = getSharedPreferences("AppPrefs", MODE_PRIVATE)
                .getString("language", "en");
        LocaleHelper.setLocale(this, lang);

        setContentView(R.layout.activity_notifications);
        setTitle(getString(R.string.notifications_page_title));

        notificationsContainer = findViewById(R.id.notifications_container);

        currentPhone = sanitizeKey(
                getSharedPreferences("AppPrefs", MODE_PRIVATE)
                        .getString("currentPhone", null)
        );

        if (currentPhone == null || currentPhone.isEmpty()) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadNotifications();
    }

    private void loadNotifications() {
        if (notificationsRef != null && notificationsListener != null) {
            notificationsRef.removeEventListener(notificationsListener);
        }

        notificationsRef = FirebaseDatabase.getInstance()
                .getReference("notifications")
                .child(currentPhone);

        notificationsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                notificationsContainer.removeAllViews();

                if (!dataSnapshot.exists()) {
                    showNoNotificationsMessage();
                    return;
                }

                for (DataSnapshot notifSnap : dataSnapshot.getChildren()) {
                    String message = notifSnap.child("message").getValue(String.class);
                    Long timestamp = notifSnap.child("timestamp").getValue(Long.class);

                    addNotificationView(
                            message != null ? message : "",
                            timestamp != null ? timestamp : System.currentTimeMillis(),
                            notifSnap
                    );
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(NotificationsActivity.this,
                        "Failed: " + error.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        };

        notificationsRef.addValueEventListener(notificationsListener);
    }

    private void showNoNotificationsMessage() {
        TextView tv = new TextView(this);
        tv.setText("No notifications");
        tv.setTextSize(16);
        tv.setPadding(0, 50, 0, 0);
        tv.setGravity(android.view.Gravity.CENTER);
        notificationsContainer.addView(tv);
    }

    private void addNotificationView(String message, long timestamp, DataSnapshot notifSnap) {

        LinearLayout notificationLayout = new LinearLayout(this);
        notificationLayout.setOrientation(LinearLayout.VERTICAL);
        notificationLayout.setPadding(32, 16, 32, 16);
        notificationLayout.setBackgroundResource(R.drawable.bg_card);

        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        layoutParams.setMargins(16, 16, 16, 16);
        notificationLayout.setLayoutParams(layoutParams);

        TextView tvMessage = new TextView(this);
        tvMessage.setText(message);
        tvMessage.setTextSize(16);

        TextView tvTime = new TextView(this);
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy hh:mm a", Locale.getDefault());
        tvTime.setText(sdf.format(new java.util.Date(timestamp)));
        tvTime.setTextSize(12);
        tvTime.setTextColor(getResources().getColor(android.R.color.darker_gray));

        notificationLayout.addView(tvMessage);
        notificationLayout.addView(tvTime);

        // Read type
        String type = notifSnap.child("type").getValue(String.class);
        if (type == null) type = "";

        LinearLayout buttonLayout = new LinearLayout(this);
        buttonLayout.setOrientation(LinearLayout.HORIZONTAL);
        buttonLayout.setGravity(android.view.Gravity.END);

        // ⭐ IF type = RATING_REQUEST OR WORKER_RATE_POSTER → Show Rate Now
        if (type.equals("RATING_REQUEST") || type.equals("WORKER_RATE_POSTER")) {

            String workerPhone = notifSnap.child("workerPhone").getValue(String.class);
            String jobId = notifSnap.child("jobId").getValue(String.class);

            if (workerPhone != null && jobId != null) {
                Button rateButton = new Button(this);
                rateButton.setText("Rate Now");
                rateButton.setBackgroundResource(R.drawable.button_background);
                rateButton.setTextColor(getResources().getColor(android.R.color.white));

                rateButton.setOnClickListener(v -> {
                    Intent intent = new Intent(NotificationsActivity.this, RatingActivity.class);
                    intent.putExtra("workerPhone", workerPhone);
                    intent.putExtra("jobId", jobId);
                    intent.putExtra("ownerPhone", currentPhone);
                    startActivity(intent);

                    notifSnap.getRef().removeValue();
                });

                buttonLayout.addView(rateButton);
            }

        } else {
            // ⭐ Else → Normal notification → Show Delete button
            Button deleteButton = new Button(this);
            deleteButton.setText("DELETE");
            deleteButton.setBackgroundResource(R.drawable.button_background);
            deleteButton.setTextColor(getResources().getColor(android.R.color.white));

            deleteButton.setOnClickListener(v -> {
                notifSnap.getRef().removeValue();
                notificationsContainer.removeView(notificationLayout);
            });

            buttonLayout.addView(deleteButton);
        }

        notificationLayout.addView(buttonLayout);
        notificationsContainer.addView(notificationLayout);
    }

    private String sanitizeKey(String rawKey) {
        if (rawKey == null) return "";
        return rawKey.replaceAll("[.#$\\[\\]]", "_");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (notificationsRef != null && notificationsListener != null) {
            notificationsRef.removeEventListener(notificationsListener);
        }
    }
}
