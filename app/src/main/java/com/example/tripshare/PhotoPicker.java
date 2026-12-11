package com.example.tripshare;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.widget.Toast;

import androidx.activity.result.ActivityResultCaller;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;

/**
 * NEW: one place for "take a photo or choose one", used by New Post and Edit Profile.
 *
 * FIX: the old code used startActivityForResult (deprecated), asked for storage and video
 * permissions just to pick a photo, and on Android 12 and below asked for READ_MEDIA_IMAGES,
 * which does not exist there, so the gallery could never open on those phones.
 * The Android photo picker needs no permission at all. Only the camera asks for permission.
 */
public class PhotoPicker {

    public interface Callback {
        void onPhoto(Uri uri);
    }

    private final ActivityResultLauncher<PickVisualMediaRequest> gallery;
    private final ActivityResultLauncher<Uri> camera;
    private final ActivityResultLauncher<String> cameraPermission;
    private Uri pendingCameraUri;
    private Context context;

    /** Create this as a field of the Activity or Fragment (it must be registered early). */
    public PhotoPicker(ActivityResultCaller caller, Callback callback) {
        gallery = caller.registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
            if (uri != null) callback.onPhoto(uri);
        });
        camera = caller.registerForActivityResult(new ActivityResultContracts.TakePicture(), saved -> {
            if (Boolean.TRUE.equals(saved) && pendingCameraUri != null) callback.onPhoto(pendingCameraUri);
        });
        cameraPermission = caller.registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            if (granted) {
                openCamera();
            } else if (context != null) {
                Toast.makeText(context, "Camera permission is needed to take a photo", Toast.LENGTH_LONG).show();
            }
        });
    }

    public void show(Context ctx) {
        this.context = ctx;
        String[] options = {"Take a photo", "Choose from gallery"};
        new MaterialAlertDialogBuilder(ctx)
                .setTitle("Add a photo")
                .setItems(options, (d, which) -> {
                    if (which == 0) {
                        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA)
                                == PackageManager.PERMISSION_GRANTED) {
                            openCamera();
                        } else {
                            cameraPermission.launch(Manifest.permission.CAMERA);
                        }
                    } else {
                        gallery.launch(new PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                                .build());
                    }
                })
                .show();
    }

    private void openCamera() {
        if (context == null) return;
        File dir = new File(context.getCacheDir(), "camera");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        File photo = new File(dir, "photo_" + System.currentTimeMillis() + ".jpg");
        pendingCameraUri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", photo);
        camera.launch(pendingCameraUri);
    }
}
