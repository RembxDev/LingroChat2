package pl.lingrochat.api.controller.rest;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.lingrochat.api.dto.request.LoginRequest;
import pl.lingrochat.api.dto.request.RegisterRequest;
import pl.lingrochat.api.dto.response.AuthResponse;
import pl.lingrochat.core.entity.User;
import pl.lingrochat.core.service.AuthService;
import pl.lingrochat.infra.redis.service.RedisRateLimitService;
import pl.lingrochat.security.jwt.JwtTokenProvider;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;
    private final RedisRateLimitService rateLimitService;

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest) {

        String ipAddress = getClientIpAddress(httpRequest);

        // Rate limiting dla rejestracji
        if (!rateLimitService.allowRegister(ipAddress)) {
            log.warn("Rate limit exceeded for registration from IP: {}", ipAddress);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(new ErrorResponse(429, "Zbyt wiele prób rejestracji. Spróbuj ponownie za minutę."));
        }

        User user = authService.register(
                request.getOrganizationName(),
                request.getDomain(),
                request.getEmail(),
                passwordEncoder.encode(request.getPassword()),
                request.getFirstName(),
                request.getLastName()
        );

        String token = jwtTokenProvider.generateToken(
                user.getId(),
                user.getEmail(),
                user.getRole().name()
        );

        log.info("New user registered: {} from IP: {}", user.getEmail(), ipAddress);
        return ResponseEntity.ok(buildAuthResponse(user, token));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {

        String ipAddress = getClientIpAddress(httpRequest);

        // Rate limiting dla logowania (anty-bruteforce)
        if (!rateLimitService.allowLogin(ipAddress)) {
            long blockTTL = rateLimitService.getLoginBlockTTL(ipAddress);
            log.warn("Login blocked for IP: {}, remaining block time: {}s", ipAddress, blockTTL);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(new ErrorResponse(429,
                            "Zbyt wiele nieudanych prób logowania. Spróbuj ponownie za " +
                            (blockTTL / 60) + " minut."));
        }

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        User user = authService.loginSuccess(request.getEmail());

        String token = jwtTokenProvider.generateToken(
                user.getId(),
                user.getEmail(),
                user.getRole().name()
        );

        log.info("User logged in: {} from IP: {}", user.getEmail(), ipAddress);
        return ResponseEntity.ok(buildAuthResponse(user, token));
    }

    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private record ErrorResponse(int status, String message) {}

    private AuthResponse buildAuthResponse(User user, String token) {
        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .userId(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(user.getRole())
                .organizationId(user.getOrganization().getId())
                .organizationName(user.getOrganization().getName())
                .build();
    }
}
