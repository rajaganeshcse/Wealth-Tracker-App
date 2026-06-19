package com.example.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.data.dao.BudgetDao;
import com.example.data.dao.ExpenseDao;
import com.example.data.dao.TransactionDao;
import com.example.data.dao.UserDao;
import com.example.data.entity.Budget;
import com.example.data.entity.Expense;
import com.example.data.entity.Transaction;
import com.example.data.entity.User;

@Database(entities = {User.class, Transaction.class, Budget.class, Expense.class}, version = 3, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase instance;

    public abstract UserDao userDao();
    public abstract TransactionDao transactionDao();
    public abstract BudgetDao budgetDao();
    public abstract ExpenseDao expenseDao();

    public static AppDatabase getInstance(final Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "smart_expense_tracker_db")
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return instance;
    }
}
