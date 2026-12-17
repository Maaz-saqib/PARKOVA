package pk.edu.nust.mcs.parking.infrastructure.security;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ApplicationArguments;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import pk.edu.nust.mcs.parking.infrastructure.persistence.UserRepository;

/** Prevents public deployment with enabled accounts using the shared demo passwords. */
@Component
@Profile("production")
public class ProductionAccountCheck implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder passwords;

    public ProductionAccountCheck(UserRepository users, PasswordEncoder passwords) {
        this.users = users;
        this.passwords = passwords;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (String role : new String[]{"Driver", "Guard", "Admin"}) {
            users.findByEmailIgnoreCase(role.toLowerCase(java.util.Locale.ROOT) + "@smartparking.local")
                    .filter(user -> user.isEnabled() && passwords.matches(role + "123!", user.getPasswordHash()))
                    .ifPresent(user -> {
                        throw new IllegalStateException(
                                "Change or disable shared demo credentials in Admin Setup before using the production profile.");
                    });
        }
    }
}
