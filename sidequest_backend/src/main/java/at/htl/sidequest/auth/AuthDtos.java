package at.htl.sidequest.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Bitte gib einen Anzeigenamen ein.")
            @Pattern(regexp = "^[A-Za-z0-9_]{3,20}$",
                    message = "3 bis 20 Zeichen, nur Buchstaben, Zahlen und _.")
            String displayName,
            @NotBlank(message = "Bitte gib deine E-Mail-Adresse ein.")
            @Pattern(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$",
                    message = "Bitte gib eine gültige E-Mail-Adresse ein.")
            String email,
            @NotBlank(message = "Bitte gib ein Passwort ein.")
            @Pattern(regexp = "^(?=.*\\d).{8,}$",
                    message = "Mindestens 8 Zeichen, davon mindestens eine Zahl.")
            String password) {
    }

    public record LoginRequest(
            @NotBlank(message = "Bitte gib deine E-Mail-Adresse ein.") String email,
            @NotBlank(message = "Bitte gib dein Passwort ein.") String password) {
    }

    public record AuthResponse(String token, long userId, String displayName, boolean onboardingDone) {
    }
}
