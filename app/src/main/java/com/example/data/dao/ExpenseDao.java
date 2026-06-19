package com.example.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.data.entity.Expense;

import java.util.List;

@Dao
public interface ExpenseDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Expense expense);

    @Update
    void update(Expense expense);

    @Delete
    void delete(Expense expense);

    @Query("SELECT * FROM expenses WHERE userId = :userId ORDER BY timestamp DESC")
    LiveData<List<Expense>> getAllExpenses(int userId);

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    LiveData<Expense> getExpenseById(int id);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE userId = :userId")
    LiveData<Double> getTotalExpenses(int userId);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE userId = :userId")
    double getTotalExpensesSync(int userId);

    @Query("DELETE FROM expenses WHERE userId = :userId")
    void deleteAllExpenses(int userId);
}
