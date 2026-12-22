package at.htl.sidequest.auth;

import at.htl.sidequest.auth.AuthDtos.AuthResponse;
import at.htl.sidequest.auth.AuthDtos.LoginRequest;
import at.htl.sidequest.auth.AuthDtos.RegisterRequest;
import at.htl.sidequest.common.ApiException;
import at.htl.sidequest.user.User;
import at.htl.sidequest.user.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String displayName = request.displayName().trim();

        Map<String, String> errors = new LinkedHashMap<>();
        if (userRepository.existsByDisplayNameIgnoreCase(displayName)) {
            errors.put("displayName", "Dieser Name ist schon vergeben.");
        }
        if (userRepository.existsByEmail(email)) {
            errors.put("email", "Diese E-Mail-Adresse wird bereits verwendet.");
        }
        if (!errors.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION", errors.values().iterator().next(), errors);
        }

        User user = userRepository.save(new User(displayName, email, passwordEncoder.encode(request.password())));
        return new AuthResponse(jwtService.createToken(user.getId()), user.getId(), user.getDisplayName(), false);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        User user = userRepository.findByEmail(request.email().trim().toLowerCase(Locale.ROOT))
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS",
                        "E-Mail oder Passwort ist falsch."));
        return new AuthResponse(jwtService.createToken(user.getId()), user.getId(), user.getDisplayName(),
                user.isOnboardingDone());
    }
}
