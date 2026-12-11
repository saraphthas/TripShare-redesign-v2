package com.example.tripshare;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.text.format.DateUtils;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** NEW: small helpers shared by several screens. */
public final class TripShareUtils {

    private TripShareUtils() {
    }

    /**
     * FIX: the old code saved photos as PNG at quality 100, which can be several MB each.
     * This shrinks the photo so its longest side is at most maxSide pixels and saves it as JPEG.
     * Call this off the main thread.
     */
    public static byte[] compressImage(Context context, Uri uri, int maxSide, int quality) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap bitmap;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            bitmap = BitmapFactory.decodeStream(in, null, opts);
        }
        if (bitmap == null) throw new IOException("Could not read that photo");

        int longest = Math.max(bitmap.getWidth(), bitmap.getHeight());
        if (longest > maxSide) {
            float scale = (float) maxSide / longest;
            Bitmap scaled = Bitmap.createScaledBitmap(bitmap,
                    Math.round(bitmap.getWidth() * scale), Math.round(bitmap.getHeight() * scale), true);
            if (scaled != bitmap) bitmap.recycle();
            bitmap = scaled;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out);
        bitmap.recycle();
        return out.toByteArray();
    }

    /** "5 minutes ago", "Yesterday", etc. */
    public static CharSequence relativeTime(long millis) {
        if (millis <= 0) return "";
        return DateUtils.getRelativeTimeSpanString(millis, System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE);
    }

    public static String count(int n, String singular, String plural) {
        return n + " " + (n == 1 ? singular : plural);
    }

    public static void loadAvatar(ImageView view, String url) {
        if (url == null || url.isEmpty()) {
            view.setImageResource(R.drawable.baseline_person_24);
            return;
        }
        Glide.with(view).load(url).placeholder(R.drawable.baseline_person_24)
                .error(R.drawable.baseline_person_24).into(view);
    }

    public static void loadPhoto(ImageView view, String url) {
        Glide.with(view).load(url).placeholder(R.drawable.bg_image_placeholder).centerCrop().into(view);
    }

    /** Opens the Android share sheet for a post. */
    public static void sharePost(Context context, Post post) {
        StringBuilder text = new StringBuilder();
        text.append(post.title);
        if (!post.location.isEmpty()) text.append(" (").append(post.location).append(")");
        text.append("\n\n").append(post.description).append("\n\nShared from TripShare");
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, text.toString());
        context.startActivity(Intent.createChooser(send, "Share this trip"));
    }

    /**
     * FIX: every error used to say just "Failed" or "Error Occurred".
     * This turns Firebase errors into messages a user can act on.
     */
    public static String friendlyError(Exception e) {
        if (e instanceof FirebaseNetworkException) return "No internet connection. Check your connection and try again.";
        if (e instanceof FirebaseAuthInvalidUserException) return "No account found with that email.";
        if (e instanceof FirebaseAuthInvalidCredentialsException) return "That email or password is not right.";
        if (e instanceof FirebaseAuthUserCollisionException) return "An account with that email already exists. Try logging in.";
        if (e instanceof FirebaseAuthWeakPasswordException) return "Please choose a stronger password (at least 6 characters).";
        if (e != null && e.getMessage() != null) return e.getMessage();
        return "Something went wrong. Please try again.";
    }
}
