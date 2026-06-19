package com.example.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.example.data.AppDatabase;
import com.example.data.dao.BudgetDao;
import com.example.data.entity.Budget;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class BudgetRepository {
    private final BudgetDao budgetDao;
    private final ExecutorService executorService;

    public BudgetRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        budgetDao = db.budgetDao();
        executorService = Executors.newSingleThreadExecutor();
    }

    public void insert(final Budget budget) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                budgetDao.insert(budget);
            }
        });
    }

    public void update(final Budget budget) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                budgetDao.update(budget);
            }
        });
    }

    public void delete(final Budget budget) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                budgetDao.delete(budget);
            }
        });
    }

    public void deleteById(final int id) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                budgetDao.deleteById(id);
            }
        });
    }

    public void deleteAllBudgets(final int userId) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                budgetDao.deleteAllBudgets(userId);
            }
        });
    }

    public LiveData<List<Budget>> getBudgetsForUser(int userId) {
        return budgetDao.getBudgetsForUser(userId);
    }

    public Future<Budget> getBudgetByCategorySync(final int userId, final String category) {
        return executorService.submit(new Callable<Budget>() {
            @Override
            public Budget call() {
                return budgetDao.getBudgetByCategorySync(userId, category);
            }
        });
    }

    public LiveData<Budget> getBudgetByCategory(int userId, String category) {
        return budgetDao.getBudgetByCategory(userId, category);
    }
}
