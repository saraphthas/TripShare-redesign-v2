package com.example.tripshare;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The travel feed: newest posts first, pull to refresh, likes, comments, save and share.
 * CHANGED (v2): the feed now starts with a header (logo, greeting, search, destination
 * stories) and listens to your saved posts so the bookmark shows filled.
 */
public class HomeFragment extends Fragment implements HomeHeaderAdapter.Listener {

    private final PostAdapter adapter = new PostAdapter();
    private HomeHeaderAdapter header;
    private DatabaseReference postsRef, likesRef, savesRef, meRef;
    private ValueEventListener postsListener, likesListener, savesListener, meListener;
    private SwipeRefreshLayout swipe;
    private View emptyState;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        header = new HomeHeaderAdapter(this);
        RecyclerView feed = view.findViewById(R.id.feed);
        feed.setLayoutManager(new LinearLayoutManager(getContext()));
        feed.setAdapter(new ConcatAdapter(header, adapter));
        swipe = view.findViewById(R.id.swipe);
        emptyState = view.findViewById(R.id.empty_state);
        swipe.setColorSchemeResources(R.color.ts_primary, R.color.ts_sun_dark);
        swipe.setRefreshing(true);
        swipe.setOnRefreshListener(() -> postsRef.addListenerForSingleValueEvent(postsListener));

        FirebaseDatabase db = FirebaseDatabase.getInstance();
        postsRef = db.getReference("Posts");
        likesRef = db.getReference("Likes");
        savesRef = db.getReference("Saves").child(Likes.myUid().isEmpty() ? "none" : Likes.myUid());
        meRef = db.getReference("Users").child(Likes.myUid().isEmpty() ? "none" : Likes.myUid());

        postsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Post> posts = new ArrayList<>();
                for (DataSnapshot s : snapshot.getChildren()) posts.add(Post.fromSnapshot(s));
                Collections.sort(posts, (a, b) -> Long.compare(b.time, a.time)); // newest first
                adapter.setPosts(posts);
                header.setStories(topDestinations(posts));
                swipe.setRefreshing(false);
                emptyState.setVisibility(posts.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                swipe.setRefreshing(false);
                Snackbar.make(swipe, "Could not load posts: " + error.getMessage(), Snackbar.LENGTH_LONG).show();
            }
        };
        likesListener = simple(s -> adapter.setLikes(Likes.fromSnapshot(s)));
        savesListener = simple(s -> adapter.setSaved(Saves.fromSnapshot(s)));
        meListener = simple(s -> {
            Object n = s.child("name").getValue();
            Object img = s.child("image").getValue();
            header.setUser(n == null ? "" : n.toString(), img == null ? "" : img.toString());
        });
        postsRef.addValueEventListener(postsListener);
        likesRef.addValueEventListener(likesListener);
        savesRef.addValueEventListener(savesListener);
        meRef.addValueEventListener(meListener);
    }

    /** NEW (v2): up to 8 most posted-about places, each with its newest photo. */
    static List<HomeHeaderAdapter.Story> topDestinations(List<Post> newestFirst) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<String, String> photo = new LinkedHashMap<>();
        for (Post p : newestFirst) {
            if (p.location.isEmpty()) continue;
            String key = p.location.trim();
            Integer c = counts.get(key);
            counts.put(key, c == null ? 1 : c + 1);
            if (!photo.containsKey(key)) photo.put(key, p.image);
        }
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(counts.entrySet());
        Collections.sort(sorted, (a, b) -> b.getValue() - a.getValue());
        List<HomeHeaderAdapter.Story> out = new ArrayList<>();
        for (int i = 0; i < Math.min(8, sorted.size()); i++) {
            String place = sorted.get(i).getKey();
            out.add(new HomeHeaderAdapter.Story(place, photo.get(place)));
        }
        return out;
    }

    private interface OnData {
        void on(DataSnapshot s);
    }

    private static ValueEventListener simple(final OnData onData) {
        return new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                onData.on(snapshot);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };
    }

    @Override
    public void onSearch() {
        if (getActivity() instanceof DashboardActivity) ((DashboardActivity) getActivity()).openExplore(null);
    }

    @Override
    public void onDestination(String place) {
        if (getActivity() instanceof DashboardActivity) ((DashboardActivity) getActivity()).openExplore(place);
    }

    @Override
    public void onAvatar() {
        if (getActivity() instanceof DashboardActivity) ((DashboardActivity) getActivity()).openProfile();
    }

    // Listeners are removed when the screen closes, so they do not pile up.
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        postsRef.removeEventListener(postsListener);
        likesRef.removeEventListener(likesListener);
        savesRef.removeEventListener(savesListener);
        meRef.removeEventListener(meListener);
    }
}
