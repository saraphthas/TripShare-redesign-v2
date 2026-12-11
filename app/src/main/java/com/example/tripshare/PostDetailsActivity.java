package com.example.tripshare;

import android.content.res.ColorStateList;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Post Details: the full post, likes, comments.
 * CHANGED (v2): big photo with floating Back / Save / Share buttons, a cream sheet with
 * cost, likes and comments tiles, and a real map (OpenStreetMap, no API key needed)
 * showing where the post is. Comments are stored at Posts/{pid}/Comments/{cid}.
 */
public class PostDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_POST_ID = "postId";

    private String pid;
    private DatabaseReference postRef, likesRef, saveRef;
    private ValueEventListener postListener, likesListener, saveListener;
    private final CommentAdapter comments = new CommentAdapter();
    private Post post;
    private boolean liked, saved, mapShown;

    private ImageView image, avatar;
    private TextView author, time, title, description, location, cost, likeCount, commentCount,
            commentsHeader, noComments, mapLabel;
    private MaterialButton likeButton, saveButton;
    private EditText input;
    private MapView map;
    private View mapCard;

    private String myName = "", myDp = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // NEW (v2): osmdroid needs to identify the app to the OpenStreetMap tile servers.
        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(getPackageName());
        setContentView(R.layout.activity_post_details);
        pid = getIntent().getStringExtra(EXTRA_POST_ID);
        if (pid == null) {
            finish();
            return;
        }

        image = findViewById(R.id.detail_image);
        avatar = findViewById(R.id.detail_avatar);
        author = findViewById(R.id.detail_author);
        time = findViewById(R.id.detail_time);
        title = findViewById(R.id.detail_title);
        description = findViewById(R.id.detail_description);
        location = findViewById(R.id.detail_location);
        cost = findViewById(R.id.detail_cost);
        likeCount = findViewById(R.id.detail_like_count);
        commentCount = findViewById(R.id.detail_comment_count);
        commentsHeader = findViewById(R.id.detail_comments_header);
        noComments = findViewById(R.id.detail_no_comments);
        likeButton = findViewById(R.id.detail_like);
        saveButton = findViewById(R.id.detail_save);
        input = findViewById(R.id.comment_input);
        map = findViewById(R.id.detail_map);
        mapCard = findViewById(R.id.detail_map_card);
        mapLabel = findViewById(R.id.detail_map_label);

        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.setTilesScaledToDpi(true);

        RecyclerView list = findViewById(R.id.detail_comments);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(comments);

        findViewById(R.id.detail_back).setOnClickListener(v -> finish());
        findViewById(R.id.detail_share).setOnClickListener(v -> {
            if (post != null) TripShareUtils.sharePost(this, post);
        });
        likeButton.setOnClickListener(v -> Likes.toggle(pid, liked));
        saveButton.setOnClickListener(v -> {
            Saves.toggle(pid, saved);
            Snackbar.make(v, saved ? R.string.unsaved_toast : R.string.saved_toast, Snackbar.LENGTH_SHORT).show();
        });
        findViewById(R.id.comment_send).setOnClickListener(v -> sendComment());

        loadMyProfile();
        FirebaseDatabase db = FirebaseDatabase.getInstance();

        postRef = db.getReference("Posts").child(pid);
        postListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot s) {
                if (!s.exists()) {
                    finish();
                    return;
                }
                post = Post.fromSnapshot(s);
                bindPost();
                List<Comment> list = new ArrayList<>();
                for (DataSnapshot c : s.child("Comments").getChildren()) list.add(Comment.fromSnapshot(c));
                Collections.sort(list, (a, b) -> Long.compare(a.time, b.time)); // oldest first, like a chat
                comments.setComments(list);
                commentCount.setText(String.valueOf(list.size()));
                commentsHeader.setText(list.isEmpty() ? "Comments" : "Comments (" + list.size() + ")");
                noComments.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };
        postRef.addValueEventListener(postListener);

        likesRef = db.getReference("Likes").child(pid);
        likesListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot s) {
                liked = s.hasChild(Likes.myUid());
                long count = s.getChildrenCount();
                likeCount.setText(String.valueOf(count));
                likeButton.setText(count == 0 ? "Like" : String.valueOf(count));
                likeButton.setIconResource(liked ? R.drawable.ic_heart : R.drawable.ic_heart_outline);
                likeButton.setIconTint(ColorStateList.valueOf(ContextCompat.getColor(
                        PostDetailsActivity.this, liked ? R.color.ts_sun_dark : R.color.ts_text)));
                likeButton.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(
                        PostDetailsActivity.this, liked ? R.color.ts_sun_container : R.color.ts_surface)));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };
        likesRef.addValueEventListener(likesListener);

        saveRef = db.getReference("Saves").child(Likes.myUid().isEmpty() ? "none" : Likes.myUid()).child(pid);
        saveListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot s) {
                saved = s.exists();
                saveButton.setIconResource(saved ? R.drawable.ic_bookmark_filled : R.drawable.ic_bookmark);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };
        saveRef.addValueEventListener(saveListener);
    }

    private void bindPost() {
        TripShareUtils.loadPhoto(image, post.image);
        TripShareUtils.loadAvatar(avatar, post.udp);
        author.setText(post.authorName());
        time.setText(TripShareUtils.relativeTime(post.time));
        title.setText(post.title);
        description.setText(post.description);
        location.setVisibility(post.location.isEmpty() ? View.GONE : View.VISIBLE);
        location.setText(post.location);
        cost.setText(post.cost == null || post.cost.isEmpty() ? "Not shared" : post.cost);
        if (!mapShown) showMap();
    }

    /** NEW (v2): use the saved map point, or look up the place name (older posts have no point). */
    private void showMap() {
        mapShown = true;
        if (post.hasLocationPoint()) {
            placePin(post.lat, post.lng);
            return;
        }
        if (post.location.isEmpty() || !Geocoder.isPresent()) return;
        final String place = post.location;
        final Handler main = new Handler(Looper.getMainLooper());
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                @SuppressWarnings("deprecation")
                List<Address> found = new Geocoder(getApplicationContext(), Locale.getDefault()).getFromLocationName(place, 1);
                if (found != null && !found.isEmpty()) {
                    final Address a = found.get(0);
                    main.post(() -> placePin(a.getLatitude(), a.getLongitude()));
                }
            } catch (Exception ignored) {
                // No map is fine: the place name is still shown above.
            }
        });
    }

    private void placePin(double lat, double lng) {
        if (isFinishing()) return;
        GeoPoint point = new GeoPoint(lat, lng);
        map.getController().setZoom(15.0);
        map.getController().setCenter(point);
        Marker marker = new Marker(map);
        marker.setPosition(point);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setIcon(ContextCompat.getDrawable(this, R.drawable.ic_map_pin));
        marker.setTitle(post.location);
        map.getOverlays().clear();
        map.getOverlays().add(marker);
        mapLabel.setText(post.location);
        mapCard.setVisibility(View.VISIBLE);
    }

    private void loadMyProfile() {
        FirebaseUser me = FirebaseAuth.getInstance().getCurrentUser();
        if (me == null) return;
        FirebaseDatabase.getInstance().getReference("Users").child(me.getUid())
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot s) {
                        Object n = s.child("name").getValue();
                        Object d = s.child("image").getValue();
                        myName = n == null ? "" : n.toString();
                        myDp = d == null ? "" : d.toString();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                    }
                });
    }

    private void sendComment() {
        String text = input.getText() == null ? "" : input.getText().toString().trim();
        if (TextUtils.isEmpty(text)) return;
        FirebaseUser me = FirebaseAuth.getInstance().getCurrentUser();
        if (me == null) return;
        String now = String.valueOf(System.currentTimeMillis());
        Map<String, Object> c = new HashMap<>();
        c.put("cId", now);
        c.put("comment", text);
        c.put("ptime", now);
        c.put("uid", me.getUid());
        c.put("uemail", me.getEmail());
        c.put("uname", myName.isEmpty() ? me.getEmail() : myName);
        c.put("udp", myDp);
        input.setEnabled(false);
        postRef.child("Comments").child(now).setValue(c)
                .addOnSuccessListener(v -> {
                    input.setText("");
                    input.setEnabled(true);
                })
                .addOnFailureListener(e -> {
                    input.setEnabled(true);
                    Snackbar.make(input, TripShareUtils.friendlyError(e), Snackbar.LENGTH_LONG).show();
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (map != null) map.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (map != null) map.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (postRef != null) postRef.removeEventListener(postListener);
        if (likesRef != null) likesRef.removeEventListener(likesListener);
        if (saveRef != null) saveRef.removeEventListener(saveListener);
    }
}
