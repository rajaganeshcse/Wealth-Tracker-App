package com.example.ui;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.R;
import com.example.data.entity.User;
import com.example.databinding.ActivitySettingsBinding;
import com.example.viewmodel.UserViewModel;

public class SettingsActivity extends AppCompatActivity {

    private ActivitySettingsBinding binding;
    private UserViewModel userViewModel;
    private int userId;
    private String username;
    private String email;
    private User currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SharedPreferences preferences = getSharedPreferences("smart_tracker_prefs", MODE_PRIVATE);
        boolean isNightMode = preferences.getBoolean("dark_mode", false);
        if (isNightMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }

        super.onCreate(savedInstanceState);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        binding.toolbar.setNavigationOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });

        userId = preferences.getInt("current_user_id", -1);
        username = preferences.getString("current_username", "User");
        email = preferences.getString("current_email", "");

        binding.etSettingsName.setText(username);
        binding.etSettingsEmail.setText(email);
        
        // Load Dark Mode switch state
        binding.switchDarkMode.setChecked(isNightMode);

        // Load Currency state
        String currency = preferences.getString("currency_symbol", "₹");
        switch (currency) {
            case "$":
                binding.rbUsd.setChecked(true);
                break;
            case "€":
                binding.rbEur.setChecked(true);
                break;
            case "£":
                binding.rbGbp.setChecked(true);
                break;
            case "₹":
                binding.rbInr.setChecked(true);
                break;
            case "¥":
                binding.rbJpy.setChecked(true);
                break;
            default:
                binding.rbInr.setChecked(true);
                break;
        }

        userViewModel = new ViewModelProvider(this).get(UserViewModel.class);
        
        // Observe user details from database
        if (userId != -1) {
            userViewModel.getUserById(userId).observe(this, new Observer<User>() {
                @Override
                public void onChanged(User user) {
                    if (user != null) {
                        currentUser = user;
                        binding.etSettingsName.setText(currentUser.getUsername());
                        binding.etSettingsEmail.setText(currentUser.getEmail());
                    }
                }
            });
        }

        binding.btnSaveSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveSettings();
            }
        });
    }

    private void saveSettings() {
        String newName = binding.etSettingsName.getText().toString().trim();
        if (newName.isEmpty()) {
            Toast.makeText(this, "Name cannot be empty.", Toast.LENGTH_SHORT).show();
            return;
        }

        String newEmail = binding.etSettingsEmail.getText().toString().trim();
        if (newEmail.isEmpty()) {
            Toast.makeText(this, "Email cannot be empty.", Toast.LENGTH_SHORT).show();
            return;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
            Toast.makeText(this, "Please enter a valid email address.", Toast.LENGTH_SHORT).show();
            return;
        }

        String chosenCurrency = "₹";
        int selectedId = binding.rgCurrency.getCheckedRadioButtonId();
        if (selectedId == R.id.rb_usd) {
            chosenCurrency = "$";
        } else if (selectedId == R.id.rb_eur) {
            chosenCurrency = "€";
        } else if (selectedId == R.id.rb_gbp) {
            chosenCurrency = "£";
        } else if (selectedId == R.id.rb_inr) {
            chosenCurrency = "₹";
        } else if (selectedId == R.id.rb_jpy) {
            chosenCurrency = "¥";
        }

        boolean enableDarkMode = binding.switchDarkMode.isChecked();

        // 1. Update SharedPreferences
        SharedPreferences preferences = getSharedPreferences("smart_tracker_prefs", MODE_PRIVATE);
        boolean currentDarkMode = preferences.getBoolean("dark_mode", false);
        
        SharedPreferences.Editor editor = preferences.edit();
        editor.putString("current_username", newName);
        editor.putString("current_email", newEmail);
        editor.putString("currency_symbol", chosenCurrency);
        editor.putBoolean("dark_mode", enableDarkMode);
        editor.apply();

        // 2. Update Room Database User profile
        if (currentUser != null) {
            currentUser.setUsername(newName);
            currentUser.setEmail(newEmail);
            userViewModel.updateUser(currentUser);
        } else if (userId != -1) {
            // Fallback in case observer hasn't loaded yet
            User updatedUser = new User(newName, newEmail, "password");
            updatedUser.setId(userId);
            userViewModel.updateUser(updatedUser);
        }

        Toast.makeText(this, "Settings saved successfully!", Toast.LENGTH_SHORT).show();

        // If dark mode preference changed, re-apply immediately
        if (enableDarkMode != currentDarkMode) {
            if (enableDarkMode) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            }
        }

        // Set result code so MainActivity can reload cleanly
        setResult(RESULT_OK);
        finish();
    }
}
