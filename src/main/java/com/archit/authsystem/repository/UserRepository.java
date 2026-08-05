package com.archit.authsystem.repository;

import com.archit.authsystem.entity.Department;
import com.archit.authsystem.entity.Role;
import com.archit.authsystem.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    List<User> findByDepartmentAndRole(Department department, Role role);
}