package com.example.skillseedlite.utils;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.provider.MediaStore;
import androidx.activity.result.ActivityResultLauncher;
import androidx.fragment.app.Fragment;

public class ImagePicker {
    private static final int PICK_IMAGE_REQUEST = 1001;

    public static void pickImage(Activity activity, ActivityResultLauncher<Intent> launcher) {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        launcher.launch(intent);
    }

    public static void pickImage(Fragment fragment, ActivityResultLauncher<Intent> launcher) {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        launcher.launch(intent);
    }

    public static String getImagePath(Intent data) {
        if (data != null && data.getData() != null) {
            return data.getData().toString();
        }
        return null;
    }
}
