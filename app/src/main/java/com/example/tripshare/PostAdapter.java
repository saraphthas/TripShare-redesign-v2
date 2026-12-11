package com.example.tripshare;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Shows post cards in the Home feed.
 * CHANGED (v2): photo-first card with the author chip, Save button, place and title on the
 * photo, plus pill-shaped Like and Comment buttons and "when · cost" text.
 */
public class PostAdapter extends RecyclerView.Adapter<PostAdapter.Holder> {

    private final List<Post> posts = new ArrayList<>();
    private Map<String, Set<String>> likes = new HashMap<>();
    private Set<String> saved = new HashSet<>(); // NEW (v2)

    public void setPosts(List<Post> newPosts) {
        posts.clear();
        posts.addAll(newPosts);
        notifyDataSetChanged();
    }

    public void setLikes(Map<String, Set<String>> newLikes) {
        likes = newLikes;
        notifyDataSetChanged();
    }

    public void setSaved(Set<String> newSaved) {
        saved = newSaved;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_post, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        final Post post = posts.get(position);
        TripShareUtils.loadAvatar(h.avatar, post.udp);
        TripShareUtils.loadPhoto(h.image, post.image);
        h.author.setText(post.authorName());
        h.time.setText(post.meta());
        h.title.setText(post.title);
        h.description.setText(post.description);
        h.location.setVisibility(post.location.isEmpty() ? View.GONE : View.VISIBLE);
        h.location.setText(post.location);

        Set<String> likedBy = likes.containsKey(post.pid) ? likes.get(post.pid) : Collections.<String>emptySet();
        final boolean liked = likedBy.contains(Likes.myUid());
        int likeCount = likedBy.size();
        h.like.setText(likeCount == 0 ? "Like" : String.valueOf(likeCount));
        h.like.setIconResource(liked ? R.drawable.ic_heart : R.drawable.ic_heart_outline);
        int likeColor = ContextCompat.getColor(h.itemView.getContext(), liked ? R.color.ts_sun_dark : R.color.ts_text);
        h.like.setIconTint(ColorStateList.valueOf(likeColor));
        h.like.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(h.itemView.getContext(),
                liked ? R.color.ts_sun_container : R.color.ts_surface)));
        h.like.setOnClickListener(v -> Likes.toggle(post.pid, liked));

        // NEW (v2): save to your profile
        final boolean isSaved = saved.contains(post.pid);
        h.save.setIconResource(isSaved ? R.drawable.ic_bookmark_filled : R.drawable.ic_bookmark);
        h.save.setOnClickListener(v -> {
            Saves.toggle(post.pid, isSaved);
            Snackbar.make(v, isSaved ? R.string.unsaved_toast : R.string.saved_toast, Snackbar.LENGTH_SHORT).show();
        });

        h.comment.setText(post.commentCount == 0 ? "Comment" : String.valueOf(post.commentCount));
        View.OnClickListener open = v -> {
            Intent i = new Intent(v.getContext(), PostDetailsActivity.class);
            i.putExtra(PostDetailsActivity.EXTRA_POST_ID, post.pid);
            v.getContext().startActivity(i);
        };
        h.comment.setOnClickListener(open);
        h.image.setOnClickListener(open);
        h.description.setOnClickListener(open);
        h.share.setOnClickListener(v -> TripShareUtils.sharePost(v.getContext(), post));
    }

    @Override
    public int getItemCount() {
        return posts.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        ImageView avatar, image;
        TextView author, time, title, description, location;
        MaterialButton like, comment, share, save;

        Holder(View v) {
            super(v);
            avatar = v.findViewById(R.id.post_avatar);
            image = v.findViewById(R.id.post_image);
            author = v.findViewById(R.id.post_author);
            time = v.findViewById(R.id.post_time);
            title = v.findViewById(R.id.post_title);
            description = v.findViewById(R.id.post_description);
            location = v.findViewById(R.id.post_location);
            like = v.findViewById(R.id.post_like);
            comment = v.findViewById(R.id.post_comment);
            share = v.findViewById(R.id.post_share);
            save = v.findViewById(R.id.post_save);
        }
    }
}
