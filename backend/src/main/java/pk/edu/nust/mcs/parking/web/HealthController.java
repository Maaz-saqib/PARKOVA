package pk.edu.nust.mcs.parking.web;

import javax.sql.DataSource;
import pk.edu.nust.mcs.parking.infrastructure.vision.MediaStore;
import org.springframework.http.ResponseEntity;
import java.nio.file.Files;
import java.sql.SQLException;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import pk.edu.nust.mcs.parking.SmartParkingApplication;
import pk.edu.nust.mcs.parking.web.dto.AuthDtos.HealthResponse;

/**
 * Health and role-verification status endpoints.
 */
@RestController
public class HealthController {

    private final Environment environment;
    private final String visionMode;
    private final DataSource dataSource;
    private final MediaStore mediaStore;

    public HealthController(
            Environment environment,
            @Value("${parking.vision.mode:simulated}") String visionMode,
            DataSource dataSource,
            MediaStore mediaStore) {
        this.environment = environment;
        this.visionMode = visionMode;
        this.dataSource = dataSource;
        this.mediaStore = mediaStore;
    }

    @GetMapping("/api/ready")
    public ResponseEntity<Map<String, String>> ready() {
        try (var connection = dataSource.getConnection()) {
            if (!connection.isValid(3)) {
                return ResponseEntity.status(503).body(Map.of("status", "DOWN"));
            }
            Files.createDirectories(mediaStore.root());
            var probe = Files.createTempFile(mediaStore.root(), ".readiness-", ".tmp");
            Files.delete(probe);
            return ResponseEntity.ok(Map.of("status", "UP"));
        } catch (SQLException | IOException ex) {
            return ResponseEntity.status(503).body(Map.of("status", "DOWN"));
        }
    }

    @GetMapping("/api/health")
    public HealthResponse health() {
        return new HealthResponse(
                "UP",
                SmartParkingApplication.class.desiredAssertionStatus(),
                visionMode,
                List.of(environment.getActiveProfiles())
        );
    }

    @GetMapping("/api/admin/status")
    public Map<String, Object> adminStatus() {
        return Map.of(
                "status", "UP",
                "visionMode", visionMode,
                "assertionsEnabled", SmartParkingApplication.class.desiredAssertionStatus()
        );
    }
}
