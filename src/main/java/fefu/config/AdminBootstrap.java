package fefu.config;

import fefu.Models.Role;
import fefu.Models.User;
import fefu.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final String ADMIN_USERNAME = "admin";
    private static final String UNINITIALIZED_PASSWORD = "!APP_ADMIN_PASSWORD_REQUIRED!";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminPassword;

    public AdminBootstrap(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          @Value("${app.admin.password:}") String adminPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        Optional<User> existingAdmin = userRepository.findByUsername(ADMIN_USERNAME);
        if (existingAdmin.isPresent()
                && !UNINITIALIZED_PASSWORD.equals(existingAdmin.get().getPassword())) {
            return;
        }

        if (adminPassword == null || adminPassword.isBlank()) {
            throw new IllegalStateException(
                    "Set APP_ADMIN_PASSWORD before initializing the admin account");
        }

        User admin = existingAdmin.orElseGet(User::new);
        admin.setUsername(ADMIN_USERNAME);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);
    }
}
