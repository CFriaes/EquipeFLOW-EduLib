package equipeFlow.EduLib.Service;

import equipeFlow.EduLib.DTOs.LoginDTO;
import equipeFlow.EduLib.DTOs.TokenDTO;
import equipeFlow.EduLib.Security.JwtService;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtService jwtService) {

        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public TokenDTO autenticar(LoginDTO dados) {

        Authentication authentication =
                authenticationManager.authenticate(

                        new UsernamePasswordAuthenticationToken(
                                dados.usuario(),
                                dados.senha()
                        )
                );

        String token =
                jwtService.gerarToken(authentication);

        return new TokenDTO(
                token,
                "Bearer",
                900L
        );
    }
}