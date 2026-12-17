package pk.edu.nust.mcs.parking.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import pk.edu.nust.mcs.parking.domain.user.Role;
import pk.edu.nust.mcs.parking.infrastructure.persistence.UserEntity;
import pk.edu.nust.mcs.parking.infrastructure.persistence.UserRepository;
import pk.edu.nust.mcs.parking.infrastructure.security.ProductionAccountCheck;
import pk.edu.nust.mcs.parking.infrastructure.vision.MediaStore;

class DeploymentChecksTest {
    @TempDir Path directory;

    @Test
    void readinessRequiresDatabaseAndWritableMedia() throws Exception {
        DataSource source = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        when(source.getConnection()).thenReturn(connection);
        when(connection.isValid(3)).thenReturn(true);
        var controller = new HealthController(mock(Environment.class), "simulated",
                source, new MediaStore(directory.toString()));
        assertThat(controller.ready().getStatusCode().value()).isEqualTo(200);
        try (var files = Files.list(directory)) {
            assertThat(files.count()).isZero();
        }
        when(source.getConnection()).thenThrow(new SQLException("private diagnostic"));
        assertThat(controller.ready().getStatusCode().value()).isEqualTo(503);
        doReturn(connection).when(source).getConnection();
        Path file = Files.createFile(directory.resolve("file"));
        var unwritable = new HealthController(mock(Environment.class), "simulated",
                source, new MediaStore(file.toString()));
        assertThat(unwritable.ready().getStatusCode().value()).isEqualTo(503);
    }

    @Test
    void productionRejectsSharedPasswordAndAcceptsReplacement() {
        UserRepository users = mock(UserRepository.class);
        var encoder = new BCryptPasswordEncoder();
        var admin = new UserEntity("Admin", "admin@smartparking.local",
                encoder.encode("Admin123!"), Role.ADMIN, true, Instant.now());
        when(users.findByEmailIgnoreCase("admin@smartparking.local")).thenReturn(Optional.of(admin));
        var check = new ProductionAccountCheck(users, encoder);
        assertThatThrownBy(() -> check.run(null)).isInstanceOf(IllegalStateException.class);
        admin.setPasswordHash(encoder.encode("unique-test-password-428"));
        check.run(null);
    }
}
