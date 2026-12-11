package com.example.tripshare;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * NEW (v2): the top of the Home feed: logo, "Good evening, name", "Where to next?",
 * a search pill that opens Explore, and destination "stories" (the most posted places).
 */
public class HomeHeaderAdapter extends RecyclerView.Adapter<HomeHeaderAdapter.Holder> {

    public interface Listener {
        void onSearch();

        void onDestination(String place);

        void onAvatar();
    }

    /** One destination bubble: a place and a photo from it. */
    public static class Story {
        final String place, image;

        public Story(String place, String image) {
            this.place = place;
            this.image = image;
        }
    }

    private final Listener listener;
    private final StoryAdapter stories = new StoryAdapter();
    private String name = "", avatar = "";

    public HomeHeaderAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setUser(String name, String avatar) {
        this.name = name;
        this.avatar = avatar;
        notifyItemChanged(0);
    }

    public void setStories(List<Story> list) {
        stories.set(list);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_home_header, parent, false);
        Holder h = new Holder(v);
        h.stories.setLayoutManager(new LinearLayoutManager(parent.getContext(), LinearLayoutManager.HORIZONTAL, false));
        h.stories.setAdapter(stories);
        return h;
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String part = hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening";
        h.greeting.setText(name.isEmpty() ? part : part + ", " + name.split(" ")[0]);
        TripShareUtils.loadAvatar(h.avatar, avatar);
        h.avatar.setOnClickListener(v -> listener.onAvatar());
        h.search.setOnClickListener(v -> listener.onSearch());
        h.stories.setVisibility(stories.getItemCount() == 0 ? View.GONE : View.VISIBLE);
    }

    @Override
    public int getItemCount() {
        return 1;
    }

    static class Holder extends RecyclerView.ViewHolder {
        TextView greeting;
        ImageView avatar;
        View search;
        RecyclerView stories;

        Holder(View v) {
            super(v);
            greeting = v.findViewById(R.id.home_greeting);
            avatar = v.findViewById(R.id.home_avatar);
            search = v.findViewById(R.id.home_search);
            stories = v.findViewById(R.id.home_stories);
        }
    }

    class StoryAdapter extends RecyclerView.Adapter<StoryAdapter.StoryHolder> {
        private final List<Story> items = new ArrayList<>();

        void set(List<Story> list) {
            items.clear();
            items.addAll(list);
            notifyDataSetChanged();
            HomeHeaderAdapter.this.notifyItemChanged(0);
        }

        @NonNull
        @Override
        public StoryHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new StoryHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_story, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull StoryHolder h, int position) {
            final Story s = items.get(position);
            TripShareUtils.loadPhoto(h.image, s.image);
            h.label.setText(s.place.split(",")[0]);
            h.itemView.setContentDescription(s.place);
            h.itemView.setOnClickListener(v -> listener.onDestination(s.place));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class StoryHolder extends RecyclerView.ViewHolder {
            ImageView image;
            TextView label;

            StoryHolder(View v) {
                super(v);
                image = v.findViewById(R.id.story_image);
                label = v.findViewById(R.id.story_label);
            }
        }
    }
}
