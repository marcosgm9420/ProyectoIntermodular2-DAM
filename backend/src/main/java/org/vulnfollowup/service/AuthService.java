package org.vulnfollowup.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vulnfollowup.dto.LoginRequest;
import org.vulnfollowup.dto.LoginResponse;
import org.vulnfollowup.entity.AppUser;
import org.vulnfollowup.entity.AuditAction;
import org.vulnfollowup.entity.AuditLog;
import org.vulnfollowup.exception.UnauthorizedException;
import org.vulnfollowup.repository.AppUserRepository;
import org.vulnfollowup.repository.AuditLogRepository;
import org.vulnfollowup.security.JwtService;

@Service
public class AuthService {

    private final AppUserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(AppUserRepository userRepository, AuditLogRepository auditLogRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        // Mismo mensaje si el usuario no existe o la contraseña falla: no se da pista de cual es
        AppUser user = userRepository.findByUsername(request.username())
                .filter(AppUser::getActive)
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Usuario o contraseña incorrectos"));

        String role = user.getRole().getName();
        String token = jwtService.generate(user.getUsername(), role);

        AuditLog audit = new AuditLog();
        audit.setUser(user);
        audit.setAction(AuditAction.LOGIN);
        audit.setEntityType("app_user");
        audit.setEntityId(user.getId());
        auditLogRepository.save(audit);

        return new LoginResponse(token, user.getUsername(), role, jwtService.expiresAt(token));
    }
}
