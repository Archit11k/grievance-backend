package com.archit.authsystem.dto;

public class LoginResponse {

    private String message;
    private String role;
    private String token;
    private String department;

    public LoginResponse() {}

    public LoginResponse(String message, String role, String token, String department) {
        this.message = message;
        this.role = role;
        this.token = token;
        this.department = department;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }
}