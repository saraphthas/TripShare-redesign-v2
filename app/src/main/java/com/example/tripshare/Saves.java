package com.example.tripshare;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashSet;
import java.util.Set;

/**
 * NEW (v2): the bookmark button. Saved posts are stored at Saves/{userId}/{postId} = true
 * and appear under the "Saved" tab on your profile. This is the first step towards
 * Collections (trip boards) from the prototype.
 */
public final class Saves {

    private Saves() {
    }

    public static Set<String> fromSnapshot(DataSnapshot mySaves) {
        Set<String> ids = new HashSet<>();
        for (DataSnapshot s : mySaves.getChildren()) ids.add(s.getKey());
        return ids;
    }

    public static void toggle(String pid, boolean currentlySaved) {
        String uid = Likes.myUid();
        if (uid.isEmpty() || pid == null) return;
        if (currentlySaved) {
            FirebaseDatabase.getInstance().getReference("Saves").child(uid).child(pid).removeValue();
        } else {
            FirebaseDatabase.getInstance().getReference("Saves").child(uid).child(pid).setValue(true);
        }
    }
}
