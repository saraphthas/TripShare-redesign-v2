package com.example.tripshare;

import com.google.firebase.database.DataSnapshot;

/**
 * NEW: one travel post. Built by hand from the database so that older posts
 * (which stored numbers as text, for example "plike": "0") still load safely.
 */
public class Post {
    public String pid;
    public String uid;
    public String uname;
    public String uemail;
    public String udp;
    public String title;
    public String location;
    public String description;
    public String image;
    public long time;
    public int commentCount;
    public String cost;      // NEW (v2): "Free", "$", "$$" or "$$$"
    public double lat, lng;  // NEW (v2): where the post is, for the map (0 if unknown)

    public static Post fromSnapshot(DataSnapshot s) {
        Post p = new Post();
        p.pid = s.getKey();
        p.uid = str(s, "uid");
        p.uname = str(s, "uname");
        p.uemail = str(s, "uemail");
        p.udp = str(s, "udp");
        p.title = str(s, "title");
        p.location = str(s, "plocation");
        p.description = str(s, "description");
        p.image = str(s, "uimage");
        try {
            p.time = Long.parseLong(str(s, "ptime"));
        } catch (NumberFormatException e) {
            p.time = 0;
        }
        p.commentCount = (int) s.child("Comments").getChildrenCount();
        p.cost = str(s, "pcost");
        p.lat = num(s, "plat");
        p.lng = num(s, "plng");
        return p;
    }

    /** Name to show for the author, never "null". */
    public String authorName() {
        if (uname != null && !uname.isEmpty()) return uname;
        if (uemail != null && !uemail.isEmpty()) return uemail;
        return "Traveller";
    }

    public boolean matches(String query) {
        if (query == null || query.trim().isEmpty()) return true;
        String q = query.trim().toLowerCase();
        return contains(location, q) || contains(title, q) || contains(description, q);
    }

    private static boolean contains(String field, String q) {
        return field != null && field.toLowerCase().contains(q);
    }

    private static double num(DataSnapshot s, String key) {
        Object v = s.child(key).getValue();
        if (v instanceof Number) return ((Number) v).doubleValue();
        try {
            return v == null ? 0 : Double.parseDouble(String.valueOf(v));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public boolean hasLocationPoint() {
        return lat != 0 || lng != 0;
    }

    /** "2 days ago · $$" */
    public String meta() {
        CharSequence when = TripShareUtils.relativeTime(time);
        if (cost == null || cost.isEmpty()) return String.valueOf(when);
        return when + " \u00B7 " + cost;
    }

    private static String str(DataSnapshot s, String key) {
        Object v = s.child(key).getValue();
        if (v == null) return "";
        String out = String.valueOf(v);
        return "null".equals(out) ? "" : out;
    }
}
