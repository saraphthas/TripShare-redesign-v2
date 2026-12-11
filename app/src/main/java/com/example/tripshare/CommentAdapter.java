package com.example.tripshare;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** NEW: list of comments on the Post Details screen. */
public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.Holder> {

    private final List<Comment> comments = new ArrayList<>();

    public void setComments(List<Comment> list) {
        comments.clear();
        comments.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_comment, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Comment c = comments.get(position);
        TripShareUtils.loadAvatar(h.avatar, c.udp);
        h.name.setText(c.uname.isEmpty() ? "Traveller" : c.uname);
        h.text.setText(c.text);
        h.time.setText(TripShareUtils.relativeTime(c.time));
    }

    @Override
    public int getItemCount() {
        return comments.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        ImageView avatar;
        TextView name, text, time;

        Holder(View v) {
            super(v);
            avatar = v.findViewById(R.id.comment_avatar);
            name = v.findViewById(R.id.comment_name);
            text = v.findViewById(R.id.comment_text);
            time = v.findViewById(R.id.comment_time);
        }
    }
}
