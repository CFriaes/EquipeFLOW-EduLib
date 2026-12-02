package equipeFlow.EduLib.Security;

import jakarta.servlet.DispatcherType;
import equipeFlow.EduLib.Erro.ErroPadronizadoDTO;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;

import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.provisioning.InMemoryUserDetailsManager;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.AuthenticationEntryPoint;

@Configuration
@EnableWebSecurity //?
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http, AuthenticationEntryPoint entryPoint, JsonMapper jsonMapper) throws Exception {

        return http

                .csrf(csrf -> csrf.disable())

                .cors(Customizer.withDefaults())

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        .dispatcherTypeMatchers(
                                DispatcherType.ERROR
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.OPTIONS,
                                "/api/v1/**"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/login"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/health"
                        ).permitAll()

                        .requestMatchers(
                                "/docs",
                                "/docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**"
                        ).permitAll()

                        .requestMatchers(
                                "/api/v1/**"
                        ).hasAnyRole("ALUNO", "BIBLIOTECARIO")

                        .anyRequest().denyAll()
                )

                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(
                                        jwtAuthenticationConverter()
                                )
                        )
                        .authenticationEntryPoint(
                                entryPoint
                        )
                )

                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(
                                entryPoint
                        )
                        .accessDeniedHandler(
                                (request, response, erro) -> {

                                    response.setStatus(403);
                                    response.setContentType("application/json");
                                    response.setCharacterEncoding("UTF-8");

                                    jsonMapper.writeValue(response.getOutputStream(),
                                            ErroPadronizadoDTO.de("ACESSO_NEGADO", "Voce nao possui permissao"));
                                })
                )

                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(
            PasswordEncoder encoder,

            @Value("${auth.aluno.usuario}")
            String matricula,

            @Value("${auth.aluno.senha}")
            String senhaAluno,

            @Value("${auth.bibliotecario.usuario}")
            String usuarioBibliotecario,

            @Value("${auth.bibliotecario.senha}")
            String senhaBibliotecario) {

        if (matricula.isBlank() || senhaAluno.isBlank()
                || usuarioBibliotecario.isBlank() || senhaBibliotecario.isBlank()
                || matricula.equalsIgnoreCase(usuarioBibliotecario)) {
            throw new IllegalArgumentException("Configure credenciais nao vazias e usuarios distintos");
        }

        UserDetails aluno = User
                .withUsername(matricula)
                .password(encoder.encode(senhaAluno))
                .roles("ALUNO")
                .build();

        UserDetails bibliotecario = User
                .withUsername(usuarioBibliotecario)
                .password(encoder.encode(senhaBibliotecario))
                .roles("BIBLIOTECARIO")
                .build();

        return new InMemoryUserDetailsManager(
                aluno, bibliotecario
        );
    }

    @Bean
    public AuthenticationManager authenticationManager(
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(
                        userDetailsService
                );

        provider.setPasswordEncoder(passwordEncoder);

        return new ProviderManager(provider);
    }

    @Bean
    public JwtAuthenticationConverter
    jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter converter =
                new JwtGrantedAuthoritiesConverter();

        converter.setAuthoritiesClaimName("roles");
        converter.setAuthorityPrefix("");

        JwtAuthenticationConverter authenticationConverter =
                new JwtAuthenticationConverter();

        authenticationConverter
                .setJwtGrantedAuthoritiesConverter(converter);

        return authenticationConverter;
    }

    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint(JsonMapper jsonMapper) {

        return (request, response, exception) -> {

            response.setStatus(401);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");

            response.setHeader(
                    "WWW-Authenticate", "Bearer"
            );

            jsonMapper.writeValue(response.getOutputStream(),
                    ErroPadronizadoDTO.de("NAO_AUTORIZADO", "Token ausente, invalido ou expirado"));
        };
    }
}