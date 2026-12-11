package com.agustin.financeapp.service;

import com.agustin.financeapp.model.User;
import com.agustin.financeapp.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;

@Service
public class UserService {
    private final UserRepository users;
    private final BCryptPasswordEncoder encoder;

    public UserService(UserRepository users, BCryptPasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    public User current() {
        String name = SecurityContextHolder.getContext().getAuthentication().getName();
        return users.findByName(name).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private String hash(String password) {
        if (password == null || password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be 8 characters to 72 bytes");
        return encoder.encode(password);
    }

    public User register(String name, String password) {
        if (name == null || name.isBlank() || name.length() > 80)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        try {
            return users.saveAndFlush(new User(name.trim(), hash(password)));
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
    }

    public User changePassword(String oldPassword, String newPassword) {
        User user = current();
        if (oldPassword == null || !encoder.matches(oldPassword, user.getPassword()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        user.setPassword(hash(newPassword));
        return users.save(user);
    }
}
