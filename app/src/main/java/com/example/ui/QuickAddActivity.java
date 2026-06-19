package com.example.ui;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.R;
import com.example.data.AppDatabase;
import com.example.data.entity.Transaction;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.concurrent.Executors;

public class QuickAddActivity extends AppCompatActivity {

    private static final String[] TRANSACTION_CATEGORIES = {"Salary", "Food", "Rent", "Entertainment", "Utilities", "Other"};

    private TextView tvTitleType;
    private TextInputEditText etTitle;
    private TextInputEditText etAmount;
    private Spinner spinnerCategory;
    private TextInputEditText etDesc;
    private MaterialButton btnCancel;
    private MaterialButton btnSave;

    private int userId;
    private String transactionType = "EXPENSE"; // default value

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quick_add);

        // Retrieve session
        SharedPreferences preferences = getSharedPreferences("smart_tracker_prefs", Context.MODE_PRIVATE);
        userId = preferences.getInt("current_user_id", -1);

        if (userId == -1) {
            Toast.makeText(this, "Please log in first to use the Quick Add widget.", Toast.LENGTH_LONG).show();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        // Parse quick add type from intent
        if (getIntent() != null && getIntent().hasExtra("TX_TYPE")) {
            transactionType = getIntent().getStringExtra("TX_TYPE");
        }

        // Bind Views
        tvTitleType = findViewById(R.id.tv_title_type);
        etTitle = findViewById(R.id.et_quick_title);
        etAmount = findViewById(R.id.et_quick_amount);
        spinnerCategory = findViewById(R.id.spinner_quick_category);
        etDesc = findViewById(R.id.et_quick_desc);
        btnCancel = findViewById(R.id.btn_quick_cancel);
        btnSave = findViewById(R.id.btn_quick_save);

        // Populate Categories Spinner
        ArrayAdapter<String> categoriesAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, TRANSACTION_CATEGORIES);
        categoriesAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(categoriesAdapter);

        // Style the title based on type (INCOME or EXPENSE)
        if ("INCOME".equalsIgnoreCase(transactionType)) {
            tvTitleType.setText("Quick Add Income");
            tvTitleType.setTextColor(ContextCompat.getColor(this, R.color.income));
            btnSave.setBackgroundColor(ContextCompat.getColor(this, R.color.income));
            // default helper selection for Income is usually "Salary"
            spinnerCategory.setSelection(0);
        } else {
            tvTitleType.setText("Quick Add Expense");
            tvTitleType.setTextColor(ContextCompat.getColor(this, R.color.expense));
            btnSave.setBackgroundColor(ContextCompat.getColor(this, R.color.expense));
            // default helper selection for Expense is "Food" or similar
            spinnerCategory.setSelection(1);
        }

        // Set action click listeners
        btnCancel.setOnClickListener(v -> finish());

        btnSave.setOnClickListener(v -> saveTransaction());
    }

    private void saveTransaction() {
        String title = etTitle.getText().toString().trim();
        String amountStr = etAmount.getText().toString().trim();
        String category = spinnerCategory.getSelectedItem().toString();
        String desc = etDesc.getText().toString().trim();

        if (title.isEmpty()) {
            etTitle.setError("Title is required");
            etTitle.requestFocus();
            return;
        }

        if (amountStr.isEmpty()) {
            etAmount.setError("Amount is required");
            etAmount.requestFocus();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                etAmount.setError("Enter an amount greater than 0");
                etAmount.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            etAmount.setError("Invalid amount format");
            etAmount.requestFocus();
            return;
        }

        // Build and insert transaction asynchronously
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                Transaction transaction = new Transaction(
                        userId,
                        title,
                        amount,
                        transactionType.toUpperCase(),
                        category,
                        System.currentTimeMillis(),
                        desc
                );

                // Persist via direct access to AppDatabase in background
                AppDatabase.getInstance(QuickAddActivity.this).transactionDao().insert(transaction);

                // Run main thread completion
                runOnUiThread(() -> {
                    Toast.makeText(QuickAddActivity.this, "Transaction added successfully!", Toast.LENGTH_SHORT).show();
                    
                    // Push live widget broadcast refresh
                    QuickAddWidgetProvider.forceWidgetUpdate(QuickAddActivity.this);
                    
                    finish();
                });
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(QuickAddActivity.this, "Failed to save transaction.", Toast.LENGTH_SHORT).show());
            }
        });
    }
}
