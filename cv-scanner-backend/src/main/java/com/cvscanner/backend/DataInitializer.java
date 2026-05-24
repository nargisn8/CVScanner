package com.cvscanner.backend;

import com.cvscanner.backend.model.Role;
import com.cvscanner.backend.model.User;
import com.cvscanner.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        if (userRepository.count() == 0) {

            User hrUser = User.builder()
                    .username("hr_user")
                    .password(passwordEncoder.encode("hr123"))
                    .roles(Set.of(Role.ROLE_HR))
                    .build();
            userRepository.save(hrUser);

            User adminUser = User.builder()
                    .username("admin_user")
                    .password(passwordEncoder.encode("admin123"))
                    .roles(Set.of(Role.ROLE_ADMIN, Role.ROLE_HR))
                    .build();
            userRepository.save(adminUser);

            System.out.println(">> [DataInitializer] Test istifadəçiləri uğurla bazaya əlavə edildi!");
        }
    }
}