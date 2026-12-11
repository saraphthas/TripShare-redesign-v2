package com.example.tripshare;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * NEW: likes are stored as one entry per person at Likes/{postId}/{userId} = true.
 * The old design kept a text counter ("plike": "0") that gives wrong totals when two
 * people like a post at the same moment, and could not tell if you already liked it.
 */
public final class Likes {

    private Likes() {
    }

    public static String myUid() {
        return FirebaseAuth.getInstance().getCurrentUser() == null
                ? "" : FirebaseAuth.getInstance().getCurrentUser().getUid();
    }

    /** Reads the whole Likes node into postId -> set of user ids. */
    public static Map<String, Set<String>> fromSnapshot(DataSnapshot likesRoot) {
        Map<String, Set<String>> map = new HashMap<>();
        for (DataSnapshot post : likesRoot.getChildren()) {
            Set<String> users = new HashSet<>();
            for (DataSnapshot u : post.getChildren()) users.add(u.getKey());
            map.put(post.getKey(), users);
        }
        return map;
    }

    public static void toggle(String pid, boolean currentlyLiked) {
        String uid = myUid();
        if (uid.isEmpty() || pid == null) return;
        if (currentlyLiked) {
            FirebaseDatabase.getInstance().getReference("Likes").child(pid).child(uid).removeValue();
        } else {
            FirebaseDatabase.getInstance().getReference("Likes").child(pid).child(uid).setValue(true);
        }
    }
}
