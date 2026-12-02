package com.accessguard.web;

import com.accessguard.auditoria.AuditService;
import com.accessguard.domain.auditoria.EventoAuditoria;
import com.accessguard.domain.usuario.Usuario;
import com.accessguard.domain.usuario.UsuarioRepository;
import com.accessguard.security.AccessGuardUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/perfil")
public class PerfilController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public PerfilController(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, AuditService auditService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @GetMapping
    public String perfil(@AuthenticationPrincipal AccessGuardUserDetails userDetails, Model model) {
        Usuario usuario = usuarioRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        model.addAttribute("usuario", usuario);
        return "perfil";
    }

    @PostMapping("/atualizar-nome")
    public String atualizarNome(@AuthenticationPrincipal AccessGuardUserDetails userDetails,
                                @RequestParam String nome,
                                RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        usuario.setNome(nome);
        usuarioRepository.save(usuario);
        auditService.registrar(usuario.getEmail(), getClientIp(), EventoAuditoria.PERFIL_ALTERADO, "Nome do perfil alterado");
        redirectAttributes.addFlashAttribute("message", "Nome atualizado com sucesso");
        return "redirect:/perfil";
    }

    @PostMapping("/alterar-senha")
    public String alterarSenha(@AuthenticationPrincipal AccessGuardUserDetails userDetails,
                               @RequestParam String senhaAtual,
                               @RequestParam String novaSenha,
                               @RequestParam String confirmarSenha,
                               RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioRepository.findByEmail(userDetails.getUsername()).orElseThrow();

        if (!passwordEncoder.matches(senhaAtual, usuario.getSenhaHash())) {
            redirectAttributes.addFlashAttribute("error", "Senha atual incorreta");
            return "redirect:/perfil";
        }

        if (!novaSenha.equals(confirmarSenha)) {
            redirectAttributes.addFlashAttribute("error", "Nova senha e confirmação não conferem");
            return "redirect:/perfil";
        }

        if (novaSenha.length() < 8) {
            redirectAttributes.addFlashAttribute("error", "Nova senha deve ter pelo menos 8 caracteres");
            return "redirect:/perfil";
        }

        usuario.setSenhaHash(passwordEncoder.encode(novaSenha));
        usuarioRepository.save(usuario);
        auditService.registrar(usuario.getEmail(), getClientIp(), EventoAuditoria.SENHA_ALTERADA, "Senha do usuário alterada");
        redirectAttributes.addFlashAttribute("message", "Senha alterada com sucesso");
        return "redirect:/perfil";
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
}