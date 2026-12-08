package com.streamix;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;

public class SettingsFragment extends Fragment {

    private SwitchCompat switchAutoResume, switchNotifications;
    private TextView btnBack;
    private SharedPreferences sharedPreferences;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        switchAutoResume = view.findViewById(R.id.switch_auto_resume);
        switchNotifications = view.findViewById(R.id.switch_notifications);
        btnBack = view.findViewById(R.id.btn_settings_back);

        sharedPreferences = requireActivity().getSharedPreferences("StreamixPrefs", Context.MODE_PRIVATE);

        // Load saved states
        switchAutoResume.setChecked(sharedPreferences.getBoolean("auto_resume", false));
        switchNotifications.setChecked(sharedPreferences.getBoolean("notifications", true));

        // Back Button Click Listener -> Return to Home and open Right Side Drawer
        btnBack.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new HomeFragment())
                    .commit();
            
            DrawerLayout drawerLayout = requireActivity().findViewById(R.id.drawer_layout);
            if (drawerLayout != null) {
                drawerLayout.openDrawer(GravityCompat.END);
            }
        });

        switchAutoResume.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean("auto_resume", isChecked).apply();
        });

        switchNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean("notifications", isChecked).apply();
        });

        return view;
    }
}