package io.kilo.bss.health;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Prosty endpoint zdrowia aplikacji zgodnie z planem SPRINT 1.
 * Służy jako szybki test uruchomienia bss-api niezależnie od actuatora.
 */
@RestController
public class HealthController {

    @GetMapping("/health/app")
    public ResponseEntity<AppHealthResponse> health() {
        AppHealthResponse body = new AppHealthResponse(
                "kilo-bss-api",
                "UP"
        );
        return ResponseEntity.ok(body);
    }

    public record AppHealthResponse(
            String app,
            String status
    ) {
    }
}