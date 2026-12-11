package com.example.tripshare;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Explore (the menu id is still nav_users so DashboardActivity did not need a new id).
 * CHANGED (v2): "Destination of the week" photo card (the most posted-about place),
 * destination chips, and a staggered grid of tall and short photos. Can be opened with a
 * search already filled in (from the destination bubbles on Home).
 */
public class UsersFragment extends Fragment {

    private static final String ARG_QUERY = "query";

    private final PostGridAdapter adapter = new PostGridAdapter(PostGridAdapter.EXPLORE);
    private final List<Post> allPosts = new ArrayList<>();
    private EditText search;
    private ChipGroup chips;
    private View empty, hero, gridTitle;
    private ImageView heroImage;
    private TextView heroTitle, heroSub;
    private String heroPlace = "";

    public static UsersFragment withQuery(String query) {
        UsersFragment f = new UsersFragment();
        Bundle b = new Bundle();
        b.putString(ARG_QUERY, query);
        f.setArguments(b);
        return f;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_users, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        RecyclerView grid = view.findViewById(R.id.explore_grid);
        grid.setLayoutManager(new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL));
        grid.setAdapter(adapter);
        search = view.findViewById(R.id.explore_search);
        chips = view.findViewById(R.id.explore_chips);
        empty = view.findViewById(R.id.explore_empty);
        hero = view.findViewById(R.id.explore_hero);
        heroImage = view.findViewById(R.id.explore_hero_image);
        heroTitle = view.findViewById(R.id.explore_hero_title);
        heroSub = view.findViewById(R.id.explore_hero_sub);
        gridTitle = view.findViewById(R.id.explore_grid_title);
        hero.setOnClickListener(v -> search.setText(heroPlace));

        if (getArguments() != null && getArguments().getString(ARG_QUERY) != null) {
            search.setText(getArguments().getString(ARG_QUERY));
        }
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            public void onTextChanged(CharSequence s, int a, int b, int c) {
                applyFilter();
            }

            public void afterTextChanged(Editable s) {
            }
        });

        FirebaseDatabase.getInstance().getReference("Posts")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (!isAdded()) return;
                        allPosts.clear();
                        for (DataSnapshot s : snapshot.getChildren()) allPosts.add(Post.fromSnapshot(s));
                        Collections.sort(allPosts, (a, b) -> Long.compare(b.time, a.time));
                        buildHeroAndChips();
                        applyFilter();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                    }
                });
    }

    private void buildHeroAndChips() {
        List<HomeHeaderAdapter.Story> top = HomeFragment.topDestinations(allPosts);
        chips.removeAllViews();
        if (top.isEmpty()) return;

        HomeHeaderAdapter.Story first = top.get(0);
        heroPlace = first.place;
        int count = 0;
        for (Post p : allPosts) if (p.location.trim().equals(first.place)) count++;
        heroTitle.setText(first.place);
        heroSub.setText(TripShareUtils.count(count, "post", "posts") + " from travellers");
        TripShareUtils.loadPhoto(heroImage, first.image);

        for (HomeHeaderAdapter.Story s : top) {
            final String place = s.place;
            Chip chip = new Chip(requireContext());
            chip.setText(place.split(",")[0]);
            chip.setCheckable(true);
            chip.setOnClickListener(v -> {
                search.setText(chip.isChecked() ? place : "");
                search.setSelection(search.getText().length());
            });
            chips.addView(chip);
        }
    }

    private void applyFilter() {
        String q = search.getText() == null ? "" : search.getText().toString();
        List<Post> filtered = new ArrayList<>();
        for (Post p : allPosts) if (p.matches(q)) filtered.add(p);
        adapter.setPosts(filtered);
        boolean searching = !q.trim().isEmpty();
        hero.setVisibility(!searching && !heroPlace.isEmpty() ? View.VISIBLE : View.GONE);
        gridTitle.setVisibility(filtered.isEmpty() ? View.GONE : View.VISIBLE);
        empty.setVisibility(filtered.isEmpty() && !allPosts.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
