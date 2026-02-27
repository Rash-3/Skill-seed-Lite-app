package com.example.skillseedlite.model;

import java.util.HashMap;
import java.util.Map;

public class WorkModel {

    private String workId;
    private String imagePath;
    private String jobType;
    private String description;
    private String userId;
    private long timestamp;

    // Likes: userId → true
    private Map<String, Boolean> likes = new HashMap<>();

    // Comments: commentId → Comment object
    private Map<String, Comment> comments = new HashMap<>();

    public WorkModel() {
        this.timestamp = System.currentTimeMillis();
    }

    // Constructor used in ProfileActivity
    public WorkModel(String imagePath, String jobType, String description) {
        this.workId = null;
        this.imagePath = imagePath;
        this.jobType = jobType;
        this.description = description;
        this.userId = null;
        this.timestamp = System.currentTimeMillis();
    }

    // -----------------------------------
    // Getters / Setters
    // -----------------------------------

    public String getWorkId() {
        return workId;
    }

    public void setWorkId(String workId) {
        this.workId = workId;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getJobType() {
        return jobType;
    }

    public void setJobType(String jobType) {
        this.jobType = jobType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public long getTimestamp() {
        return timestamp;
    }

    // -----------------------------------
    // Likes
    // -----------------------------------

    public Map<String, Boolean> getLikes() {
        return likes != null ? likes : new HashMap<>();
    }

    public int getLikeCount() {
        return likes != null ? likes.size() : 0;
    }

    public boolean isLikedByUser(String userId) {
        return likes != null && likes.containsKey(userId);
    }

    // -----------------------------------
    // Comments (Map!!)
    // -----------------------------------

    public Map<String, Comment> getComments() {
        return comments != null ? comments : new HashMap<>();
    }

    public void setComments(Map<String, Comment> comments) {
        this.comments = comments != null ? comments : new HashMap<>();
    }

    public void addComment(Comment c) {
        if (comments == null) comments = new HashMap<>();
        comments.put(c.commentId, c);
    }

    // -----------------------------------
    // Comment model
    // -----------------------------------

    public static class Comment {

        public String commentId;
        public String userId;
        public String userName;
        public String userProfileImage;
        public String text;
        public long timestamp;

        public Comment() {}

        public Comment(
                String commentId,
                String userId,
                String userName,
                String userProfileImage,
                String text
        ) {
            this.commentId = commentId;
            this.userId = userId;
            this.userName = userName;
            this.userProfileImage = userProfileImage;
            this.text = text;
            this.timestamp = System.currentTimeMillis();
        }

        // 🔥 REQUIRED GETTERS (Fixes your crash)
        public String getCommentId() { return commentId; }
        public String getUserId() { return userId; }
        public String getUserName() { return userName; }
        public String getUserProfileImage() { return userProfileImage; }
        public String getText() { return text; }
        public long getTimestamp() { return timestamp; }
    }
}
