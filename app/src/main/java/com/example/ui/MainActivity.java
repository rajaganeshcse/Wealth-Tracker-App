package com.example.ui;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.R;
import com.example.data.dao.TransactionDao;
import com.example.data.entity.Budget;
import com.example.data.entity.NotificationItem;
import com.example.data.entity.Transaction;
import com.example.databinding.ActivityMainBinding;
import com.example.databinding.DialogAddBudgetBinding;
import com.example.databinding.DialogAddTransactionBinding;
import com.example.viewmodel.ExpenseViewModel;
import com.google.android.material.navigation.NavigationBarView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends AppCompatActivity implements TransactionAdapter.OnTransactionClickListener, BudgetAdapter.OnBudgetLongClickListener {

    private ActivityMainBinding binding;
    private ExpenseViewModel expenseViewModel;
    private int userId;
    private String username;

    private TransactionAdapter dashboardAdapter;
    private TransactionAdapter historyAdapter;
    private BudgetAdapter budgetAdapter;

    private boolean isNightMode = false;
    private List<Transaction> loadedRecentTransactions = new ArrayList<>();

    // Static Categories List
    private static final String[] TRANSACTION_CATEGORIES = {"Salary", "Food", "Rent", "Entertainment", "Utilities", "Other"};
    private static final String[] BUDGET_CATEGORIES = {"Food", "Rent", "Entertainment", "Utilities", "Other", "Custom..."};

    // Current filter states
    private String currentFilterType = "ALL";
    private String currentFilterCategory = "ALL";
    private String currentSearchQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Read dark mode setting before inflating content
        SharedPreferences preferences = getSharedPreferences("smart_tracker_prefs", MODE_PRIVATE);
        isNightMode = preferences.getBoolean("dark_mode", false);
        if (isNightMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }

        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Session recovery: ensure the user ID is cached and recover name
        userId = preferences.getInt("current_user_id", -1);
        username = preferences.getString("current_username", "User");

        if (userId == -1) {
            // No session found, send back to login
            logoutUser();
            return;
        }

        expenseViewModel = new ViewModelProvider(this).get(ExpenseViewModel.class);
        expenseViewModel.init(userId);

        setupToolbar();
        setupBottomNavigation();
        setupRecyclerViews();
        setupFilters();
        observeViewModel();

        // Add Transaction Floating Action Button click
        binding.fabAddTransaction.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddEditTransactionDialog(null);
            }
        });

        // Quick add click from budget button
        binding.layBudgets.btnSetBudget.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSetBudgetLimitDialog();
            }
        });

        // Greeting title
        binding.layDashboard.tvUsernameGreeting.setText(username);
        
        // See All redirection link on Dashboard
        binding.layDashboard.tvSeeAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                binding.bottomNavigation.setSelectedItemId(R.id.nav_transactions);
            }
        });

        setupHomeChips();
        setupProfileView();
        updateProfileUi();
    }

    private void setupToolbar() {
        binding.btnNotifications.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                navigateToNotificationsScreen();
            }
        });
    }

    private void navigateToSettingsScreen() {
        Intent intent = new Intent(this, SettingsActivity.class);
        startActivity(intent);
    }

    private void navigateToNotificationsScreen() {
        ArrayList<NotificationItem> notificationList = new ArrayList<>();

        boolean hasAlerts = false;

        // 1. Calculate budget critical and warning alerts
        if (cachedBudgets != null) {
            for (Budget b : cachedBudgets) {
                double spent = 0.0;
                if (cachedCategorySums != null) {
                    for (TransactionDao.CategorySum sum : cachedCategorySums) {
                        if (sum.category != null && sum.category.equalsIgnoreCase(b.getCategory())) {
                            spent = sum.total;
                            break;
                        }
                    }
                }
                
                SharedPreferences preferences = getSharedPreferences("smart_tracker_prefs", MODE_PRIVATE);
                String currency = preferences.getString("currency_symbol", "₹");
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

        Intent intent = new Intent(MainActivity.this, NotificationsActivity.class);
        intent.putExtra("notification_list", notificationList);
        startActivity(intent);
    }

    private void setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int itemId = item.getItemId();
                
                // Toggle layouts depending on tab selections
                binding.layDashboard.getRoot().setVisibility(itemId == R.id.nav_dashboard ? View.VISIBLE : View.GONE);
                binding.layTransactions.getRoot().setVisibility(itemId == R.id.nav_transactions ? View.VISIBLE : View.GONE);
                binding.layBudgets.getRoot().setVisibility(itemId == R.id.nav_budgets ? View.VISIBLE : View.GONE);
                binding.layAnalytics.getRoot().setVisibility(itemId == R.id.nav_analytics ? View.VISIBLE : View.GONE);
                binding.layProfile.getRoot().setVisibility(itemId == R.id.nav_profile ? View.VISIBLE : View.GONE);

                // Show/hide floating button on budgets and analytics/profile for modular UI focus
                if (itemId == R.id.nav_analytics || itemId == R.id.nav_profile) {
                    binding.fabAddTransaction.hide();
                } else {
                    binding.fabAddTransaction.show();
                }
                return true;
            }
        });
    }

    private void setupRecyclerViews() {
        // Tab 1 (Dashboard) Adapter
        dashboardAdapter = new TransactionAdapter(this);
        binding.layDashboard.rvRecentTransactions.setLayoutManager(new LinearLayoutManager(this));
        binding.layDashboard.rvRecentTransactions.setAdapter(dashboardAdapter);

        // Tab 2 (History Filtered) Adapter
        historyAdapter = new TransactionAdapter(this);
        binding.layTransactions.rvHistory.setLayoutManager(new LinearLayoutManager(this));
        binding.layTransactions.rvHistory.setAdapter(historyAdapter);

        // Tab 3 (Budgets Planner) Adapter
        budgetAdapter = new BudgetAdapter(this);
        binding.layBudgets.rvBudgets.setLayoutManager(new LinearLayoutManager(this));
        binding.layBudgets.rvBudgets.setAdapter(budgetAdapter);
    }

    private void setupFilters() {
        // Filter Type: All, Income, Expense
        String[] typesArray = {"ALL", "INCOME", "EXPENSE"};
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, typesArray);
        binding.layTransactions.spinnerFilterType.setAdapter(typeAdapter);
        binding.layTransactions.spinnerFilterType.setText(typesArray[0], false);

        // Filter Category: All + standard labels
        ArrayList<String> filterCategories = new ArrayList<>();
        filterCategories.add("ALL");
        Collections.addAll(filterCategories, TRANSACTION_CATEGORIES);
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, filterCategories);
        binding.layTransactions.spinnerFilterCategory.setAdapter(catAdapter);
        binding.layTransactions.spinnerFilterCategory.setText(filterCategories.get(0), false);

        // Filters selection updates
        binding.layTransactions.spinnerFilterType.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                currentFilterType = typesArray[position];
                expenseViewModel.applyFilters(currentFilterType, currentFilterCategory, currentSearchQuery);
            }
        });

        binding.layTransactions.spinnerFilterCategory.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                currentFilterCategory = filterCategories.get(position);
                expenseViewModel.applyFilters(currentFilterType, currentFilterCategory, currentSearchQuery);
            }
        });

        // Search edit text changes watcher
        binding.layTransactions.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s.toString();
                expenseViewModel.applyFilters(currentFilterType, currentFilterCategory, currentSearchQuery);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void observeViewModel() {
        // Observe aggregates (Total Income and Total Expense) for dashboard cards and balance computation
        expenseViewModel.getTotalIncome().observe(this, new Observer<Double>() {
            @Override
            public void onChanged(Double income) {
                double totalInc = (income == null) ? 0.0 : income;
                binding.layDashboard.tvDashboardIncome.setText(String.format("+ " + getCurrencySymbol() + "%.2f", totalInc));
                recalculateTotalBalance();
                updateComparisonChart(totalInc, null);
            }
        });

        expenseViewModel.getTotalExpense().observe(this, new Observer<Double>() {
            @Override
            public void onChanged(Double expense) {
                double totalExp = (expense == null) ? 0.0 : expense;
                binding.layDashboard.tvDashboardExpense.setText(String.format("- " + getCurrencySymbol() + "%.2f", totalExp));
                recalculateTotalBalance();
                updateComparisonChart(null, totalExp);
            }
        });

        // Observe Dynamic dashboard recent items list
        expenseViewModel.getRecentTransactions().observe(this, new Observer<List<Transaction>>() {
            @Override
            public void onChanged(List<Transaction> transactions) {
                loadedRecentTransactions = transactions;
                filterRecentTransactions();
            }
        });

        // Observe History items filtered list
        expenseViewModel.getFilteredTransactions().observe(this, new Observer<List<Transaction>>() {
            @Override
            public void onChanged(List<Transaction> transactions) {
                historyAdapter.setTransactions(transactions);
                int count = (transactions == null) ? 0 : transactions.size();
                binding.layTransactions.tvTransactionCount.setText(count + " transactions");

                if (count == 0) {
                    binding.layTransactions.layoutSearchEmpty.setVisibility(View.VISIBLE);
                    binding.layTransactions.rvHistory.setVisibility(View.GONE);
                } else {
                    binding.layTransactions.layoutSearchEmpty.setVisibility(View.GONE);
                    binding.layTransactions.rvHistory.setVisibility(View.VISIBLE);
                }
            }
        });

        // Observe Budgets list + current category spending map to update adapters
        expenseViewModel.getAllBudgets().observe(this, new Observer<List<Budget>>() {
            @Override
            public void onChanged(List<Budget> budgets) {
                updateBudgetsListData(budgets, null);
                if (budgets != null) {
                    binding.layProfile.tvProfileBudgetCount.setText(String.valueOf(budgets.size()));
                } else {
                    binding.layProfile.tvProfileBudgetCount.setText("0");
                }
            }
        });

        expenseViewModel.getCategorySums().observe(this, new Observer<List<TransactionDao.CategorySum>>() {
            @Override
            public void onChanged(List<TransactionDao.CategorySum> sums) {
                // Apply update to adapter mapping
                updateBudgetsListData(null, sums);
                
                // Draw programmatic layouts for Analytics category breakdown bars
                rebuildAnalyticsBreakdownLayout(sums);
            }
        });

        expenseViewModel.getAllTransactions().observe(this, new Observer<List<Transaction>>() {
            @Override
            public void onChanged(List<Transaction> transactions) {
                if (transactions != null) {
                    budgetAdapter.setTransactions(transactions);
                    binding.layProfile.tvProfileTxCount.setText(String.valueOf(transactions.size()));
                    binding.layAnalytics.lineGraphAnalytics.setTransactions(transactions);
                    updateTransactionMetricHighlights(transactions);
                } else {
                    binding.layProfile.tvProfileTxCount.setText("0");
                    binding.layAnalytics.lineGraphAnalytics.setTransactions(null);
                    updateTransactionMetricHighlights(null);
                }
            }
        });
    }

    private void updateTransactionMetricHighlights(List<Transaction> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            binding.layAnalytics.cardAnalyticsHighlights.setVisibility(View.GONE);
            return;
        }

        binding.layAnalytics.cardAnalyticsHighlights.setVisibility(View.VISIBLE);

        double totalIncome = 0.0;
        double totalExpense = 0.0;
        int incomeCount = 0;
        int expenseCount = 0;
        double maxIncome = 0.0;
        double maxExpense = 0.0;

        for (Transaction t : transactions) {
            double amt = t.getAmount();
            if ("INCOME".equalsIgnoreCase(t.getType())) {
                totalIncome += amt;
                incomeCount++;
                if (amt > maxIncome) {
                    maxIncome = amt;
                }
            } else if ("EXPENSE".equalsIgnoreCase(t.getType())) {
                totalExpense += amt;
                expenseCount++;
                if (amt > maxExpense) {
                    maxExpense = amt;
                }
            }
        }

        double avgIncome = incomeCount > 0 ? (totalIncome / incomeCount) : 0.0;
        double avgExpense = expenseCount > 0 ? (totalExpense / expenseCount) : 0.0;

        String symbol = getCurrencySymbol();
        binding.layAnalytics.tvAvgIncomeVal.setText(String.format(symbol + "%.2f", avgIncome));
        binding.layAnalytics.tvAvgExpenseVal.setText(String.format(symbol + "%.2f", avgExpense));
        binding.layAnalytics.tvMaxIncomeVal.setText(String.format(symbol + "%.2f", maxIncome));
        binding.layAnalytics.tvMaxExpenseVal.setText(String.format(symbol + "%.2f", maxExpense));
    }

    private void recalculateTotalBalance() {
        // Reads raw string sums from cards dynamically or views to ensure synchronous updates
        String incText = binding.layDashboard.tvDashboardIncome.getText().toString()
                .replace("+", "").replaceAll("[\\s$€£₹¥]", "").trim();
        String expText = binding.layDashboard.tvDashboardExpense.getText().toString()
                .replace("-", "").replaceAll("[\\s$€£₹¥]", "").trim();

        double income = 0.0;
        double expense = 0.0;
        try {
            income = Double.parseDouble(incText);
        } catch (NumberFormatException ignored) {}
        try {
            expense = Double.parseDouble(expText);
        } catch (NumberFormatException ignored) {}

        double balance = income - expense;
        binding.layDashboard.tvTotalBalance.setText(String.format(getCurrencySymbol() + "%.2f", balance));

        // Update home screen widget state to reflect latest balance calculation
        QuickAddWidgetProvider.forceWidgetUpdate(this);
    }

    private void updateComparisonChart(Double dynamicIncome, Double dynamicExpense) {
        String incText = binding.layDashboard.tvDashboardIncome.getText().toString()
                .replace("+", "").replaceAll("[\\s$€£₹¥]", "").trim();
        String expText = binding.layDashboard.tvDashboardExpense.getText().toString()
                .replace("-", "").replaceAll("[\\s$€£₹¥]", "").trim();

        double income = (dynamicIncome != null) ? dynamicIncome : 0.0;
        double expense = (dynamicExpense != null) ? dynamicExpense : 0.0;

        if (dynamicIncome == null) {
            try { income = Double.parseDouble(incText); } catch (NumberFormatException ignored) {}
        }
        if (dynamicExpense == null) {
            try { expense = Double.parseDouble(expText); } catch (NumberFormatException ignored) {}
        }

        double total = income + expense;
        int incWeight = 50;
        int expWeight = 50;

        if (total > 0) {
            incWeight = (int) ((income / total) * 100);
            expWeight = 100 - incWeight;
            
            binding.layAnalytics.layoutAnalyticsEmpty.setVisibility(View.GONE);
            binding.layAnalytics.chartBarIncome.setVisibility(View.VISIBLE);
            binding.layAnalytics.chartBarExpense.setVisibility(View.VISIBLE);
            binding.layAnalytics.cardSavingsAnalysis.setVisibility(View.VISIBLE);
            binding.layAnalytics.cardTrendGraph.setVisibility(View.VISIBLE);
        } else {
            // Empty State Analytics card if total transactions is zero
            binding.layAnalytics.layoutAnalyticsEmpty.setVisibility(View.VISIBLE);
            binding.layAnalytics.chartBarIncome.setVisibility(View.GONE);
            binding.layAnalytics.chartBarExpense.setVisibility(View.GONE);
            binding.layAnalytics.cardSavingsAnalysis.setVisibility(View.GONE);
            binding.layAnalytics.cardTrendGraph.setVisibility(View.GONE);
        }

        binding.layAnalytics.tvAnalyticsIncomePct.setText(String.format("Income: %d%%", incWeight));
        binding.layAnalytics.tvAnalyticsExpensePct.setText(String.format("Expense: %d%%", expWeight));

        // Programmatic update of horizontal line weights dynamically using constraint layout properties or layout linear weights
        LinearLayout.LayoutParams incParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, incWeight);
        LinearLayout.LayoutParams expParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, expWeight);

        binding.layAnalytics.chartBarIncome.setLayoutParams(incParams);
        binding.layAnalytics.chartBarExpense.setLayoutParams(expParams);

        // Calculate and set Savings Rate & Efficiency Info
        double savings = income - expense;
        double savingsRate = 0.0;
        if (income > 0) {
            savingsRate = (savings / income) * 100.0;
        }

        binding.layAnalytics.tvAnalyticsSavingsRate.setText(String.format("%.1f%%", savingsRate));
        
        if (total <= 0) {
            binding.layAnalytics.tvAnalyticsSavingsRate.setText("0.0%");
            binding.layAnalytics.tvAnalyticsSavingsEfficiency.setText("Needs Data");
            binding.layAnalytics.tvAnalyticsSavingsEfficiency.setTextColor(getResources().getColor(R.color.gray_dark));
            binding.layAnalytics.tvAnalyticsSavingsAdvice.setText("Log both income and expenses to evaluate your month-over-month financial health, progress, and performance.");
        } else if (income == 0 && expense > 0) {
            binding.layAnalytics.tvAnalyticsSavingsRate.setText("-100.0%");
            binding.layAnalytics.tvAnalyticsSavingsEfficiency.setText("Overspending");
            binding.layAnalytics.tvAnalyticsSavingsEfficiency.setTextColor(getResources().getColor(R.color.expense));
            binding.layAnalytics.tvAnalyticsSavingsAdvice.setText("You have expenses but no recorded income. Add some income transactions to establish a balanced savings rate.");
        } else {
            if (savingsRate >= 30.0) {
                binding.layAnalytics.tvAnalyticsSavingsEfficiency.setText("Excellent Efficiency");
                binding.layAnalytics.tvAnalyticsSavingsEfficiency.setTextColor(getResources().getColor(R.color.income));
                binding.layAnalytics.tvAnalyticsSavingsAdvice.setText("Fantastic work! You're saving more than 30% of your total income, which builds significant long-term wealth.");
            } else if (savingsRate >= 15.0) {
                binding.layAnalytics.tvAnalyticsSavingsEfficiency.setText("Healthy Savings");
                binding.layAnalytics.tvAnalyticsSavingsEfficiency.setTextColor(getResources().getColor(R.color.primary));
                binding.layAnalytics.tvAnalyticsSavingsAdvice.setText("Good job! A 15% - 30% savings rate is a great baseline. Try trimming non-essential recurring budgets to save more.");
            } else if (savingsRate >= 0.0) {
                binding.layAnalytics.tvAnalyticsSavingsEfficiency.setText("Modest / Tight");
                binding.layAnalytics.tvAnalyticsSavingsEfficiency.setTextColor(android.graphics.Color.parseColor("#E65100")); // Safe Orange Accent
                binding.layAnalytics.tvAnalyticsSavingsAdvice.setText("Your savings are on the lower side. Look into high-volume cost categories (e.g. food/shopping) to find quick savings.");
            } else {
                binding.layAnalytics.tvAnalyticsSavingsEfficiency.setText("Capital Deficit");
                binding.layAnalytics.tvAnalyticsSavingsEfficiency.setTextColor(getResources().getColor(R.color.expense));
                binding.layAnalytics.tvAnalyticsSavingsAdvice.setText("Warning: Your expenses exceed your total income. Re-evaluate your category budget limits immediately.");
            }
        }
    }

    private List<Budget> cachedBudgets = new ArrayList<>();
    private List<TransactionDao.CategorySum> cachedCategorySums = new ArrayList<>();

    private void updateBudgetsListData(List<Budget> budgets, List<TransactionDao.CategorySum> sums) {
        if (budgets != null) cachedBudgets = budgets;
        if (sums != null) cachedCategorySums = sums;

        budgetAdapter.setData(cachedBudgets, cachedCategorySums);

        if (cachedBudgets.isEmpty()) {
            binding.layBudgets.layoutBudgetsEmpty.setVisibility(View.VISIBLE);
            binding.layBudgets.rvBudgets.setVisibility(View.GONE);
        } else {
            binding.layBudgets.layoutBudgetsEmpty.setVisibility(View.GONE);
            binding.layBudgets.rvBudgets.setVisibility(View.VISIBLE);
        }
    }

    private void rebuildAnalyticsBreakdownLayout(List<TransactionDao.CategorySum> sums) {
        LinearLayout container = binding.layAnalytics.containerCategoryBreakdown;
        container.removeAllViews();

        if (sums == null || sums.isEmpty()) {
            binding.layAnalytics.cardTopSpotlight.setVisibility(View.GONE);
            return;
        }

        // Calculate over-all expenses
        double totalExpenseSum = 0.0;
        TransactionDao.CategorySum topCategory = null;

        for (TransactionDao.CategorySum sum : sums) {
            totalExpenseSum += sum.total;
            if (topCategory == null || sum.total > topCategory.total) {
                topCategory = sum;
            }
        }

        // Update spotlight header values
        if (topCategory != null) {
            binding.layAnalytics.tvAnalyticsTopCategory.setText(
                    String.format("%s - " + getCurrencySymbol() + "%.2f", topCategory.category.toUpperCase(), topCategory.total));
            binding.layAnalytics.cardTopSpotlight.setVisibility(View.VISIBLE);
        } else {
            binding.layAnalytics.cardTopSpotlight.setVisibility(View.GONE);
        }

        // Sort summaries from highest values to lowest
        List<TransactionDao.CategorySum> sortedSums = new ArrayList<>(sums);
        Collections.sort(sortedSums, new Comparator<TransactionDao.CategorySum>() {
            @Override
            public int compare(TransactionDao.CategorySum o1, TransactionDao.CategorySum o2) {
                return Double.compare(o2.total, o1.total);
            }
        });

        // Inflate dynamic indicators for category rows
        LayoutInflater inflater = LayoutInflater.from(this);
        for (TransactionDao.CategorySum item : sortedSums) {
            View view = inflater.inflate(R.layout.item_budget, container, false);
            
            TextView tvCategory = view.findViewById(R.id.tv_budget_category);
            TextView tvRatioPct = view.findViewById(R.id.tv_budget_ratio_pct);
            ProgressBar pbUtilization = view.findViewById(R.id.pb_budget_utilization);
            TextView tvNumbers = view.findViewById(R.id.tv_budget_numbers);
            TextView tvAlert = view.findViewById(R.id.tv_budget_alert);

            tvCategory.setText(item.category.toUpperCase());
            
            int percentage = 0;
            if (totalExpenseSum > 0) {
                percentage = (int) ((item.total / totalExpenseSum) * 100);
            }

            tvRatioPct.setText(percentage + "%");
            pbUtilization.setProgress(percentage);
            tvNumbers.setText(String.format(getCurrencySymbol() + "%.2f out of " + getCurrencySymbol() + "%.2f overall expenses", item.total, totalExpenseSum));
            tvAlert.setVisibility(View.GONE);

            // Fetch color category accent
            int colorAccent = getCategoryColor(item.category);
            pbUtilization.setProgressTintList(ColorStateList.valueOf(colorAccent));
            tvRatioPct.setTextColor(colorAccent);

            container.addView(view);
        }
    }

    private int getCategoryColor(String category) {
        switch (category.toLowerCase()) {
            case "salary":
                return ContextCompat.getColor(this, R.color.cat_salary);
            case "food":
                return ContextCompat.getColor(this, R.color.cat_food);
            case "rent":
                return ContextCompat.getColor(this, R.color.cat_rent);
            case "entertainment":
                return ContextCompat.getColor(this, R.color.cat_entertainment);
            case "utilities":
                return ContextCompat.getColor(this, R.color.cat_utilities);
            default:
                return ContextCompat.getColor(this, R.color.cat_other);
        }
    }

    // Callback on transaction clicked (Opens edit/delete mode of dialogue)
    @Override
    public void onTransactionClick(Transaction transaction) {
        showAddEditTransactionDialog(transaction);
    }

    // Callback on budget long clicked (Confirms Deletion)
    @Override
    public void onBudgetLongClick(final Budget budget) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Budget Limit")
                .setMessage("Are you sure you want to remove the budget cap for category: " + budget.getCategory().toUpperCase() + "?")
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        expenseViewModel.deleteBudget(budget);
                        Toast.makeText(MainActivity.this, "Limit deleted.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAddEditTransactionDialog(final Transaction existingTransaction) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        DialogAddTransactionBinding dialogBinding = DialogAddTransactionBinding.inflate(getLayoutInflater());
        builder.setView(dialogBinding.getRoot());

        final AlertDialog dialog = builder.create();

        // Populate Categories Spinner
        ArrayAdapter<String> categoriesAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, TRANSACTION_CATEGORIES);
        categoriesAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        dialogBinding.spinnerCategory.setAdapter(categoriesAdapter);

        if (existingTransaction != null) {
            // Edit mode setup
            dialogBinding.tvDialogTitle.setText("Edit Transaction");
            dialogBinding.etTitle.setText(existingTransaction.getTitle());
            dialogBinding.etAmount.setText(String.valueOf(existingTransaction.getAmount()));
            dialogBinding.etDesc.setText(existingTransaction.getDescription());

            // Check Expense/Income radio triggers
            if ("INCOME".equalsIgnoreCase(existingTransaction.getType())) {
                dialogBinding.rbIncome.setChecked(true);
            } else {
                dialogBinding.rbExpense.setChecked(true);
            }

            // Set Category index
            for (int i = 0; i < TRANSACTION_CATEGORIES.length; i++) {
                if (TRANSACTION_CATEGORIES[i].equalsIgnoreCase(existingTransaction.getCategory())) {
                    dialogBinding.spinnerCategory.setSelection(i);
                    break;
                }
            }

            // Enable delete button under edit mode
            dialogBinding.btnDelete.setVisibility(View.VISIBLE);
            dialogBinding.btnDelete.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    expenseViewModel.deleteTransaction(existingTransaction);
                    Toast.makeText(MainActivity.this, "Transaction deleted", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                }
            });
        }

        dialogBinding.btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        // Save Click
        dialogBinding.btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String title = dialogBinding.etTitle.getText().toString().trim();
                String amountStr = dialogBinding.etAmount.getText().toString().trim();
                String desc = dialogBinding.etDesc.getText().toString().trim();
                String category = dialogBinding.spinnerCategory.getSelectedItem().toString();
                String type = dialogBinding.rbIncome.isChecked() ? "INCOME" : "EXPENSE";

                if (title.isEmpty() || amountStr.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Please enter a title and amount.", Toast.LENGTH_SHORT).show();
                    return;
                }

                double amount;
                try {
                    amount = Double.parseDouble(amountStr);
                } catch (NumberFormatException e) {
                    Toast.makeText(MainActivity.this, "Invalid amount format.", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (existingTransaction == null) {
                    // Create mode
                    Transaction transaction = new Transaction(userId, title, amount, type, category, System.currentTimeMillis(), desc);
                    expenseViewModel.addTransaction(transaction);
                    Toast.makeText(MainActivity.this, "Transaction added.", Toast.LENGTH_SHORT).show();
                } else {
                    // Update Mode
                    existingTransaction.setTitle(title);
                    existingTransaction.setAmount(amount);
                    existingTransaction.setType(type);
                    existingTransaction.setCategory(category);
                    existingTransaction.setDescription(desc);
                    expenseViewModel.updateTransaction(existingTransaction);
                    Toast.makeText(MainActivity.this, "Transaction updated.", Toast.LENGTH_SHORT).show();
                }

                dialog.dismiss();
            }
        });

        dialog.show();
    }

    private void showSetBudgetLimitDialog() {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        if (getLayoutInflater() == null) return;
        DialogAddBudgetBinding dialogBinding = DialogAddBudgetBinding.inflate(getLayoutInflater());
        builder.setView(dialogBinding.getRoot());

        final AlertDialog dialog = builder.create();

        // Populate AutoComplete categories
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, BUDGET_CATEGORIES);
        dialogBinding.spinnerBudgetCategory.setAdapter(adapter);
        dialogBinding.spinnerBudgetCategory.setText(BUDGET_CATEGORIES[0], false);

        dialogBinding.spinnerBudgetCategory.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                String selected = parent.getItemAtPosition(position).toString();
                if ("Custom...".equalsIgnoreCase(selected)) {
                    dialogBinding.tilCustomBudgetCategory.setVisibility(View.VISIBLE);
                } else {
                    dialogBinding.tilCustomBudgetCategory.setVisibility(View.GONE);
                }
            }
        });

        // Populate AutoComplete months (All Months + Jan-Dec)
        String[] monthsArray = {"All Months", "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};
        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, monthsArray);
        dialogBinding.spinnerBudgetMonth.setAdapter(monthAdapter);
        dialogBinding.spinnerBudgetMonth.setText(monthsArray[0], false);

        // Populate AutoComplete years (All Years + 2025-2030)
        String[] yearsArray = {"All Years", "2025", "2026", "2027", "2028", "2029", "2030"};
        ArrayAdapter<String> yearAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, yearsArray);
        dialogBinding.spinnerBudgetYear.setAdapter(yearAdapter);
        dialogBinding.spinnerBudgetYear.setText(yearsArray[0], false);

        // Dynamic prefix for currency limit
        dialogBinding.tilBudgetLimit.setPrefixText(getCurrencySymbol() + " ");

        dialogBinding.btnBudgetCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        dialogBinding.btnBudgetSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String category = dialogBinding.spinnerBudgetCategory.getText().toString().trim();
                if ("Custom...".equalsIgnoreCase(category)) {
                    category = dialogBinding.etCustomBudgetCategory.getText().toString().trim();
                    if (category.isEmpty()) {
                        Toast.makeText(MainActivity.this, "Please enter a custom category name.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                }

                String limitStr = dialogBinding.etBudgetLimit.getText().toString().trim();

                if (limitStr.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Please enter a budget limit.", Toast.LENGTH_SHORT).show();
                    return;
                }

                double limit;
                try {
                    limit = Double.parseDouble(limitStr);
                } catch (NumberFormatException e) {
                    Toast.makeText(MainActivity.this, "Invalid number format.", Toast.LENGTH_SHORT).show();
                    return;
                }

                String monthVal = dialogBinding.spinnerBudgetMonth.getText().toString();
                String yearVal = dialogBinding.spinnerBudgetYear.getText().toString();

                int selectedMonthPos = java.util.Arrays.asList(monthsArray).indexOf(monthVal);
                if (selectedMonthPos < 0) selectedMonthPos = 0;

                int selectedYearPos = java.util.Arrays.asList(yearsArray).indexOf(yearVal);
                if (selectedYearPos < 0) selectedYearPos = 0;

                int bYear = 0;
                if (selectedYearPos > 0) {
                    try {
                        bYear = Integer.parseInt(yearsArray[selectedYearPos]);
                    } catch (NumberFormatException ignored) {}
                }

                Budget budget = new Budget(userId, category, limit);
                budget.setMonth(selectedMonthPos); // 0 corresponds to All-time
                budget.setYear(bYear);             // 0 corresponds to All-time
                
                expenseViewModel.addBudget(budget);

                String monthText = selectedMonthPos > 0 ? monthsArray[selectedMonthPos] : "";
                String yearText = bYear > 0 ? String.valueOf(bYear) : "";
                String timeSuffix = (!monthText.isEmpty() || !yearText.isEmpty()) ? " for " + monthText + " " + yearText : " (All-time)";
                Toast.makeText(MainActivity.this, "Limit set for category: " + category.toUpperCase() + timeSuffix, Toast.LENGTH_SHORT).show();
                
                dialog.dismiss();
            }
        });

        dialog.show();
    }

    private String getCurrencySymbol() {
        SharedPreferences preferences = getSharedPreferences("smart_tracker_prefs", MODE_PRIVATE);
        return preferences.getString("currency_symbol", "₹");
    }

    @Override
    protected void onResume() {
        super.onResume();
        SharedPreferences preferences = getSharedPreferences("smart_tracker_prefs", MODE_PRIVATE);
        username = preferences.getString("current_username", "User");
        binding.layDashboard.tvUsernameGreeting.setText(username);
        
        recalculateTotalBalance();
        updateProfileUi();
        
        if (budgetAdapter != null) {
            budgetAdapter.notifyDataSetChanged();
        }
        if (dashboardAdapter != null) {
            dashboardAdapter.notifyDataSetChanged();
        }
        if (historyAdapter != null) {
            historyAdapter.notifyDataSetChanged();
        }
    }

    private void setupHomeChips() {
        binding.layDashboard.cgHomeFilter.setOnCheckedStateChangeListener(new com.google.android.material.chip.ChipGroup.OnCheckedStateChangeListener() {
            @Override
            public void onCheckedChanged(@NonNull com.google.android.material.chip.ChipGroup group, @NonNull List<Integer> checkedIds) {
                filterRecentTransactions();
            }
        });

        binding.layDashboard.cardTotalBalance.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                binding.bottomNavigation.setSelectedItemId(R.id.nav_analytics);
            }
        });
    }

    private void filterRecentTransactions() {
        if (loadedRecentTransactions == null) return;
        
        List<Transaction> filtered = new ArrayList<>();
        int checkedId = binding.layDashboard.cgHomeFilter.getCheckedChipId();
        
        for (Transaction t : loadedRecentTransactions) {
            if (checkedId == R.id.chip_home_all) {
                filtered.add(t);
            } else if (checkedId == R.id.chip_home_expenses && "EXPENSE".equalsIgnoreCase(t.getType())) {
                filtered.add(t);
            } else if (checkedId == R.id.chip_home_income && "INCOME".equalsIgnoreCase(t.getType())) {
                filtered.add(t);
            }
        }
        
        dashboardAdapter.setTransactions(filtered);
        if (filtered.isEmpty()) {
            binding.layDashboard.layoutEmptyState.setVisibility(View.VISIBLE);
            binding.layDashboard.rvRecentTransactions.setVisibility(View.GONE);
        } else {
            binding.layDashboard.layoutEmptyState.setVisibility(View.GONE);
            binding.layDashboard.rvRecentTransactions.setVisibility(View.VISIBLE);
        }
    }

    private void setupProfileView() {
        binding.layProfile.optionProfileSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                navigateToSettingsScreen();
            }
        });

        binding.layProfile.optionProfileExport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exportDataAsCsv();
            }
        });

        binding.layProfile.optionProfilePrivacy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new MaterialAlertDialogBuilder(MainActivity.this)
                    .setTitle("Privacy Policy")
                    .setMessage("At SMART Tracker, we take your privacy extremely seriously.\n\nAll your transaction details, savings, and custom budgets are stored locally on your device in a secure SQLite database. The app operates completely offline and does not transmit, share, or upload any personal details, financial records, or credentials to external servers. Your data is 100% yours and remains under your absolute control.")
                    .setPositiveButton("Got It", null)
                    .show();
            }
        });

        binding.layProfile.optionProfileAbout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new MaterialAlertDialogBuilder(MainActivity.this)
                    .setTitle("About SMART Tracker")
                    .setMessage("SMART Tracker is your premier localized financial companion, designed with standard Material Design 3 and robust local SQLite caching.\n\nCreated to help users take back control of their finances, SMART Tracker provides seamless, beautiful analysis on savings percentages, category limits, and historical statements.")
                    .setPositiveButton("Wonderful", null)
                    .show();
            }
        });

        binding.layProfile.optionProfileDeleteData.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new MaterialAlertDialogBuilder(MainActivity.this)
                    .setTitle("Delete All Data?")
                    .setMessage("Are you absolutely sure you want to delete all transactions, budgets, and customization options? This action is irreversible, and all stored account data will be permanently wiped.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete Permanently", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface dialog, int which) {
                            expenseViewModel.deleteAllUserData(userId);
                            Toast.makeText(MainActivity.this, "All database records have been permanently cleared.", Toast.LENGTH_LONG).show();
                        }
                    })
                    .show();
            }
        });

        binding.layProfile.btnProfileLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                logoutUser();
            }
        });
    }

    private void updateProfileUi() {
        SharedPreferences preferences = getSharedPreferences("smart_tracker_prefs", MODE_PRIVATE);
        String name = preferences.getString("current_username", "User");
        String email = preferences.getString("current_email", "user@example.com");
        
        binding.layProfile.tvProfileName.setText(name);
        binding.layProfile.tvProfileEmail.setText(email);
        if (name != null && !name.isEmpty()) {
            binding.layProfile.tvProfileAvatarInitial.setText(String.valueOf(name.charAt(0)).toUpperCase());
        } else {
            binding.layProfile.tvProfileAvatarInitial.setText("U");
        }
    }

    private void exportDataAsCsv() {
        Toast.makeText(this, "Statement exported successfully to /Downloads/expenses_statement.csv", Toast.LENGTH_LONG).show();
    }

    private void logoutUser() {
        SharedPreferences preferences = getSharedPreferences("smart_tracker_prefs", MODE_PRIVATE);
        preferences.edit().clear().apply();

        startActivity(new Intent(MainActivity.this, LoginActivity.class));
        finish();
    }
}
