package com.example.tripshare;

import android.location.Address;
import android.location.Geocoder;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * CHANGED: the New Post screen.
 *
 * FIX (app freeze): the old code waited for the upload with
 *      while (!uriTask.isSuccessful());
 *      which blocks the main thread, so the app froze and could show "TripShare isn't responding".
 *      It now waits with a listener.
 * FIX (posts had no author): uid was never set, and the name/photo lookup searched by an email
 *      that was still null. Every post was saved with uid, uname and udp = null.
 *      The author now comes from the signed-in Firebase user and Users/{uid}.
 * FIX (huge uploads): photos are resized to 1600px and saved as JPEG 80% instead of PNG 100%.
 * FIX: after posting, the app goes to Home instead of restarting the whole dashboard.
 * NEW: Location field (saved as "plocation"), as in the lo-fi prototype.
 * NEW (v2): Rough cost (saved as "pcost") and the place's map point ("plat", "plng"),
 *      looked up from the location name so Post Details can show a map.
 */
public class AddBlogsFragment extends Fragment {

    private EditText title, des, location;
    private ImageView image;
    private View photoHint;
    private Button upload;
    private LinearProgressIndicator progress;
    private MaterialButtonToggleGroup costGroup;
    private Uri imageuri = null;

    private String uid, email, name = "", dp = "";
    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private final PhotoPicker picker = new PhotoPicker(this, uri -> {
        imageuri = uri;
        image.setImageURI(uri);
        photoHint.setVisibility(View.GONE);
    });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_add_blogs, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        title = view.findViewById(R.id.ptitle);
        des = view.findViewById(R.id.pdes);
        location = view.findViewById(R.id.plocation);
        image = view.findViewById(R.id.imagep);
        photoHint = view.findViewById(R.id.photo_hint);
        upload = view.findViewById(R.id.pupload);
        progress = view.findViewById(R.id.upload_progress);
        costGroup = view.findViewById(R.id.cost_group);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            uid = user.getUid();
            email = user.getEmail();
            FirebaseDatabase.getInstance().getReference("Users").child(uid)
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot s) {
                            Object n = s.child("name").getValue();
                            Object d = s.child("image").getValue();
                            name = n == null ? "" : n.toString();
                            dp = d == null ? "" : d.toString();
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                        }
                    });
        }

        view.findViewById(R.id.photo_box).setOnClickListener(v -> picker.show(requireContext()));
        image.setOnClickListener(v -> picker.show(requireContext()));

        upload.setOnClickListener(v -> {
            String t = title.getText().toString().trim();
            String d = des.getText().toString().trim();
            String l = location.getText().toString().trim();
            if (imageuri == null) {
                Snackbar.make(upload, "Add a photo of your trip first", Snackbar.LENGTH_LONG).show();
            } else if (TextUtils.isEmpty(l)) {
                location.setError("Where was this?");
                location.requestFocus();
            } else if (TextUtils.isEmpty(t)) {
                title.setError("Give your post a title");
                title.requestFocus();
            } else if (TextUtils.isEmpty(d)) {
                des.setError("Tell travellers a little about it");
                des.requestFocus();
            } else {
                uploadData(t, d, l);
            }
        });
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        upload.setEnabled(!loading);
        upload.setText(loading ? "Sharing..." : getString(R.string.publish));
    }

    private void uploadData(final String t, final String d, final String l) {
        if (uid == null) {
            Snackbar.make(upload, "Please log in again", Snackbar.LENGTH_LONG).show();
            return;
        }
        setLoading(true);
        final String timestamp = String.valueOf(System.currentTimeMillis());
        final Uri source = imageuri;

        // Shrinking the photo takes a moment, so do it off the main thread.
        background.execute(() -> {
            try {
                final byte[] data = TripShareUtils.compressImage(requireContext().getApplicationContext(), source, 1600, 80);
                final double[] point = lookUpPlace(l); // NEW (v2): for the map on Post Details
                main.post(() -> uploadBytes(data, timestamp, t, d, l, point));
            } catch (Exception e) {
                main.post(() -> fail(e));
            }
        });
    }

    /** NEW (v2): the place's latitude/longitude, or null if it can't be found. Runs off the main thread. */
    private double[] lookUpPlace(String place) {
        try {
            if (!Geocoder.isPresent() || getContext() == null) return null;
            @SuppressWarnings("deprecation")
            List<Address> found = new Geocoder(requireContext().getApplicationContext(), Locale.getDefault())
                    .getFromLocationName(place, 1);
            if (found == null || found.isEmpty()) return null;
            return new double[]{found.get(0).getLatitude(), found.get(0).getLongitude()};
        } catch (Exception e) {
            return null; // the post still works without a map
        }
    }

    private String selectedCost() {
        int id = costGroup.getCheckedButtonId();
        if (id == R.id.cost_free) return "Free";
        if (id == R.id.cost_2) return "$$";
        if (id == R.id.cost_3) return "$$$";
        return "$";
    }

    private void uploadBytes(byte[] data, String timestamp, String t, String d, String l, double[] point) {
        final StorageReference ref = FirebaseStorage.getInstance().getReference().child("Posts/post" + timestamp + ".jpg");
        ref.putBytes(data)
                .continueWithTask(task -> {
                    if (!task.isSuccessful() && task.getException() != null) throw task.getException();
                    return ref.getDownloadUrl(); // FIX: waits properly instead of a busy loop
                })
                .addOnSuccessListener(downloadUri -> {
                    HashMap<String, Object> post = new HashMap<>();
                    post.put("uid", uid);
                    post.put("uname", name.isEmpty() ? email : name);
                    post.put("uemail", email);
                    post.put("udp", dp);
                    post.put("title", t);
                    post.put("plocation", l);
                    post.put("description", d);
                    post.put("uimage", downloadUri.toString());
                    post.put("ptime", timestamp);
                    post.put("pcost", selectedCost());
                    if (point != null) {
                        post.put("plat", point[0]);
                        post.put("plng", point[1]);
                    }
                    FirebaseDatabase.getInstance().getReference("Posts").child(timestamp).setValue(post)
                            .addOnSuccessListener(v -> {
                                if (!isAdded()) return;
                                setLoading(false);
                                if (getActivity() instanceof DashboardActivity) {
                                    ((DashboardActivity) getActivity()).goHome();
                                }
                            })
                            .addOnFailureListener(this::fail);
                })
                .addOnFailureListener(this::fail);
    }

    private void fail(Exception e) {
        if (!isAdded()) return;
        setLoading(false);
        Snackbar.make(upload, "Could not share your post. " + TripShareUtils.friendlyError(e), Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        background.shutdown();
    }
}
