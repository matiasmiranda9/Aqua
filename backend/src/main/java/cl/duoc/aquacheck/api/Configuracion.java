package cl.duoc.aquacheck.api;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class Configuracion {
    @Bean
    SecurityFilterChain seguridad(HttpSecurity http) throws Exception {
        return http
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/v1/**"))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/api/v1/health", "/error")
                .permitAll()
                .anyRequest().authenticated())
            .httpBasic(Customizer.withDefaults())
            .build();
    }

    @Bean
    InMemoryUserDetailsManager usuarios(
        @Value("${aquacheck.auth.buzo}") String buzo,
        @Value("${aquacheck.auth.supervisor}") String supervisor,
        @Value("${aquacheck.auth.jefe}") String jefe
    ) {
        var encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
        return new InMemoryUserDetailsManager(
            User.withUsername("buzo").password(encoder.encode(buzo)).roles("BUZO").build(),
            User.withUsername("supervisor").password(encoder.encode(supervisor)).roles("SUPERVISOR").build(),
            User.withUsername("jefe").password(encoder.encode(jefe)).roles("JEFE").build()
        );
    }

    @Bean
    OpenAPI documentacion() {
        return new OpenAPI()
            .info(new Info().title("AquaCheck API").version("1.0.0")
                .description("Simulación académica de prechequeo, faenas, evidencias y bitácoras de buceo."))
            .schemaRequirement("simulacion", new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("basic"))
            .addSecurityItem(new SecurityRequirement().addList("simulacion"));
    }
}
