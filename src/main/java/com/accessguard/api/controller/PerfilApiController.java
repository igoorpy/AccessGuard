package com.accessguard.api.controller;

import com.accessguard.auditoria.AuditService;
import com.accessguard.api.dto.LoginResponse;
import com.accessguard.api.dto.PerfilUpdateRequest;
import com.accessguard.api.dto.SenhaUpdateRequest;
import com.accessguard.api.dto.UsuarioDTO;
import com.accessguard.domain.auditoria.EventoAuditoria;
import com.accessguard.domain.usuario.Usuario;
import com.accessguard.domain.usuario.UsuarioRepository;
import com.accessguard.security.AccessGuardUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/perfil")
public class PerfilApiController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public PerfilApiController(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, AuditService auditService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @GetMapping
    public ResponseEntity<UsuarioDTO> perfil(@AuthenticationPrincipal AccessGuardUserDetails userDetails) {
        Usuario usuario = usuarioRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        return ResponseEntity.ok(toDTO(usuario));
    }

    @PutMapping
    public ResponseEntity<UsuarioDTO> atualizarNome(@AuthenticationPrincipal AccessGuardUserDetails userDetails,
                                                     @Valid @RequestBody PerfilUpdateRequest request) {
        Usuario usuario = usuarioRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        usuario.setNome(request.nome());
        usuario = usuarioRepository.save(usuario);
        auditService.registrar(usuario.getEmail(), getClientIp(), EventoAuditoria.PERFIL_ALTERADO, "Nome do perfil alterado");
        return ResponseEntity.ok(toDTO(usuario));
    }

    @PutMapping("/senha")
    public ResponseEntity<Void> alterarSenha(@AuthenticationPrincipal AccessGuardUserDetails userDetails,
                                              @Valid @RequestBody SenhaUpdateRequest request) {
        Usuario usuario = usuarioRepository.findByEmail(userDetails.getUsername()).orElseThrow();

        if (!passwordEncoder.matches(request.senhaAtual(), usuario.getSenhaHash())) {
            return ResponseEntity.badRequest().build();
        }

        if (!request.novaSenha().equals(request.confirmarSenha())) {
            return ResponseEntity.badRequest().build();
        }

        usuario.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
        usuarioRepository.save(usuario);
        auditService.registrar(usuario.getEmail(), getClientIp(), EventoAuditoria.SENHA_ALTERADA, "Senha do usuário alterada");
        return ResponseEntity.ok().build();
    }

    private String getClientIp() {
        var request = org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
        if (request instanceof org.springframework.web.context.request.ServletRequestAttributes attrs) {
            jakarta.servlet.http.HttpServletRequest req = attrs.getRequest();
            String xForwardedFor = req.getHeader("X-Forwarded-For");
            if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
                return xForwardedFor.split(",")[0].trim();
            }
            String xRealIp = req.getHeader("X-Real-IP");
            if (xRealIp != null && !xRealIp.isEmpty()) {
                return xRealIp;
            }
            return req.getRemoteAddr();
        }
        return "unknown";
    }

    private UsuarioDTO toDTO(Usuario u) {
        return new UsuarioDTO(
            u.getId(),
            u.getEmail(),
            u.getNome(),
            u.getRole(),
            u.getStatus(),
            u.getTentativasFalha(),
            u.getUltimoLoginEm() != null ? u.getUltimoLoginEm().toString() : null
        );
    }
}