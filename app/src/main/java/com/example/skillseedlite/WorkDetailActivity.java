package com.example.skillseedlite;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;  // ✅ REQUIRED
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.example.skillseedlite.model.WorkModel;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;


public class WorkDetailActivity extends AppCompatActivity {

    public static final String EXTRA_WORK_ID     = "work_id";
    public static final String EXTRA_IMAGE_URL   = "image_url";
    public static final String EXTRA_DESCRIPTION = "description";
    public static final String EXTRA_JOB_TYPE    = "job_type";
    public static final String EXTRA_OWNER_PHONE = "ownerPhone"; // expected key when launching

    private ImageView ivWorkImage, btnLike, btnComment, btnSendComment, btnBack;
    private TextView tvDescription, tvLikesCount, tvJobType, tvCommentsCount;
    private EditText etComment;
    private LinearLayout commentSection;
    private RecyclerView rvComments;

    private String workId;
    private String ownerPhone;
    private String currentUsername;

    private DatabaseReference workRef;
    private DatabaseReference commentsRef;

    private boolean isLiked = false;
    private int likeCount = 0;

    private ValueEventListener workListener;
    private ValueEventListener commentsListener;

    private final List<WorkModel.Comment> commentsList = new ArrayList<>();
    private CommentsAdapter commentsAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_work_detail);

        // Read logged-in user identifiers
        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        currentUsername = prefs.getString("currentUsername", "");
        if (TextUtils.isEmpty(currentUsername)) {
            currentUsername = prefs.getString("currentPhone", "");
        }

        initializeViews();

        // Get extras (ownerPhone is required for correct Firebase path)
        workId = getIntent().getStringExtra(EXTRA_WORK_ID);
        ownerPhone = getIntent().getStringExtra(EXTRA_OWNER_PHONE);

        // fallback: if ownerPhone was not passed, try current phone
        if (TextUtils.isEmpty(ownerPhone)) {
            ownerPhone = prefs.getString("currentPhone", "");
        }

        if (TextUtils.isEmpty(workId) || TextUtils.isEmpty(ownerPhone)) {
            showErrorAndFinish("Missing work identifiers.");
            return;
        }

        // Build correct Firebase ref: jobs/{ownerPhone}/{workId}
        String firebasePath = "jobs/" + ownerPhone + "/" + workId;
        workRef = FirebaseDatabase.getInstance().getReference(firebasePath);
        commentsRef = workRef.child("comments");

        // Load basic UI info passed in intent (optional)
        loadInitialUI();

        setupCommentsRecyclerView();
        loadWorkDetails();
        loadComments();

        btnBack.setOnClickListener(v -> finish());
        btnLike.setOnClickListener(v -> toggleLike());
        btnComment.setOnClickListener(v -> toggleCommentSection());
        btnSendComment.setOnClickListener(v -> sendComment());
    }

    private void initializeViews() {
        ivWorkImage = findViewById(R.id.ivWorkImage);
        btnLike = findViewById(R.id.btnLike);
        btnComment = findViewById(R.id.btnComment);
        btnBack = findViewById(R.id.btnBack);
        tvDescription = findViewById(R.id.tvDescription);
        tvLikesCount = findViewById(R.id.tvLikesCount);
        tvJobType = findViewById(R.id.tvJobType);
        tvCommentsCount = findViewById(R.id.tvCommentsCount);
        etComment = findViewById(R.id.etComment);
        btnSendComment = findViewById(R.id.btnSendComment);
        commentSection = findViewById(R.id.commentSection);
        rvComments = findViewById(R.id.rvComments);
    }

    private void loadInitialUI() {
        String imageUrl = getIntent().getStringExtra(EXTRA_IMAGE_URL);
        String description = getIntent().getStringExtra(EXTRA_DESCRIPTION);
        String jobType = getIntent().getStringExtra(EXTRA_JOB_TYPE);

        // Let Glide handle content:// URIs and remote URLs
        Glide.with(this)
                .load(TextUtils.isEmpty(imageUrl) ? R.drawable.sample_work : Uri.parse(imageUrl))
                .apply(new RequestOptions().centerCrop().placeholder(R.drawable.sample_work))
                .into(ivWorkImage);

        tvDescription.setText(description != null ? description : getString(R.string.no_description));

        if (!TextUtils.isEmpty(jobType)) {
            tvJobType.setText(jobType);
            tvJobType.setVisibility(View.VISIBLE);
        } else {
            tvJobType.setVisibility(View.GONE);
        }
    }

    // ---------------------------
    // Work / Likes
    // ---------------------------
    private void loadWorkDetails() {
        workListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                WorkModel work = snapshot.getValue(WorkModel.class);
                if (work == null) {
                    // Work removed; inform user and close after short delay
                    showErrorAndFinish("This work is no longer available.");
                    return;
                }

                // Use safe accessors from WorkModel
                likeCount = work.getLikeCount();
                isLiked = work.isLikedByUser(currentUsername);

                tvLikesCount.setText(String.valueOf(Math.max(0, likeCount)));
                btnLike.setImageResource(isLiked ? R.drawable.ic_like_filled : R.drawable.ic_like_outline);
            }

            @Override
            public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {
                // Ignore silently or show a brief message
            }
        };

        workRef.addValueEventListener(workListener);
    }

    private void toggleLike() {
        if (TextUtils.isEmpty(currentUsername)) {
            showError("Login required to like");
            return;
        }
        DatabaseReference likeRef = workRef.child("likes").child(currentUsername);

        if (isLiked) {
            likeRef.removeValue();
        } else {
            likeRef.setValue(true);
        }
        // UI will update when the value event fires
    }

    // ---------------------------
    // Comments
    // ---------------------------
    private void setupCommentsRecyclerView() {
        commentsAdapter = new CommentsAdapter(commentsList);
        rvComments.setLayoutManager(new LinearLayoutManager(this));
        rvComments.setAdapter(commentsAdapter);
    }

    private void loadComments() {
        commentsListener = commentsRef.orderByChild("timestamp")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        commentsList.clear();
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            WorkModel.Comment c = snap.getValue(WorkModel.Comment.class);
                            if (c != null) commentsList.add(c);
                        }
                        tvCommentsCount.setText(String.valueOf(commentsList.size()));
                        commentsAdapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {
                        // ignore or show toast/snackbar
                    }
                });
    }

    private void toggleCommentSection() {
        if (commentSection.getVisibility() == View.VISIBLE) {
            commentSection.setVisibility(View.GONE);
            // hide keyboard
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(etComment.getWindowToken(), 0);
        } else {
            commentSection.setVisibility(View.VISIBLE);
            etComment.requestFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(etComment, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    private void sendComment() {
        String text = etComment.getText().toString().trim();
        if (TextUtils.isEmpty(text)) {
            showError("Enter a comment");
            return;
        }
        if (TextUtils.isEmpty(currentUsername)) {
            showError("Login required to comment");
            return;
        }

        String commentId = commentsRef.push().getKey();
        if (commentId == null) {
            showError("Unable to post comment");
            return;
        }

        long ts = System.currentTimeMillis(); // 🔥 REQUIRED

        // Save main comment fields
        WorkModel.Comment comment = new WorkModel.Comment(
                commentId,
                currentUsername,
                currentUsername, // display name fallback
                null,
                text
        );

        // Upload comment + timestamp (separately)
        commentsRef.child(commentId).setValue(comment)
                .addOnSuccessListener(aVoid -> {
                    commentsRef.child(commentId).child("timestamp").setValue(ts); // 🔥 Add timestamp

                    etComment.setText("");

                    // hide keyboard
                    InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) imm.hideSoftInputFromWindow(etComment.getWindowToken(), 0);
                })
                .addOnFailureListener(e -> showError("Failed to post comment"));
    }


    // ---------------------------
    // UI helpers
    // ---------------------------
    private void showError(String msg) {
        Snackbar.make(findViewById(android.R.id.content), msg, Snackbar.LENGTH_SHORT).show();
    }

    private void showErrorAndFinish(String msg) {
        showError(msg);
        findViewById(android.R.id.content).postDelayed(this::finish, 900);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (workListener != null) workRef.removeEventListener(workListener);
            if (commentsListener != null) commentsRef.removeEventListener(commentsListener);
        } catch (Exception ignored) {}
    }

    // ---------------------------
    // Comments adapter
    // ---------------------------
    private static class CommentsAdapter extends RecyclerView.Adapter<CommentsAdapter.Holder> {

        private final List<WorkModel.Comment> list;

        CommentsAdapter(List<WorkModel.Comment> list) {
            this.list = list;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_comment, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            WorkModel.Comment c = list.get(position);
            holder.tvUser.setText(c.getUserName() != null ? c.getUserName() : "");
            holder.tvComment.setText(c.getText() != null ? c.getText() : "");
            holder.ivUser.setImageResource(R.drawable.ic_profile_placeholder);
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class Holder extends RecyclerView.ViewHolder {
            final ImageView ivUser;
            final TextView tvUser;
            final TextView tvComment;

            Holder(@NonNull View itemView) {
                super(itemView);
                ivUser = itemView.findViewById(R.id.ivUser);
                tvUser = itemView.findViewById(R.id.tvUserName);
                tvComment = itemView.findViewById(R.id.tvCommentText);
            }
        }
    }
}
