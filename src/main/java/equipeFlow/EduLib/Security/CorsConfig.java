package equipeFlow.EduLib.Security;

import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class CorsConfig {
    @Bean
    public UrlBasedCorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins}") String origens) {
        List<String> permitidas = Arrays.stream(origens.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).toList();
        if (permitidas.isEmpty() || permitidas.stream().anyMatch(s -> s.contains("*"))) {
            throw new IllegalArgumentException("Configure origens CORS explícitas");
        }
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(permitidas);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Content-Type", "Authorization", "X-API-Key"));
        config.setAllowCredentials(false);
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/v1/**", config);
        return source;
    }
}
