package com.example.tripshare;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Hosts the five tabs.
 * CHANGED (v2): Home hides the toolbar (it has its own logo header). Home can open Explore
 * with a search already filled in, and the avatar on Home opens Profile.
 */
public class DashboardActivity extends AppCompatActivity {

    private BottomNavigationView navigationView;
    private MaterialToolbar toolbar;
    private String pendingQuery = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        navigationView = findViewById(R.id.navigation);
        navigationView.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                show(new HomeFragment(), null);
            } else if (id == R.id.nav_users) {
                Fragment explore = pendingQuery == null ? new UsersFragment() : UsersFragment.withQuery(pendingQuery);
                pendingQuery = null;
                show(explore, getString(R.string.nav_explore));
            } else if (id == R.id.nav_addblogs) {
                show(new AddBlogsFragment(), getString(R.string.new_post));
            } else if (id == R.id.nav_chat) {
                show(new ChatListFragment(), getString(R.string.nav_chats));
            } else if (id == R.id.nav_profile) {
                show(new ProfileFragment(), null);
            } else {
                return false;
            }
            return true;
        });

        if (savedInstanceState == null) {
            navigationView.setSelectedItemId(R.id.nav_home);
        }
    }

    /** title == null hides the toolbar (Home and Profile draw their own headers). */
    private void show(Fragment fragment, String title) {
        toolbar.setVisibility(title == null ? View.GONE : View.VISIBLE);
        if (title != null) toolbar.setTitle(title);
        getSupportFragmentManager().beginTransaction().replace(R.id.content, fragment).commit();
    }

    /** Called after a post is published, instead of restarting the whole activity. */
    public void goHome() {
        navigationView.setSelectedItemId(R.id.nav_home);
    }

    /** NEW (v2): open Explore, optionally searching for a place. */
    public void openExplore(String query) {
        pendingQuery = query;
        navigationView.setSelectedItemId(R.id.nav_users);
    }

    public void openProfile() {
        navigationView.setSelectedItemId(R.id.nav_profile);
    }
}
