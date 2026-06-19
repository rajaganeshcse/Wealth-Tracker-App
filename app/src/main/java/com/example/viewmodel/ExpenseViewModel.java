package com.example.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.data.dao.TransactionDao;
import com.example.data.entity.Budget;
import com.example.data.entity.Transaction;
import com.example.data.repository.BudgetRepository;
import com.example.data.repository.TransactionRepository;

import java.util.List;

public class ExpenseViewModel extends AndroidViewModel {
    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;
    private int currentUserId = -1;

    // Filters and LiveData
    private final MutableLiveData<FilterParams> filterParams = new MutableLiveData<>();
    private LiveData<List<Transaction>> filteredTransactions;
    private LiveData<List<Transaction>> allTransactions;
    private LiveData<List<Transaction>> recentTransactions;
    private LiveData<Double> totalIncome;
    private LiveData<Double> totalExpense;
    private LiveData<List<Budget>> allBudgets;
    private LiveData<List<TransactionDao.CategorySum>> categorySums;

    public ExpenseViewModel(@NonNull Application application) {
        super(application);
        transactionRepository = new TransactionRepository(application);
        budgetRepository = new BudgetRepository(application);
        filterParams.setValue(new FilterParams(null, null, ""));
    }

    public void init(int userId) {
        if (this.currentUserId == userId) return;
        this.currentUserId = userId;

        allTransactions = transactionRepository.getAllTransactions(userId);
        recentTransactions = transactionRepository.getRecentTransactions(userId, 5);
        totalIncome = transactionRepository.getTotalIncome(userId);
        totalExpense = transactionRepository.getTotalExpense(userId);
        allBudgets = budgetRepository.getBudgetsForUser(userId);
        categorySums = transactionRepository.getExpenseTotalsByCategory(userId);

        filteredTransactions = Transformations.switchMap(filterParams, params -> {
            String type = params.type;
            String category = params.category;
            String query = params.query;
            
            // Clean inputs for SQL LIKE matching
            String sqlQuery = (query == null || query.trim().isEmpty()) ? null : "%" + query.trim() + "%";
            String sqlType = (type == null || type.equalsIgnoreCase("ALL")) ? null : type.toUpperCase();
            String sqlCategory = (category == null || category.equalsIgnoreCase("ALL")) ? null : category;

            return transactionRepository.getFilteredTransactions(userId, sqlType, sqlCategory, sqlQuery);
        });
    }

    public int getCurrentUserId() {
        return currentUserId;
    }

    public LiveData<List<Transaction>> getAllTransactions() {
        return allTransactions;
    }

    public LiveData<List<Transaction>> getRecentTransactions() {
        return recentTransactions;
    }

    public LiveData<Double> getTotalIncome() {
        return totalIncome;
    }

    public LiveData<Double> getTotalExpense() {
        return totalExpense;
    }

    public LiveData<List<Transaction>> getFilteredTransactions() {
        return filteredTransactions;
    }

    public LiveData<List<Budget>> getAllBudgets() {
        return allBudgets;
    }

    public LiveData<List<TransactionDao.CategorySum>> getCategorySums() {
        return categorySums;
    }

    public void applyFilters(String type, String category, String query) {
        filterParams.setValue(new FilterParams(type, category, query));
    }

    // CRUD Transactions
    public void addTransaction(Transaction transaction) {
        transactionRepository.insert(transaction);
    }

    public void updateTransaction(Transaction transaction) {
        transactionRepository.update(transaction);
    }

    public void deleteTransaction(Transaction transaction) {
        transactionRepository.delete(transaction);
    }

    public void deleteTransactionById(int id) {
        transactionRepository.deleteById(id);
    }

    // CRUD Budgets
    public void addBudget(Budget budget) {
        budgetRepository.insert(budget);
    }

    public void updateBudget(Budget budget) {
        budgetRepository.update(budget);
    }

    public void deleteBudget(Budget budget) {
        budgetRepository.delete(budget);
    }

    public void deleteBudgetById(int id) {
        budgetRepository.deleteById(id);
    }

    public void deleteAllUserData(int userId) {
        transactionRepository.deleteAllTransactions(userId);
        budgetRepository.deleteAllBudgets(userId);
    }

    // Static parameter class for the filter SwitchMap
    public static class FilterParams {
        public final String type;
        public final String category;
        public final String query;

        public FilterParams(String type, String category, String query) {
            this.type = type;
            this.category = category;
            this.query = query;
        }
    }
}
