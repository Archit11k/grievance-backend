package com.archit.authsystem.config;

import com.archit.authsystem.entity.User;
import com.archit.authsystem.entity.Role;
import com.archit.authsystem.repository.UserRepository;
import com.archit.authsystem.jwt.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

@Component
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    @org.springframework.beans.factory.annotation.Value("${portal.frontend-url:http://localhost:4200}")
    private String frontendUrl;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User oauthUser = (OAuth2User) authentication.getPrincipal();
        String email = oauthUser.getAttribute("email");
        String name = oauthUser.getAttribute("name");

        if (email == null || !Boolean.TRUE.equals(oauthUser.getAttribute("email_verified"))) {
            response.sendRedirect(frontendUrl + "/login?error=email_not_provided");
            return;
        }

        Optional<User> userOptional = userRepository.findByEmail(email);
        User user;
        if (userOptional.isEmpty()) {
            user = new User();
            user.setEmail(email);
            user.setUsername(name != null ? name : email.split("@")[0]);
            user.setRole(Role.USER); // Default role
            user.setPassword(""); // OAuth users do not have a local password
            userRepository.save(user);
        } else {
            user = userOptional.get();
        }

        String token = jwtUtil.generateToken(user.getEmail());
        String role = user.getRole().name();

        String targetUrl = String.format(
                frontendUrl + "/login#token=%s&role=%s&email=%s",
                URLEncoder.encode(token, StandardCharsets.UTF_8.toString()),
                URLEncoder.encode(role, StandardCharsets.UTF_8.toString()),
                URLEncoder.encode(email, StandardCharsets.UTF_8.toString())
        );

        response.sendRedirect(targetUrl);
    }
}
