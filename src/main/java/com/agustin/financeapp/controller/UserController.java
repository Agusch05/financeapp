package com.agustin.financeapp.controller;

import com.agustin.financeapp.model.User;
import com.agustin.financeapp.service.UserService;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.web.csrf.CsrfToken;

@RestController
public class UserController {
    private final UserService users;
    public UserController(UserService users) { this.users = users; }
    public record Account(Long id, String name) {
        static Account of(User user) { return new Account(user.getId(), user.getName()); }
    }
    public record Credentials(String name, String password) {}
    public record PasswordChange(String currentPassword, String newPassword) {}

    @GetMapping("/csrf")
    public String csrf(CsrfToken token) { return token.getToken(); }

    @PostMapping("/users")
    public Account register(@RequestBody Credentials credentials) {
        return Account.of(users.register(credentials.name(), credentials.password()));
    }

    @GetMapping("/me")
    public Account me() { return Account.of(users.current()); }

    @PutMapping("/me/password")
    public Account changePassword(@RequestBody PasswordChange change) {
        return Account.of(users.changePassword(change.currentPassword(), change.newPassword()));
    }
}
