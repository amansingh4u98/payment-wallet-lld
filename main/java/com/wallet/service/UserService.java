package com.wallet.service;

import com.wallet.model.User;
import com.wallet.repository.UserRepository;

public class UserService {

    private final UserRepository userRepository;
    private int userIdCounter = 1;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User registerUser(String name, String phone) {
        if (name == null || name.isBlank())  throw new IllegalArgumentException("Name cannot be blank");
        if (phone == null || phone.isBlank()) throw new IllegalArgumentException("Phone cannot be blank");

        String userId = "USR" + userIdCounter++;
        User user = new User(userId, name, phone);
        userRepository.save(user);
        System.out.printf("[UserService] Registered: %s%n", user);
        return user;
    }

    public User getUser(String userId) {
        return userRepository.findById(userId);
    }
}
