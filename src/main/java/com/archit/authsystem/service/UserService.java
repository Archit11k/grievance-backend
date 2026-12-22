package com.archit.authsystem.service;
import java.util.List;
import com.archit.authsystem.entity.User;
import com.archit.authsystem.entity.Role;
import com.archit.authsystem.entity.Department;
import com.archit.authsystem.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Optional;
import java.util.NoSuchElementException;
import com.archit.authsystem.dto.LoginResponse;
import com.archit.authsystem.jwt.JwtUtil;
import java.time.LocalDate;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtUtil jwtUtil;

    public User saveUser(User user) {

        Checks.required(user.getUsername(), "Username", 255);
        Checks.required(user.getEmail(), "Email", 255);
        if (!user.getEmail().matches("[^@\\s]+@[^@\\s]+")) {
            throw new IllegalArgumentException("Invalid email");
        }
        Checks.password(user.getPassword());
        user.setId(null);
        user.setDepartment(null);
        user.setCreatedAt(null);
        user.setRole(Role.USER);
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        return userRepository.save(user);
    }
//users page
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public LoginResponse loginUser(String email, String password) {

        Checks.required(email, "Email", 255);
        Checks.required(password, "Password", 255);
        Optional<User> userOptional =
                userRepository.findByEmail(email);

        if (userOptional.isEmpty()) {

            return new LoginResponse(
                    "Invalid email or password",
                    null,
                    null,
                    null
            );
        }

        User user = userOptional.get();

        boolean matches =
                passwordEncoder.matches(
                        password,
                        user.getPassword()
                );

        if (matches) {

            String token =
                    jwtUtil.generateToken(
                            user.getEmail()
                    );

            String role = user.getRole() != null ? user.getRole().name() : "USER";
            String department = user.getDepartment() != null ? user.getDepartment().name() : null;
            return new LoginResponse(
                    "Login Successful",
                    role,
                    token,
                    department
            );
        }

        return new LoginResponse(
                "Invalid email or password",
                null,
                null,
                null
        );
    }

    public void deleteUser(Long id, String currentUserEmail) {
        User userToDelete = userRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("User not found"));

        if (userToDelete.getEmail().equals(currentUserEmail)) {
            throw new IllegalArgumentException("Cannot delete your own account");
        }

        userRepository.deleteById(id);
    }

    public User updateUser(Long id, User updatedUser) {

        User user = userRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("User not found"));
        Checks.required(updatedUser.getUsername(), "Username", 255);
        if (updatedUser.getRole() == null) throw new IllegalArgumentException("Role is required");

        user.setUsername(updatedUser.getUsername());
        user.setRole(updatedUser.getRole());
        user.setDepartment(updatedUser.getDepartment());

        return userRepository.save(user);
    }

    public void setUserDepartment(Long userId, Department department) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("User not found"));
        user.setDepartment(department);
        userRepository.save(user);
    }

    public List<User> getOfficersByDepartment(Department department) {
        return userRepository.findByDepartmentAndRole(department, Role.SUB_ADMIN);
    }

    public List<Map<String, Object>> getUserGrowthLastSevenDays() {
        List<User> allUsers = userRepository.findAll();
        LocalDate today = LocalDate.now();

        List<Map<String, Object>> result = new ArrayList<>();

        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            long count = allUsers.stream()
                .filter(u -> u.getCreatedAt() != null &&
                    u.getCreatedAt().toLocalDate().equals(day))
                .count();

            Map<String, Object> entry = new HashMap<>();
            entry.put("date", day.getDayOfWeek().toString().substring(0, 3));
            entry.put("count", count);
            result.add(entry);
        }
        return result;
    }

    public void changePassword(String email, String currentPassword, String newPassword) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NoSuchElementException("User not found"));

        Checks.required(currentPassword, "Current password", 255);
        Checks.password(newPassword);
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }
}