package com.example.tripshare;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * Photo grid used on Explore and Profile. Tapping a tile opens the post.
 * CHANGED (v2): two styles. EXPLORE = tall and short tiles with place name and post info
 * (used with a staggered grid). PROFILE = small square photos with no text.
 */
public class PostGridAdapter extends RecyclerView.Adapter<PostGridAdapter.Holder> {

    public static final int EXPLORE = 0, PROFILE = 1;
    private static final int[] EXPLORE_HEIGHTS_DP = {230, 160, 160, 230};

    private final List<Post> posts = new ArrayList<>();
    private final int style;

    public PostGridAdapter(int style) {
        this.style = style;
    }

    public PostGridAdapter() {
        this(EXPLORE);
    }

    public void setPosts(List<Post> newPosts) {
        posts.clear();
        posts.addAll(newPosts);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_post_grid, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        final Post post = posts.get(position);
        float density = h.itemView.getResources().getDisplayMetrics().density;
        int heightDp = style == PROFILE ? 112 : EXPLORE_HEIGHTS_DP[position % EXPLORE_HEIGHTS_DP.length];
        ViewGroup.LayoutParams lp = h.itemView.getLayoutParams();
        lp.height = Math.round(heightDp * density);
        h.itemView.setLayoutParams(lp);

        TripShareUtils.loadPhoto(h.image, post.image);
        boolean showText = style == EXPLORE;
        h.scrim.setVisibility(showText ? View.VISIBLE : View.GONE);
        h.caption.setVisibility(showText ? View.VISIBLE : View.GONE);
        h.label.setText(post.location.isEmpty() ? post.title : post.location.split(",")[0]);
        h.sub.setText(post.location.isEmpty() ? post.authorName() : post.title);
        h.itemView.setContentDescription(post.title);
        h.itemView.setOnClickListener(v -> {
            Intent i = new Intent(v.getContext(), PostDetailsActivity.class);
            i.putExtra(PostDetailsActivity.EXTRA_POST_ID, post.pid);
            v.getContext().startActivity(i);
        });
    }

    @Override
    public int getItemCount() {
        return posts.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        ImageView image;
        TextView label, sub;
        View scrim, caption;

        Holder(View v) {
            super(v);
            image = v.findViewById(R.id.grid_image);
            label = v.findViewById(R.id.grid_location);
            sub = v.findViewById(R.id.grid_sub);
            scrim = v.findViewById(R.id.grid_scrim);
            caption = v.findViewById(R.id.grid_caption);
        }
    }
}
