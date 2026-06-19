package com.example.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.entity.Transaction;
import com.example.databinding.ItemTransactionBinding;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    private final List<Transaction> transactions = new ArrayList<>();
    private final OnTransactionClickListener clickListener;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());

    public interface OnTransactionClickListener {
        void onTransactionClick(Transaction transaction);
    }

    public TransactionAdapter(OnTransactionClickListener clickListener) {
        this.clickListener = clickListener;
    }

    public void setTransactions(List<Transaction> newTransactions) {
        this.transactions.clear();
        if (newTransactions != null) {
            this.transactions.addAll(newTransactions);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTransactionBinding binding = ItemTransactionBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Transaction transaction = transactions.get(position);
        holder.bind(transaction);
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemTransactionBinding binding;

        public ViewHolder(@NonNull ItemTransactionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(final Transaction transaction) {
            Context context = binding.getRoot().getContext();

            binding.tvTransactionTitle.setText(transaction.getTitle());
            binding.tvTransactionCategory.setText(transaction.getCategory().toUpperCase());
            binding.tvTransactionDate.setText(dateFormat.format(new Date(transaction.getTimestamp())));

            // Set Category Badge background color based on custom category
            setCategoryDotColor(context, transaction.getCategory(), binding.viewCategoryDot);

            // Set Amount styling of type (INCOME vs EXPENSE)
            android.content.SharedPreferences preferences = context.getSharedPreferences("smart_tracker_prefs", Context.MODE_PRIVATE);
            String currency = preferences.getString("currency_symbol", "₹");
            double amount = transaction.getAmount();
            if ("INCOME".equalsIgnoreCase(transaction.getType())) {
                binding.tvTransactionAmount.setText(String.format("+ " + currency + "%.2f", amount));
                binding.tvTransactionAmount.setTextColor(ContextCompat.getColor(context, R.color.income));
            } else {
                binding.tvTransactionAmount.setText(String.format("- " + currency + "%.2f", amount));
                binding.tvTransactionAmount.setTextColor(ContextCompat.getColor(context, R.color.expense));
            }

            binding.getRoot().setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (clickListener != null) {
                        clickListener.onTransactionClick(transaction);
                    }
                }
            });
        }

        private void setCategoryDotColor(Context context, String category, View bgView) {
            int color;
            switch (category.toLowerCase()) {
                case "salary":
                    color = ContextCompat.getColor(context, R.color.cat_salary);
                    break;
                case "food":
                    color = ContextCompat.getColor(context, R.color.cat_food);
                    break;
                case "rent":
                    color = ContextCompat.getColor(context, R.color.cat_rent);
                    break;
                case "entertainment":
                    color = ContextCompat.getColor(context, R.color.cat_entertainment);
                    break;
                case "utilities":
                    color = ContextCompat.getColor(context, R.color.cat_utilities);
                    break;
                default:
                    color = ContextCompat.getColor(context, R.color.cat_other);
                    break;
            }
            GradientDrawable background = (GradientDrawable) bgView.getBackground();
            if (background != null) {
                background.setColor(color);
            }
        }
    }
}
