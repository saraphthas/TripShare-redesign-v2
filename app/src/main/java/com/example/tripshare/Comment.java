package com.example.tripshare;

import com.google.firebase.database.DataSnapshot;

/** NEW: one comment on a post, stored at Posts/{pid}/Comments/{cid}. */
public class Comment {
    public String uid;
    public String uname;
    public String udp;
    public String text;
    public long time;

    public static Comment fromSnapshot(DataSnapshot s) {
        Comment c = new Comment();
        c.uid = val(s, "uid");
        c.uname = val(s, "uname");
        c.udp = val(s, "udp");
        c.text = val(s, "comment");
        try {
            c.time = Long.parseLong(val(s, "ptime"));
        } catch (NumberFormatException e) {
            c.time = 0;
        }
        return c;
    }

    private static String val(DataSnapshot s, String key) {
        Object v = s.child(key).getValue();
        return v == null ? "" : String.valueOf(v);
    }
}
