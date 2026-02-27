
package com.example.skillseedlite.repository;

import android.content.Context;
import android.net.Uri;
import android.util.Log;
import android.webkit.MimeTypeMap;

import androidx.annotation.NonNull;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class FirebaseStorageRepository {

    private static final String TAG = "FirebaseStorageRepo";

    public interface UploadCallback {
        void onComplete(boolean success, String downloadUrl);
    }

    private final StorageReference rootRef;
    private final DatabaseReference metadataRef;

    public FirebaseStorageRepository() {
        this.rootRef = FirebaseStorage.getInstance().getReference("work_samples");
        this.metadataRef = FirebaseDatabase.getInstance().getReference("work_samples_metadata");
    }

    public void uploadImage(@NonNull Context context,
                            @NonNull Uri fileUri,
                            String phone,
                            @NonNull UploadCallback callback) {
        String owner = (phone != null && !phone.isEmpty()) ? phone : "unknown";
        String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String extension = resolveExtension(context, fileUri);
        String filename = ts + "." + extension;
        StorageReference ref = rootRef.child(owner).child(filename);

        ref.putFile(fileUri)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        Exception ex = task.getException();
                        if (ex != null) {
                            throw ex;
                        }
                        throw new Exception("Image upload failed with unknown error");
                    }
                    return ref.getDownloadUrl();
                })
                .addOnSuccessListener(uri -> {
                    String downloadUrl = uri.toString();
                    persistMetadata(owner, filename, extension, downloadUrl);
                    callback.onComplete(true, downloadUrl);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to upload image", e);
                    callback.onComplete(false, "");
                });
    }

    private String resolveExtension(Context context, Uri uri) {
        try {
            String mime = context.getContentResolver().getType(uri);
            if (mime != null) {
                String ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);
                if (ext != null && !ext.isEmpty()) {
                    return ext;
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Unable to resolve mime type", e);
        }
        return "jpg";
    }

    private void persistMetadata(String owner, String filename, String extension, String downloadUrl) {
        if (downloadUrl == null || downloadUrl.isEmpty()) return;
        String key = metadataRef.child(owner).push().getKey();
        if (key == null) return;
        Map<String, Object> meta = new HashMap<>();
        meta.put("filename", filename);
        meta.put("extension", extension);
        meta.put("downloadUrl", downloadUrl);
        meta.put("timestamp", System.currentTimeMillis());
        metadataRef.child(owner).child(key).setValue(meta);
    }
}
