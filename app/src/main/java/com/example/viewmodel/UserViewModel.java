package com.example.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.data.entity.User;
import com.example.data.repository.UserRepository;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

public class UserViewModel extends AndroidViewModel {
    private final UserRepository userRepository;
    private final MutableLiveData<User> loginResult = new MutableLiveData<>();
    private final MutableLiveData<String> loginError = new MutableLiveData<>();
    private final MutableLiveData<Boolean> signUpResult = new MutableLiveData<>();
    private final MutableLiveData<String> signUpError = new MutableLiveData<>();

    public UserViewModel(@NonNull Application application) {
        super(application);
        userRepository = new UserRepository(application);
    }

    public LiveData<User> getLoginResult() {
        return loginResult;
    }

    public LiveData<String> getLoginError() {
        return loginError;
    }

    public LiveData<Boolean> getSignUpResult() {
        return signUpResult;
    }

    public LiveData<String> getSignUpError() {
        return signUpError;
    }

    public void startSessionWithUsername(final String username) {
        if (username == null || username.trim().isEmpty()) {
            loginError.postValue("Please enter your name.");
            return;
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String cleanName = username.trim();
                    String dummyEmail = cleanName.toLowerCase().replaceAll("[^a-z0-9]", "") + "@example.com";
                    if (dummyEmail.startsWith("@")) {
                        dummyEmail = "user@example.com";
                    }
                    Future<User> checkFuture = userRepository.getUserByEmail(dummyEmail);
                    User user = checkFuture.get();
                    if (user == null) {
                        User newUser = new User(cleanName, dummyEmail, "password");
                        Future<Long> insertFuture = userRepository.insert(newUser);
                        long id = insertFuture.get();
                        newUser.setId((int) id);
                        user = newUser;
                    }
                    loginResult.postValue(user);
                } catch (ExecutionException | InterruptedException e) {
                    loginError.postValue("Database error: " + e.getLocalizedMessage());
                }
            }
        }).start();
    }

    public void login(final String email, final String password) {
        if (email == null || email.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            loginError.postValue("Please fill in all fields.");
            return;
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Future<User> futureUser = userRepository.login(email.trim(), password);
                    User user = futureUser.get();
                    if (user != null) {
                        loginResult.postValue(user);
                    } else {
                        loginError.postValue("Invalid email or password.");
                    }
                } catch (ExecutionException | InterruptedException e) {
                    loginError.postValue("Database error: " + e.getLocalizedMessage());
                }
            }
        }).start();
    }

    public void register(final String username, final String email, final String password) {
        if (username == null || username.trim().isEmpty() ||
            email == null || email.trim().isEmpty() ||
            password == null || password.trim().isEmpty()) {
            signUpError.postValue("Please fill in all fields.");
            return;
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    // Check if email already exists
                    Future<User> checkFuture = userRepository.getUserByEmail(email.trim());
                    User existing = checkFuture.get();
                    if (existing != null) {
                        signUpError.postValue("User with this email already exists.");
                        return;
                    }

                    User newUser = new User(username.trim(), email.trim(), password);
                    Future<Long> insertFuture = userRepository.insert(newUser);
                    long id = insertFuture.get();

                    if (id > 0) {
                        signUpResult.postValue(true);
                    } else {
                        signUpError.postValue("Registration failed. Please try again.");
                    }
                } catch (ExecutionException | InterruptedException e) {
                    signUpError.postValue("Database error: " + e.getLocalizedMessage());
                }
            }
        }).start();
    }

    public void updateUser(final User user) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                userRepository.update(user);
            }
        }).start();
    }

    public LiveData<User> getUserById(int userId) {
        return userRepository.getUserById(userId);
    }
}
