package com.example.skillseedlite.model;

public class Notification {
    private String message;
    private long timestamp;
    private String type; // "NEW_APPLICATION", "APPLICATION_ACCEPTED", "RATING_REQUEST"
    private String workerPhone; // For rating requests
    private String jobId; // For rating requests
    private String ownerPhone; // Owner's phone number for job reference

    public Notification() {
        // Default constructor required for Firebase
    }

    public Notification(String message, long timestamp, String type, String workerPhone, String jobId) {
        this.message = message;
        this.timestamp = timestamp;
        this.type = type;
        this.workerPhone = workerPhone;
        this.jobId = jobId;
    }
    
    // New constructor with ownerPhone
    public Notification(String message, long timestamp, String type, 
                       String workerPhone, String jobId, String ownerPhone) {
        this.message = message;
        this.timestamp = timestamp;
        this.type = type;
        this.workerPhone = workerPhone;
        this.jobId = jobId;
        this.ownerPhone = ownerPhone;
    }

    // Getters and setters
    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getWorkerPhone() {
        return workerPhone;
    }

    public void setWorkerPhone(String workerPhone) {
        this.workerPhone = workerPhone;
    }

    public String getJobId() {
        return jobId;
    }

    public void setJobId(String jobId) {
        this.jobId = jobId;
    }
    
    public String getOwnerPhone() {
        return ownerPhone;
    }
    
    public void setOwnerPhone(String ownerPhone) {
        this.ownerPhone = ownerPhone;
    }
}
