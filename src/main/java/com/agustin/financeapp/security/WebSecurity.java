package com.agustin.financeapp.security;

import org.springframework.context.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import com.agustin.financeapp.repository.UserRepository;

@Configuration
public class WebSecurity {
    @Bean
    BCryptPasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }

    @Bean
    UserDetailsService accounts(UserRepository users) {
        return name -> users.findByName(name)
            .map(u -> User.withUsername(u.getName()).password(u.getPassword()).roles("USER").build())
            .orElseThrow(() -> new UsernameNotFoundException("Unknown account"));
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(a -> a
                .requestMatchers("/", "/index.html", "/login.html", "/register.html",
                    "/css/**", "/session.js", "/csrf", "/users", "/error").permitAll()
                .requestMatchers("/testcat", "/testcat/**").denyAll()
                .anyRequest().authenticated())
            .formLogin(f -> f.loginPage("/login.html").loginProcessingUrl("/session")
                .successHandler((req, res, auth) -> res.setStatus(204))
                .failureHandler((req, res, err) -> res.setStatus(401)).permitAll())
            .logout(l -> l.logoutUrl("/logout").logoutSuccessHandler((req,res,auth) -> res.setStatus(204)))
            .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .build();
    }
}
