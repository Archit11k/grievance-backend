package com.archit.authsystem.service;
import java.util.List;
import com.archit.authsystem.entity.User;
import com.archit.authsystem.entity.Role;
import com.archit.authsystem.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Optional;
import com.archit.authsystem.dto.LoginResponse;
import com.archit.authsystem.jwt.JwtUtil;
@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtUtil jwtUtil;

    public User saveUser(User user) {

            user.setRole(Role.USER);

        user.setPassword(
                passwordEncoder.encode(user.getPassword())
        );

        return userRepository.save(user);
    }
//users page
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public LoginResponse loginUser(String email, String password) {

        Optional<User> userOptional =
                userRepository.findByEmail(email);

        if (userOptional.isEmpty()) {

            return new LoginResponse(
                    "User Not Found",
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

            return new LoginResponse(
                    "Login Successful",
                    user.getRole().name(),
                    token
            );
        }

        return new LoginResponse(
                "Invalid Password",
                null,
                null
        );
    }

    public void deleteUser(Long id, String currentUserEmail) {
        User userToDelete = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (userToDelete.getEmail().equals(currentUserEmail)) {
            throw new RuntimeException("Cannot delete your own account");
        }

        userRepository.deleteById(id);
    }

    public User updateUser(Long id, User updatedUser) {

        User user = userRepository.findById(id).orElseThrow();

        user.setUsername(updatedUser.getUsername());
        user.setRole(updatedUser.getRole());

        return userRepository.save(user);
    }
}