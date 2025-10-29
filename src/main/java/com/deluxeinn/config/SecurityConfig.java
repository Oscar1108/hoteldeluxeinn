package com.deluxeinn.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http
            // HABILITAR CSRF (por defecto). No lo deshabilites.
            .csrf(Customizer.withDefaults())

            // No pedimos login (todo público). Ajusta si luego quieres roles.
            .authorizeHttpRequests(auth -> auth
                    .requestMatchers("/static/css/**", "/js/**", "/images/**", "/webjars/**").permitAll()
                    .anyRequest().permitAll()
            )

            // Sin login ni basic auth, completamente abierto:
            .httpBasic(httpb -> {})   // no-op
            .formLogin(form -> {});   // no-op

    return http.build();
  }
}
