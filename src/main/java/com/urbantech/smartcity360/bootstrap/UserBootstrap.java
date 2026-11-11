package com.urbantech.smartcity360.bootstrap;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.urbantech.smartcity360.users.service.UserService;

/**
 * Makes sure someone can sign in on a brand-new database. This runs even when sample data is switched off,
 * because without any account nobody could reach the application.
 */
@Component
@Order(1)
public class UserBootstrap implements ApplicationRunner {

    private final UserService users;

    public UserBootstrap(UserService users) {
        this.users = users;
    }

    @Override
    public void run(ApplicationArguments args) {
        users.seedIfEmpty();
    }
}
