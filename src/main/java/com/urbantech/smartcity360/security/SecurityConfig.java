package com.urbantech.smartcity360.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

/**
 * Session-based login for the same-origin web application.
 *
 * Roles: STAFF (view and submit), SUPERVISOR (also shut down / restore power), MANAGER (everything).
 * The rules are enforced here on the server; the front end only hides buttons for convenience.
 * Accounts live in the app_users table (see the users package); passwords are stored only as BCrypt hashes.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                .ignoringRequestMatchers("/login"))
            .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login.html", "/css/**", "/error").permitAll()
                // Supervisors and managers
                .requestMatchers(HttpMethod.POST, "/api/zones/*/shutdown", "/api/zones/*/restore")
                    .hasAnyRole("SUPERVISOR", "MANAGER")
                .requestMatchers(HttpMethod.POST, "/api/streetlights/power")
                    .hasAnyRole("SUPERVISOR", "MANAGER")
                .requestMatchers(HttpMethod.POST, "/api/meters").hasAnyRole("SUPERVISOR", "MANAGER")
                .requestMatchers(HttpMethod.PUT, "/api/meters/*").hasAnyRole("SUPERVISOR", "MANAGER")
                // Managers only
                .requestMatchers("/api/users/**").hasRole("MANAGER")
                .requestMatchers("/api/audit/**").hasRole("MANAGER")
                .requestMatchers(HttpMethod.POST, "/api/zones/*/children").hasRole("MANAGER")
                .requestMatchers(HttpMethod.DELETE, "/api/zones/*").hasRole("MANAGER")
                .requestMatchers(HttpMethod.POST, "/api/streetlights/generate").hasRole("MANAGER")
                .requestMatchers(HttpMethod.PUT, "/api/complaints/chain").hasRole("MANAGER")
                // Everyone signed in may try a rule without saving it
                .requestMatchers(HttpMethod.POST, "/api/policies/validate", "/api/policies/evaluate").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/policies", "/api/policies/*/toggle").hasRole("MANAGER")
                .requestMatchers(HttpMethod.PUT, "/api/policies/*").hasRole("MANAGER")
                .requestMatchers(HttpMethod.DELETE, "/api/policies/*").hasRole("MANAGER")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login.html")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/", true)
                .failureUrl("/login.html?error")
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler()))
            .exceptionHandling(ex -> ex
                .defaultAuthenticationEntryPointFor(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        new AntPathRequestMatcher("/api/**")));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
