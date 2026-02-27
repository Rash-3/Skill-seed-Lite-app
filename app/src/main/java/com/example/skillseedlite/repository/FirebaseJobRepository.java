package com.example.skillseedlite.repository;

import androidx.annotation.NonNull;

import com.example.skillseedlite.model.JobDetail;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class FirebaseJobRepository {

    public interface SimpleCallback {
        void onResult(boolean success);
    }

    private final DatabaseReference jobsRef;

    public FirebaseJobRepository() {
        this.jobsRef = FirebaseDatabase.getInstance().getReference("jobs");
    }

    public void saveJob(@NonNull JobDetail job, SimpleCallback callback) {

        DatabaseReference ref =
                (job.getPhone() != null && !job.getPhone().isEmpty())
                        ? jobsRef.child(job.getPhone()).push()
                        : jobsRef.push();

        ref.setValue(job).addOnCompleteListener(task -> {
            if (callback != null) callback.onResult(task.isSuccessful());
        });
    }
}
