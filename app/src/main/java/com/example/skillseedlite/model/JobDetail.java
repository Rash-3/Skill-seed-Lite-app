package com.example.skillseedlite.model;

import java.util.List;

public class JobDetail {

    private String jobId;               // ✔ Added
    private String ownerPhone;          // ✔ Added

    private String name;
    private String phone;
    private String address;
    private String area;
    private String hours;
    private String experience;
    private String jobType;
    private List<String> images;
    private List<String> descriptions;
    private long timestamp;
    private boolean isCompleted;
    private boolean isRated;
    private float rating;
    private String completedBy;
    private String acceptedApplicantPhone;
    private String acceptedApplicantName;
    private String postedByPhone;

    public JobDetail() {}

    public JobDetail(String name, String phone, String address, String area, String hours,
                     String experience, String jobType, List<String> images,
                     List<String> descriptions, long timestamp) {
        this.name = name;
        this.phone = phone;
        this.address = address;
        this.area = area;
        this.hours = hours;
        this.experience = experience;
        this.jobType = jobType;
        this.images = images;
        this.descriptions = descriptions;
        this.timestamp = timestamp;
    }

    // ------- Added Methods -------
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
    // ------------------------------

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }

    public String getHours() { return hours; }
    public void setHours(String hours) { this.hours = hours; }

    public String getExperience() { return experience; }
    public void setExperience(String experience) { this.experience = experience; }

    public String getJobType() { return jobType; }
    public void setJobType(String jobType) { this.jobType = jobType; }

    public List<String> getImages() { return images; }
    public void setImages(List<String> images) { this.images = images; }

    public List<String> getDescriptions() { return descriptions; }
    public void setDescriptions(List<String> descriptions) { this.descriptions = descriptions; }

    public String getDescription() {
        if (descriptions != null && !descriptions.isEmpty()) {
            return descriptions.get(descriptions.size() - 1);
        }
        return "";
    }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }

    public boolean isRated() { return isRated; }
    public void setRated(boolean rated) { isRated = rated; }

    public float getRating() { return rating; }
    public void setRating(float rating) { this.rating = rating; }

    public String getCompletedBy() { return completedBy; }
    public void setCompletedBy(String completedBy) { this.completedBy = completedBy; }

    public String getAcceptedApplicantPhone() { return acceptedApplicantPhone; }
    public void setAcceptedApplicantPhone(String acceptedApplicantPhone) { this.acceptedApplicantPhone = acceptedApplicantPhone; }

    public String getAcceptedApplicantName() { return acceptedApplicantName; }
    public void setAcceptedApplicantName(String acceptedApplicantName) { this.acceptedApplicantName = acceptedApplicantName; }

    public String getPostedByPhone() { return postedByPhone; }
    public void setPostedByPhone(String postedByPhone) { this.postedByPhone = postedByPhone; }
}
