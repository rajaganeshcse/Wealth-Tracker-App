package com.example.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.data.entity.Budget;

import java.util.List;

@Dao
public interface BudgetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Budget budget);

    @Update
    void update(Budget budget);

    @Delete
    void delete(Budget budget);

    @Query("DELETE FROM budgets WHERE id = :id")
    void deleteById(int id);

    @Query("DELETE FROM budgets WHERE userId = :userId")
    void deleteAllBudgets(int userId);

    @Query("SELECT * FROM budgets WHERE userId = :userId")
    LiveData<List<Budget>> getBudgetsForUser(int userId);

    @Query("SELECT * FROM budgets WHERE userId = :userId AND category = :category LIMIT 1")
    Budget getBudgetByCategorySync(int userId, String category);

    @Query("SELECT * FROM budgets WHERE userId = :userId AND category = :category LIMIT 1")
    LiveData<Budget> getBudgetByCategory(int userId, String category);
}
