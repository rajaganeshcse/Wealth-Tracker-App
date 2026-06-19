package com.example.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.data.entity.User;
import com.example.databinding.ActivityLoginBinding;
import com.example.viewmodel.UserViewModel;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private UserViewModel userViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Session check: auto-login if user session exists in secure SharedPreferences
        SharedPreferences preferences = getSharedPreferences("smart_tracker_prefs", MODE_PRIVATE);
        if (preferences.contains("current_user_id")) {
            startActivity(new Intent(LoginActivity.this, MainActivity.class));
            finish();
            return;
        }

        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Display a dynamic, premium personal finance tip on each entrance
        String[] financialTips = {
            "Small leaks can sink a big ship. Track even minor expenses like coffee regularly!",
            "Did you know? You can now add transactions instantly from your home screen using our Quick-Add widget!",
            "Adhere to the 50/30/20 rule: Allocate 50% to needs, 30% to wants, and save 20%.",
            "Prepare for rainy days. Setting a monthly budget cap helps reduce impulsive spending.",
            "Budgeting isn't about restricting yourself—it's about giving your money a mission!"
        };
        int randomIndex = (int) (Math.random() * financialTips.length);
        binding.tvDynamicTip.setText(financialTips[randomIndex]);

        userViewModel = new ViewModelProvider(this).get(UserViewModel.class);

        binding.btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String name = binding.etName.getText().toString().trim();
                userViewModel.startSessionWithUsername(name);
            }
        });

        // Observe results from the ViewModel
        userViewModel.getLoginResult().observe(this, new Observer<User>() {
            @Override
            public void onChanged(User user) {
                if (user != null) {
                    // Cache session details
                    SharedPreferences.Editor editor = preferences.edit();
                    editor.putInt("current_user_id", user.getId());
                    editor.putString("current_username", user.getUsername());
                    editor.putString("current_email", user.getEmail());
                    editor.apply();

                    Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                    startActivity(intent);
                    finish();
                }
            }
        });

        userViewModel.getLoginError().observe(this, new Observer<String>() {
            @Override
            public void onChanged(String errorMsg) {
                if (errorMsg != null) {
                    Toast.makeText(LoginActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                }
            }
        });
    }
}
