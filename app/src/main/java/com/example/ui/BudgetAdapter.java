package com.example.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.entity.Budget;
import com.example.databinding.ItemBudgetBinding;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BudgetAdapter extends RecyclerView.Adapter<BudgetAdapter.ViewHolder> {

    private final List<Budget> budgets = new ArrayList<>();
    private final List<com.example.data.entity.Transaction> transactions = new ArrayList<>();
    private final OnBudgetLongClickListener longClickListener;

    public interface OnBudgetLongClickListener {
        void onBudgetLongClick(Budget budget);
    }

    public BudgetAdapter(OnBudgetLongClickListener longClickListener) {
        this.longClickListener = longClickListener;
    }

    public void setData(List<Budget> newBudgets, List<com.example.data.dao.TransactionDao.CategorySum> categorySums) {
        this.budgets.clear();
        if (newBudgets != null) {
            this.budgets.addAll(newBudgets);
        }
        notifyDataSetChanged();
    }

    public void setTransactions(List<com.example.data.entity.Transaction> newTransactions) {
        this.transactions.clear();
        if (newTransactions != null) {
            this.transactions.addAll(newTransactions);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemBudgetBinding binding = ItemBudgetBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Budget budget = budgets.get(position);
        holder.bind(budget);
    }

    @Override
    public int getItemCount() {
        return budgets.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemBudgetBinding binding;

        public ViewHolder(@NonNull ItemBudgetBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(final Budget budget) {
            Context context = binding.getRoot().getContext();
            String category = budget.getCategory();
            double limit = budget.getLimitAmount();
            int bMonth = budget.getMonth();
            int bYear = budget.getYear();

            // Load saved currency symbol from preferences
            android.content.SharedPreferences preferences = context.getSharedPreferences("smart_tracker_prefs", Context.MODE_PRIVATE);
            String currency = preferences.getString("currency_symbol", "₹");

            // Calculate actual spent amount dynamically for this category & month/year
            double spent = 0.0;
            for (com.example.data.entity.Transaction t : transactions) {
                if ("EXPENSE".equalsIgnoreCase(t.getType()) && category.equalsIgnoreCase(t.getCategory())) {
                    if (bMonth > 0 && bYear > 0) {
                        java.util.Calendar cal = java.util.Calendar.getInstance();
                        cal.setTimeInMillis(t.getTimestamp());
                        int tMonth = cal.get(java.util.Calendar.MONTH) + 1; // 0-indexed in Calendar
                        int tYear = cal.get(java.util.Calendar.YEAR);
                        if (tMonth == bMonth && tYear == bYear) {
                            spent += t.getAmount();
                        }
                    } else {
                        // Unspecified Month/Year: sum all time
                        spent += t.getAmount();
                    }
                }
            }

            // Display category with month and year suffix
            String monthYearSuffix = "";
            if (bMonth > 0 && bYear > 0) {
                String[] months = {"", "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
                monthYearSuffix = " (" + months[bMonth] + " " + bYear + ")";
            } else {
                monthYearSuffix = " (All-time)";
            }
            binding.tvBudgetCategory.setText(category.toUpperCase() + monthYearSuffix);
            
            binding.tvBudgetNumbers.setText(String.format(currency + "%.2f spent of " + currency + "%.2f limit", spent, limit));

            // Calculate progress percentage
            int percentage = 0;
            if (limit > 0) {
                percentage = (int) ((spent / limit) * 100);
            }
            binding.tvBudgetRatioPct.setText(percentage + "%");
            
            // Manage progress and alerts based on budget state
            binding.pbBudgetUtilization.setProgress(Math.min(percentage, 100));

            if (spent > limit) {
                // EXCEEDED BUDGET: Red alarms
                binding.pbBudgetUtilization.setProgressTintList(
                        ColorStateList.valueOf(ContextCompat.getColor(context, R.color.expense)));
                binding.tvBudgetRatioPct.setTextColor(ContextCompat.getColor(context, R.color.expense));
                
                double exceededAmount = spent - limit;
                binding.tvBudgetAlert.setText(String.format("Over limit by " + currency + "%.2f!", exceededAmount));
                binding.tvBudgetAlert.setVisibility(View.VISIBLE);
            } else {
                // NORMAL BUDGET: Green theme
                binding.pbBudgetUtilization.setProgressTintList(
                        ColorStateList.valueOf(ContextCompat.getColor(context, R.color.primary)));
                binding.tvBudgetRatioPct.setTextColor(ContextCompat.getColor(context, R.color.primary));
                binding.tvBudgetAlert.setVisibility(View.GONE);
            }

            // Highlighting Long tap to Delete/Modify Limit hint
            binding.getRoot().setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    if (longClickListener != null) {
                        longClickListener.onBudgetLongClick(budget);
                        return true;
                    }
                    return false;
                }
            });
        }
    }
}
