package com.example.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.example.data.AppDatabase;
import com.example.data.dao.TransactionDao;
import com.example.data.entity.Transaction;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TransactionRepository {
    private final TransactionDao transactionDao;
    private final ExecutorService executorService;

    public TransactionRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        transactionDao = db.transactionDao();
        executorService = Executors.newSingleThreadExecutor();
    }

    public void insert(final Transaction transaction) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                transactionDao.insert(transaction);
            }
        });
    }

    public void update(final Transaction transaction) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                transactionDao.update(transaction);
            }
        });
    }

    public void delete(final Transaction transaction) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                transactionDao.delete(transaction);
            }
        });
    }

    public void deleteById(final int id) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                transactionDao.deleteById(id);
            }
        });
    }

    public void deleteAllTransactions(final int userId) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                transactionDao.deleteAllTransactions(userId);
            }
        });
    }

    public LiveData<List<Transaction>> getAllTransactions(int userId) {
        return transactionDao.getAllTransactions(userId);
    }

    public LiveData<List<Transaction>> getRecentTransactions(int userId, int limit) {
        return transactionDao.getRecentTransactions(userId, limit);
    }

    public LiveData<Double> getTotalIncome(int userId) {
        return transactionDao.getTotalIncome(userId);
    }

    public LiveData<Double> getTotalExpense(int userId) {
        return transactionDao.getTotalExpense(userId);
    }

    public LiveData<List<Transaction>> getFilteredTransactions(int userId, String type, String category, String query) {
        return transactionDao.getFilteredTransactions(userId, type, category, query);
    }

    public LiveData<List<TransactionDao.CategorySum>> getExpenseTotalsByCategory(int userId) {
        return transactionDao.getExpenseTotalsByCategory(userId);
    }
}
