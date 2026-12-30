package com.yash.ecommerce_backend.user.service;

import com.yash.ecommerce_backend.user.entity.User;

public interface UserService {
    User createUser(User user);
    void resetPassword(String email, String newPassword);
}
