package com.example.tripshare;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Your profile.
 * CHANGED (v2): cover photo (your newest post), overlapping avatar, tiles for posts,
 * places and likes, and a Posts / Saved switch with a 3-column photo grid.
 * The user is looked up directly by id (Users/{uid}); listeners are removed on close.
 */
public class ProfileFragment extends Fragment {

    private ImageView avatar, cover;
    private TextView name, email, statPosts, statPlaces, statLikes, empty;
    private final PostGridAdapter adapter = new PostGridAdapter(PostGridAdapter.PROFILE);
    private final List<Post> myPosts = new ArrayList<>();
    private final List<Post> savedPosts = new ArrayList<>();
    private boolean showingSaved = false;

    private DatabaseReference userRef, savesRef;
    private Query postsQuery;
    private ValueEventListener userListener, postsListener, savesListener;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        avatar = view.findViewById(R.id.avatartv);
        cover = view.findViewById(R.id.profile_cover);
        name = view.findViewById(R.id.nametv);
        email = view.findViewById(R.id.emailtv);
        statPosts = view.findViewById(R.id.stat_posts);
        statPlaces = view.findViewById(R.id.stat_places);
        statLikes = view.findViewById(R.id.stat_likes);
        empty = view.findViewById(R.id.profile_empty);
        RecyclerView grid = view.findViewById(R.id.profile_grid);
        grid.setLayoutManager(new GridLayoutManager(getContext(), 3));
        grid.setAdapter(adapter);

        View.OnClickListener edit = v -> startActivity(new Intent(getActivity(), EditProfilePage.class));
        view.findViewById(R.id.fab).setOnClickListener(edit);
        view.findViewById(R.id.profile_settings).setOnClickListener(edit);

        MaterialButtonToggleGroup tabs = view.findViewById(R.id.profile_tabs);
        tabs.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            showingSaved = checkedId == R.id.tab_saved;
            showTab();
        });

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        email.setText(user.getEmail());
        FirebaseDatabase db = FirebaseDatabase.getInstance();

        userRef = db.getReference("Users").child(user.getUid());
        userListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot s) {
                Object n = s.child("name").getValue();
                Object img = s.child("image").getValue();
                name.setText(n == null || n.toString().isEmpty() ? "Add your name" : n.toString());
                if (isAdded()) TripShareUtils.loadAvatar(avatar, img == null ? "" : img.toString());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };
        userRef.addValueEventListener(userListener);

        postsQuery = db.getReference("Posts").orderByChild("uid").equalTo(user.getUid());
        postsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                myPosts.clear();
                Set<String> places = new HashSet<>();
                for (DataSnapshot s : snapshot.getChildren()) {
                    Post p = Post.fromSnapshot(s);
                    myPosts.add(p);
                    if (!p.location.isEmpty()) places.add(p.location.trim().toLowerCase());
                }
                Collections.sort(myPosts, (a, b) -> Long.compare(b.time, a.time));
                statPosts.setText(String.valueOf(myPosts.size()));
                statPlaces.setText(String.valueOf(places.size()));
                if (!myPosts.isEmpty() && isAdded()) TripShareUtils.loadPhoto(cover, myPosts.get(0).image);
                showTab();
                countLikes();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };
        postsQuery.addValueEventListener(postsListener);

        // NEW (v2): posts you saved with the bookmark button
        savesRef = db.getReference("Saves").child(user.getUid());
        savesListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                loadSavedPosts(Saves.fromSnapshot(snapshot));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };
        savesRef.addValueEventListener(savesListener);
    }

    private void loadSavedPosts(final Set<String> ids) {
        FirebaseDatabase.getInstance().getReference("Posts").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                savedPosts.clear();
                for (DataSnapshot s : snapshot.getChildren()) {
                    if (ids.contains(s.getKey())) savedPosts.add(Post.fromSnapshot(s));
                }
                Collections.sort(savedPosts, (a, b) -> Long.compare(b.time, a.time));
                if (isAdded()) showTab();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    private void showTab() {
        List<Post> list = showingSaved ? savedPosts : myPosts;
        adapter.setPosts(list);
        empty.setText(showingSaved ? R.string.no_saved : R.string.empty_feed_body);
        empty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void countLikes() {
        final Set<String> ids = new HashSet<>();
        for (Post p : myPosts) ids.add(p.pid);
        FirebaseDatabase.getInstance().getReference("Likes").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int total = 0;
                for (DataSnapshot post : snapshot.getChildren()) {
                    if (ids.contains(post.getKey())) total += (int) post.getChildrenCount();
                }
                if (isAdded()) statLikes.setText(String.valueOf(total));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (userRef != null) userRef.removeEventListener(userListener);
        if (postsQuery != null) postsQuery.removeEventListener(postsListener);
        if (savesRef != null) savesRef.removeEventListener(savesListener);
    }
}
