package equipeFlow.EduLib.Controllers;

import equipeFlow.EduLib.DTOs.LoginDTO;
import equipeFlow.EduLib.Service.AuthService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;

import org.springframework.web.bind.annotation.*;

import equipeFlow.EduLib.Erro.ErroPadronizadoDTO;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {

        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody LoginDTO dados) {

        if (dados.usuario() == null
                || dados.senha() == null
                || dados.usuario().isBlank()
                || dados.senha().isBlank()) {

            return credenciaisInvalidas();
        }

        try {

            return ResponseEntity.ok()
                    .header("Cache-Control", "no-store")
                    .body(authService.autenticar(dados));

        } catch (AuthenticationException e) {

            return credenciaisInvalidas();
        }
    }

    private ResponseEntity<?> credenciaisInvalidas() {

        return ResponseEntity.status(401).body(
                ErroPadronizadoDTO.de("NAO_AUTORIZADO", "Usuario ou senha invalidos")
        );
    }
}