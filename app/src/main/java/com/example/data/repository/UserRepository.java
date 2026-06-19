package com.example.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.example.data.AppDatabase;
import com.example.data.dao.UserDao;
import com.example.data.entity.User;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class UserRepository {
    private final UserDao userDao;
    private final ExecutorService executorService;

    public UserRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        userDao = db.userDao();
        executorService = Executors.newSingleThreadExecutor();
    }

    public Future<Long> insert(final User user) {
        return executorService.submit(new Callable<Long>() {
            @Override
            public Long call() {
                return userDao.insert(user);
            }
        });
    }

    public void update(final User user) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                userDao.update(user);
            }
        });
    }

    public Future<User> login(final String email, final String password) {
        return executorService.submit(new Callable<User>() {
            @Override
            public User call() {
                return userDao.login(email, password);
            }
        });
    }

    public Future<User> getUserByEmail(final String email) {
        return executorService.submit(new Callable<User>() {
            @Override
            public User call() {
                return userDao.getUserByEmail(email);
            }
        });
    }

    public LiveData<User> getUserById(int userId) {
        return userDao.getUserById(userId);
    }
}
