package com.example.skillseedlite.repository;

import androidx.annotation.NonNull;

import com.example.skillseedlite.model.User;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class FirebaseUserRepository {

    public interface SimpleCallback {
        void onResult(boolean success);
    }

    public interface LoginCallback {
        void onResult(boolean success, String phone);
    }

    private final DatabaseReference usersRef;

    public FirebaseUserRepository() {
        this.usersRef = FirebaseDatabase.getInstance().getReference("users");
    }

    // ------------------ REGISTER USER ------------------
    public void addUser(String username, String password,
                        String gender, String address,
                        String phone, SimpleCallback callback) {

        if (phone == null || phone.isEmpty()) {
            callback.onResult(false);
            return;
        }

        usersRef.child(phone).addListenerForSingleValueEvent(
                new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            callback.onResult(false); // phone already exists
                        } else {
                            User user = new User(username, password, gender, address, phone);
                            usersRef.child(phone)
                                    .setValue(user)
                                    .addOnCompleteListener(t -> callback.onResult(t.isSuccessful()));
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onResult(false);
                    }
                }
        );
    }

    // ------------------ LOGIN USER ------------------
    public void checkUser(String username, String phone, String password,
                          LoginCallback callback) {

        if (phone == null || phone.isEmpty()) {
            callback.onResult(false, "");
            return;
        }

        usersRef.child(phone).addListenerForSingleValueEvent(
                new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {

                        if (!snapshot.exists()) {
                            callback.onResult(false, "");
                            return;
                        }

                        User user = snapshot.getValue(User.class);

                        // Validate username + password
                        if (user != null &&
                                user.getUsername().equals(username) &&
                                user.getPassword().equals(password)) {

                            callback.onResult(true, phone);

                        } else {
                            callback.onResult(false, "");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onResult(false, "");
                    }
                }
        );
    }
}
