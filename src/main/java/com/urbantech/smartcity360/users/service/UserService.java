package com.urbantech.smartcity360.users.service;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.urbantech.smartcity360.common.BadRequestException;
import com.urbantech.smartcity360.common.NotFoundException;
import com.urbantech.smartcity360.users.Role;
import com.urbantech.smartcity360.users.persistence.AppUser;
import com.urbantech.smartcity360.users.persistence.UserRepository;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String demoPassword;

    public UserService(UserRepository users, PasswordEncoder encoder,
                       @Value("${smartcity.demo.password}") String demoPassword) {
        this.users = users;
        this.encoder = encoder;
        this.demoPassword = demoPassword;
    }

    @Transactional(readOnly = true)
    public List<UserView> list() {
        return users.findAllByOrderByIdAsc().stream().map(UserService::view).toList();
    }

    @Transactional(readOnly = true)
    public String fullNameOf(String username) {
        return users.findByUsernameIgnoreCase(username).map(AppUser::getFullName).orElse(username);
    }

    @Transactional
    public UserView create(CreateUser request) {
        String username = request.username().trim().toLowerCase();
        if (users.existsByUsernameIgnoreCase(username)) {
            throw new BadRequestException("The username \"" + username + "\" is already taken");
        }
        AppUser saved = users.save(new AppUser(username, request.fullName().trim(),
                encoder.encode(request.password()), request.role()));
        return view(saved);
    }

    @Transactional
    public UserView update(long id, UpdateUser request, String actingUsername) {
        AppUser user = users.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
        boolean isSelf = user.getUsername().equalsIgnoreCase(actingUsername);
        if (isSelf && (request.role() != user.getRole() || !request.enabled())) {
            throw new BadRequestException("You cannot change your own role or deactivate your own account");
        }
        boolean losesManager = user.getRole() == Role.MANAGER && user.isEnabled()
                && (request.role() != Role.MANAGER || !request.enabled());
        if (losesManager && users.countByRoleAndEnabledTrue(Role.MANAGER) <= 1) {
            throw new BadRequestException("At least one active City Manager is required");
        }
        user.update(request.fullName().trim(), request.role(), request.enabled());
        if (request.newPassword() != null && !request.newPassword().isBlank()) {
            user.setPasswordHash(encoder.encode(request.newPassword()));
        }
        return view(users.save(user));
    }

    @Transactional
    public void changeOwnPassword(String username, String currentPassword, String newPassword) {
        AppUser user = users.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new NotFoundException("User not found"));
        if (!encoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BadRequestException("Your current password is not correct");
        }
        if (currentPassword.equals(newPassword)) {
            throw new BadRequestException("Choose a password different from the current one");
        }
        user.setPasswordHash(encoder.encode(newPassword));
        users.save(user);
    }

    /** Creates the three starter accounts the first time the application runs against an empty table. */
    @Transactional
    public void seedIfEmpty() {
        if (users.count() > 0) {
            return;
        }
        String hash = encoder.encode(demoPassword);
        users.save(new AppUser("staff", "Kasun Jayawardena", hash, Role.STAFF));
        users.save(new AppUser("supervisor", "Sanduni Wickramasinghe", hash, Role.SUPERVISOR));
        users.save(new AppUser("manager", "Ruwan Gunasekara", hash, Role.MANAGER));
        log.warn("Starter accounts created (staff, supervisor, manager) with the demo password. "
                + "Change these passwords before using the system for anything real.");
    }

    private static UserView view(AppUser u) {
        return new UserView(u.getId(), u.getUsername(), u.getFullName(), u.getRole().name(), u.isEnabled(), u.getCreatedAt());
    }

    public record UserView(long id, String username, String fullName, String role, boolean enabled, Instant createdAt) {
    }

    public record CreateUser(
            @NotBlank @Pattern(regexp = "[a-z0-9._-]{3,30}", message = "use 3 to 30 lower-case letters, digits, dots, dashes or underscores") String username,
            @NotBlank @Size(max = 80) String fullName,
            @NotNull Role role,
            @NotBlank @Size(min = 8, max = 72) String password) {
    }

    public record UpdateUser(
            @NotBlank @Size(max = 80) String fullName,
            @NotNull Role role,
            boolean enabled,
            @Size(min = 8, max = 72) String newPassword) {
    }
}
