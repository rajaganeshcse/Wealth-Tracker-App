package com.example.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.data.entity.Transaction;

import java.util.List;

@Dao
public interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Transaction transaction);

    @Update
    void update(Transaction transaction);

    @Delete
    void delete(Transaction transaction);

    @Query("DELETE FROM transactions WHERE id = :id")
    void deleteById(int id);

    @Query("DELETE FROM transactions WHERE userId = :userId")
    void deleteAllTransactions(int userId);

    @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY timestamp DESC")
    LiveData<List<Transaction>> getAllTransactions(int userId);

    @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY timestamp DESC LIMIT :limit")
    LiveData<List<Transaction>> getRecentTransactions(int userId, int limit);

    @Query("SELECT SUM(amount) FROM transactions WHERE userId = :userId AND type = 'INCOME'")
    LiveData<Double> getTotalIncome(int userId);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE userId = :userId AND type = 'INCOME'")
    double getTotalIncomeSync(int userId);

    @Query("SELECT SUM(amount) FROM transactions WHERE userId = :userId AND type = 'EXPENSE'")
    LiveData<Double> getTotalExpense(int userId);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE userId = :userId AND type = 'EXPENSE'")
    double getTotalExpenseSync(int userId);

    // Filtered transactions for search and advanced filter options
    @Query("SELECT * FROM transactions WHERE userId = :userId " +
           "AND (:type IS NULL OR type = :type) " +
           "AND (:category IS NULL OR :category = '' OR category = :category) " +
           "AND (:query IS NULL OR :query = '' OR title LIKE :query OR description LIKE :query) " +
           "ORDER BY timestamp DESC")
    LiveData<List<Transaction>> getFilteredTransactions(int userId, String type, String category, String query);

    @Query("SELECT category, SUM(amount) as total FROM transactions WHERE userId = :userId " +
           "AND type = 'EXPENSE' GROUP BY category")
    LiveData<List<CategorySum>> getExpenseTotalsByCategory(int userId);

    // Static helper class/interface for dynamic query projections
    class CategorySum {
        public String category;
        public double total;
    }
}
