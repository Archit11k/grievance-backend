package com.archit.authsystem.controller;
import com.archit.authsystem.entity.Department;
import com.archit.authsystem.entity.User;
import com.archit.authsystem.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import com.archit.authsystem.dto.LoginRequest;
import com.archit.authsystem.dto.LoginResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;

@CrossOrigin(origins = "http://localhost:4200")
@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserService userService;

    @PostMapping("/register")
    public User registerUser(@RequestBody User user) {
        return userService.saveUser(user);
    }

    @GetMapping

    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUB_ADMIN')")
    public List<User> getAllUsers() {
        return userService.getAllUsers();
    }
    @PostMapping("/login")
    public LoginResponse  loginUser(
            @RequestBody LoginRequest request) {

        return userService.loginUser(
                request.getEmail(),
                request.getPassword()
        );
    }
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public String deleteUser(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails currentUser) {

        userService.deleteUser(id, currentUser.getUsername());
        return "User Deleted";
    }
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public User updateUser(
            @PathVariable Long id,
            @RequestBody User user) {

        return userService.updateUser(id, user);
    }

    @GetMapping("/growth")
    @PreAuthorize("hasAuthority('ADMIN')")
    public List<Map<String, Object>> getUserGrowth() {
        return userService.getUserGrowthLastSevenDays();
    }

    @PutMapping("/{id}/department")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<?> setDepartment(@PathVariable Long id, @RequestParam Department department) {
        userService.setUserDepartment(id, department);
        return ResponseEntity.ok("Department updated");
    }

    @GetMapping("/officers-by-department")
    @PreAuthorize("hasAuthority('ADMIN')")
    public List<User> getOfficersByDepartment(@RequestParam Department department) {
        return userService.getOfficersByDepartment(department);
    }

    @PutMapping("/change-password")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> changePassword(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, String> body) {
        try {
            String currentPassword = body.get("currentPassword");
            String newPassword = body.get("newPassword");
            userService.changePassword(userDetails.getUsername(), currentPassword, newPassword);
            return ResponseEntity.ok(Map.of("message", "Password changed successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}
