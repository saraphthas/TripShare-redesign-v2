package com.example.tripshare;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * CHANGED: Edit Profile (rewritten, about half the length of the original).
 *
 * FIX (app freeze): same busy-wait upload loop as New Post. Replaced with a listener.
 * FIX (listener pile-up): the same database listener was added in onCreate, onStart AND
 *      onPause and never removed, so a new copy ran every time you left the screen.
 *      There is now one listener, removed in onDestroy.
 * FIX (name change did not reach posts): the posts query used a uid that was never set.
 *      It also used addValueEventListener and wrote inside it, which could loop.
 *      Now uses the real uid and a one-time read, and updates the photo on posts too.
 * FIX: dialog title said "Updatename" (missing space).
 * NEW: Log out button.
 */
public class EditProfilePage extends AppCompatActivity {

    private FirebaseUser user;
    private DatabaseReference userRef;
    private ValueEventListener userListener;
    private ImageView avatar;
    private View root;

    private final PhotoPicker picker = new PhotoPicker(this, this::uploadProfilePhoto);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile_page);
        user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        avatar = findViewById(R.id.setting_profile_image);
        root = findViewById(android.R.id.content);

        userRef = FirebaseDatabase.getInstance().getReference("Users").child(user.getUid());
        userListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot s) {
                Object img = s.child("image").getValue();
                TripShareUtils.loadAvatar(avatar, img == null ? "" : img.toString());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };
        userRef.addValueEventListener(userListener);

        findViewById(R.id.profilepic).setOnClickListener(v -> picker.show(this));
        avatar.setOnClickListener(v -> picker.show(this));
        findViewById(R.id.editname).setOnClickListener(v -> showNameDialog());
        findViewById(R.id.changepassword).setOnClickListener(v -> showPasswordChangeDialog());
        findViewById(R.id.logout).setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent i = new Intent(this, LoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        });
    }

    private void message(String text) {
        Snackbar.make(root, text, Snackbar.LENGTH_LONG).show();
    }

    private void showNameDialog() {
        TextInputLayout layout = new TextInputLayout(this);
        layout.setHint(getString(R.string.name));
        TextInputEditText field = new TextInputEditText(layout.getContext());
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        layout.addView(field);
        FrameLayout box = new FrameLayout(this);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(layout);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.change_name)
                .setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    String value = field.getText() == null ? "" : field.getText().toString().trim();
                    if (TextUtils.isEmpty(value)) {
                        message("Name cannot be empty");
                        return;
                    }
                    Map<String, Object> update = new HashMap<>();
                    update.put("name", value);
                    userRef.updateChildren(update)
                            .addOnSuccessListener(r -> {
                                updateMyPosts("uname", value);
                                message("Name updated");
                            })
                            .addOnFailureListener(e -> message(TripShareUtils.friendlyError(e)));
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** FIX: copies a new name or photo onto all of this user's posts (one-time read). */
    private void updateMyPosts(final String key, final String value) {
        FirebaseDatabase.getInstance().getReference("Posts").orderByChild("uid").equalTo(user.getUid())
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        for (DataSnapshot post : snapshot.getChildren()) post.getRef().child(key).setValue(value);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                    }
                });
    }

    private void showPasswordChangeDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_update_password, null);
        final EditText oldpass = view.findViewById(R.id.oldpasslog);
        final EditText newpass = view.findViewById(R.id.newpasslog);
        Button save = view.findViewById(R.id.updatepass);
        final AlertDialog dialog = new MaterialAlertDialogBuilder(this).setView(view).create();
        dialog.show();
        save.setOnClickListener(v -> {
            String oldp = oldpass.getText().toString();
            String newp = newpass.getText().toString();
            if (TextUtils.isEmpty(oldp)) {
                oldpass.setError("Enter your current password");
                return;
            }
            if (newp.length() < 6) {
                newpass.setError("Use at least 6 characters");
                return;
            }
            dialog.dismiss();
            AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), oldp);
            user.reauthenticate(credential)
                    .continueWithTask(t -> {
                        if (!t.isSuccessful() && t.getException() != null) throw t.getException();
                        return user.updatePassword(newp);
                    })
                    .addOnSuccessListener(r -> message("Password changed"))
                    .addOnFailureListener(e -> message(TripShareUtils.friendlyError(e)));
        });
    }

    private void uploadProfilePhoto(final Uri uri) {
        avatar.setImageURI(uri); // show it straight away
        message("Updating your photo...");
        final Handler main = new Handler(Looper.getMainLooper());
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                byte[] data = TripShareUtils.compressImage(getApplicationContext(), uri, 800, 85);
                main.post(() -> uploadBytes(data));
            } catch (Exception e) {
                main.post(() -> message(TripShareUtils.friendlyError(e)));
            }
        });
    }

    private void uploadBytes(byte[] data) {
        final StorageReference ref = FirebaseStorage.getInstance().getReference()
                .child("Users_Profile_Cover_image/image_" + user.getUid() + ".jpg");
        ref.putBytes(data)
                .continueWithTask(t -> {
                    if (!t.isSuccessful() && t.getException() != null) throw t.getException();
                    return ref.getDownloadUrl();
                })
                .addOnSuccessListener(downloadUri -> {
                    Map<String, Object> update = new HashMap<>();
                    update.put("image", downloadUri.toString());
                    userRef.updateChildren(update);
                    updateMyPosts("udp", downloadUri.toString());
                    message("Profile photo updated");
                })
                .addOnFailureListener(e -> message(TripShareUtils.friendlyError(e)));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (userRef != null && userListener != null) userRef.removeEventListener(userListener);
    }
}
