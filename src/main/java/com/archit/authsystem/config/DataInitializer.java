package com.archit.authsystem.config;

import com.archit.authsystem.entity.Department;
import com.archit.authsystem.entity.Role;
import com.archit.authsystem.entity.User;
import com.archit.authsystem.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "portal.demo", havingValue = "true")
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        if (userRepository.findByEmail("admin@portal.com").isEmpty()) {
            User admin = new User();
            admin.setUsername("System Admin");
            admin.setEmail("admin@portal.com");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setRole(Role.ADMIN);
            userRepository.save(admin);
        }

        if (userRepository.findByEmail("subadmin@portal.com").isEmpty()) {
            User subAdmin = new User();
            subAdmin.setUsername("Sub Admin");
            subAdmin.setEmail("subadmin@portal.com");
            subAdmin.setPassword(passwordEncoder.encode("subadmin123"));
            subAdmin.setRole(Role.SUB_ADMIN);
            subAdmin.setDepartment(Department.PUBLIC_WORKS);
            userRepository.save(subAdmin);
        }

        if (userRepository.findByEmail("user@portal.com").isEmpty()) {
            User user = new User();
            user.setUsername("Standard User");
            user.setEmail("user@portal.com");
            user.setPassword(passwordEncoder.encode("user123"));
            user.setRole(Role.USER);
            userRepository.save(user);
        }
    }
}
