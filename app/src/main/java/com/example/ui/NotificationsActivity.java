package com.example.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.R;
import com.example.data.dao.TransactionDao;
import com.example.data.entity.Budget;
import com.example.data.entity.NotificationItem;
import com.example.viewmodel.ExpenseViewModel;
import java.util.ArrayList;
import java.util.List;

public class NotificationsActivity extends AppCompatActivity {

    private ExpenseViewModel expenseViewModel;
    private List<Budget> mBudgets = new ArrayList<>();
    private List<TransactionDao.CategorySum> mCategorySums = new ArrayList<>();
    private NotificationsAdapter adapter;
    private RecyclerView rvNotifications;
    private LinearLayout layoutEmpty;

    private int userId = -1;
    private String username = "User";
    private String currency = "₹";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        // Retrieve user sessions
        SharedPreferences preferences = getSharedPreferences("smart_tracker_prefs", MODE_PRIVATE);
        userId = preferences.getInt("current_user_id", -1);
        username = preferences.getString("current_username", "User");
        currency = preferences.getString("currency_symbol", "₹");

        // Set up the toolbar with back-navigation action
        Toolbar toolbar = findViewById(R.id.toolbar_notifications);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        toolbar.setNavigationOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Return smoothly to the MainActivity dashboard
                finish();
            }
        });

        rvNotifications = findViewById(R.id.rv_notifications);
        layoutEmpty = findViewById(R.id.layout_notifications_empty);

        rvNotifications.setLayoutManager(new LinearLayoutManager(this));

        // Use ViewModel if userId is valid to reactively generate budget alerts
        if (userId != -1) {
            expenseViewModel = new ViewModelProvider(this).get(ExpenseViewModel.class);
            expenseViewModel.init(userId);

            // Observe budgets
            expenseViewModel.getAllBudgets().observe(this, new Observer<List<Budget>>() {
                @Override
                public void onChanged(List<Budget> budgets) {
                    if (budgets != null) {
                        mBudgets = budgets;
                        refreshNotifications();
                    }
                }
            });

            // Observe expense category sums
            expenseViewModel.getCategorySums().observe(this, new Observer<List<TransactionDao.CategorySum>>() {
                @Override
                public void onChanged(List<TransactionDao.CategorySum> sums) {
                    if (sums != null) {
                        mCategorySums = sums;
                        refreshNotifications();
                    }
                }
            });
        } else {
            refreshNotifications();
        }
    }

    private void refreshNotifications() {
        ArrayList<NotificationItem> notificationList = new ArrayList<>();
        boolean hasAlerts = false;

        // 1. Calculate budget critical and warning alerts
        if (mBudgets != null) {
            for (Budget b : mBudgets) {
                double spent = 0.0;
                if (mCategorySums != null) {
                    for (TransactionDao.CategorySum sum : mCategorySums) {
                        if (sum.category != null && sum.category.equalsIgnoreCase(b.getCategory())) {
                            spent = sum.total;
                            break;
                        }
                    }
                }

                double limit = b.getLimitAmount();
                if (spent > limit) {
                    hasAlerts = true;
                    double overage = spent - limit;
                    notificationList.add(new NotificationItem(
                        "Budget Broken: " + b.getCategory().toUpperCase(),
                        "🚨 CRITICAL: You have broken your budget ceiling! Over by " + currency + String.format("%.2f", overage) + " (Spent: " + currency + String.format("%.2f", spent) + " of " + currency + String.format("%.2f", limit) + " limit)",
                        "critical",
                        "🚨"
                    ));
                } else if (spent >= limit * 0.8) {
                    hasAlerts = true;
                    double percentage = (spent / limit) * 100;
                    notificationList.add(new NotificationItem(
                        "Approaching Limit: " + b.getCategory().toUpperCase(),
                        "⚠️ WARNING: Currently at " + String.format("%.1f%%", percentage) + " of your budget guidelines. Spent: " + currency + String.format("%.2f", spent) + " of " + currency + String.format("%.2f", limit) + " limit",
                        "warning",
                        "⚠️"
                    ));
                }
            }
        }

        // 2. Personal budget statuses if all is well
        if (!hasAlerts) {
            notificationList.add(new NotificationItem(
                "Excellent Budget Health",
                "💖 Brilliant work, " + username + "! Your budget bounds are fully safe, secure, and wonderfully optimized. You are managing your finances perfectly!",
                "status",
                "💖"
            ));
            notificationList.add(new NotificationItem(
                "Wallet Health 100%",
                "✨ 100% green and clean! No budget ceilings have been breached this cycle. Keep matching this incredible consistency!",
                "status",
                "✨"
            ));
        }

        // 3. Add insightful tips and strategies
        notificationList.add(new NotificationItem(
            "Expense Categorization Strategy",
            "💡 TIP: Categorizing expenses helps you get the most accurate insights in the 'Analytics' tab.",
            "tip",
            "💡"
        ));
        notificationList.add(new NotificationItem(
            "Effective Weekly Goals",
            "📈 TIP: Set small weekly goals rather than monthly ones to make saving easier.",
            "tip",
            "📈"
        ));
        notificationList.add(new NotificationItem(
            "Review Subscription services",
            "💡 TIP: Keep track of recurring subscriptions to eliminate unused services.",
            "tip",
            "💡"
        ));
        notificationList.add(new NotificationItem(
            "Optimizing Surplus Funds",
            "📈 TIP: Put surplus funds into a high-yield savings program.",
            "tip",
            "📈"
        ));

        if (notificationList.isEmpty()) {
            rvNotifications.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.VISIBLE);
        } else {
            rvNotifications.setVisibility(View.VISIBLE);
            layoutEmpty.setVisibility(View.GONE);
            adapter = new NotificationsAdapter(notificationList);
            rvNotifications.setAdapter(adapter);
        }
    }
}
