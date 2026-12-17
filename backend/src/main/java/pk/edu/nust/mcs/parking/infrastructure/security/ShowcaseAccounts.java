package pk.edu.nust.mcs.parking.infrastructure.security;

import java.time.Instant;
import java.util.Locale;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pk.edu.nust.mcs.parking.domain.user.Role;
import pk.edu.nust.mcs.parking.infrastructure.persistence.UserEntity;
import pk.edu.nust.mcs.parking.infrastructure.persistence.UserRepository;

/** Opt-in college showcase credentials; never enabled in production. */
@Component
@Profile("showcase & !production")
public class ShowcaseAccounts implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public ShowcaseAccounts(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (String label : new String[]{"Driver", "Guard", "Admin"}) {
            String email = label.toLowerCase(Locale.ROOT) + "@smartparking.local";
            Role role = Role.valueOf(label.toUpperCase(Locale.ROOT));
            UserEntity user = users.findByEmailIgnoreCase(email).orElseGet(() ->
                    new UserEntity("Demo " + label, email, encoder.encode(label + "123!"),
                            role, true, Instant.now()));
            if (user.getRole() != role) {
                throw new IllegalStateException("Showcase account role mismatch: " + email);
            }
            if (!encoder.matches(label + "123!", user.getPasswordHash())) {
                user.setPasswordHash(encoder.encode(label + "123!"));
            }
            user.setEnabled(true);
            users.save(user);
        }
    }
}
