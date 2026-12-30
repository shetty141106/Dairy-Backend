package com.example.dairy_backend.common.config;

import com.example.dairy_backend.user.entity.Role;
import com.example.dairy_backend.user.entity.User;
import com.example.dairy_backend.user.entity.UserStatus;
import com.example.dairy_backend.user.entity.UserType;
import com.example.dairy_backend.user.repository.RoleRepository;
import com.example.dairy_backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Profile("local")
@RequiredArgsConstructor
public class LocalDataSeeder implements ApplicationRunner {

    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        seedUser("Owner User", "9000000001", "owner@dairy.local", "Owner@123", "OWNER");
        seedUser("Admin Staff", "9000000002", "admin@dairy.local", "Admin@123", "ADMIN");
        seedUser("Branch Manager", "9000000003", "manager@dairy.local", "Manager@123", "BRANCH_MANAGER");
        ensureBranchManagerAssignment();
    }

    private void ensureBranchManagerAssignment() {
        jdbcTemplate.update("""
                INSERT INTO staff_profiles (user_id, branch_id)
                SELECT u.id, b.id
                FROM users u
                CROSS JOIN branches b
                WHERE u.phone = ? AND b.is_default = TRUE
                ON CONFLICT (user_id) DO UPDATE
                SET branch_id = COALESCE(staff_profiles.branch_id, EXCLUDED.branch_id)
                """, "9000000003");
    }

    private void seedUser(String name, String phone, String email, String rawPassword, String roleCode) {
        if (userRepo.existsByPhone(phone)) return;

        Role role = roleRepo.findByCode(roleCode)
                .orElseThrow(() -> new IllegalStateException("Role missing: " + roleCode));

        User u = new User();
        u.setUserType(UserType.STAFF);
        u.setFullName(name);
        u.setPhone(phone);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setStatus(UserStatus.ACTIVE);
        u.getRoles().add(role);
        userRepo.save(u);

        log.info("[LOCAL SEED] Created {} -> login: {} / {}", roleCode, email, rawPassword);
    }
}