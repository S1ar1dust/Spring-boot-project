package edu.wsu.capstone.app.config;

import edu.wsu.capstone.app.user.UsersRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import java.security.SecureRandom;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Import;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecureRandom secureRandom(){
        return new SecureRandom();
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            

            // STARTER DEFAULT: CSRF disabled for the JSON API so you can call it
            // immediately. Replace with a session-cookie + CSRF token flow, or a
            // gateway/BFF that issues an HttpOnly cookie, per your design (see docs).

            //.csrf(csrf -> csrf.disable())
            .csrf(csrf -> csrf.spa())
            
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                .requestMatchers("/api/auth/csrf").permitAll()
                //.requestMatchers("/api/public/**").permitAll()
                .requestMatchers("/error").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
           .formLogin(form -> form
                .loginProcessingUrl("/api/auth/login")
                .successHandler((req, res, auth) -> res.setStatus(200))
                .failureHandler((req, res, ex) -> res.setStatus(401))
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT))
            )
            .exceptionHandling(e -> e
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
            )
            .requestCache(cache -> cache.disable());
        return http.build();
    }

    // STARTER DEFAULT: a single in-memory user so the app runs on day one.
    @Bean
    UserDetailsService userDetailsService(UsersRepository users) {
        return username -> users.findByUsername(username)
            .map(u -> {
                String role = users.findRoleNameByUsername(u.getUsername());

                if (role == null || role.isBlank()) {
                    throw new UsernameNotFoundException(
                        "User has no assigned role"
                    );
                }

                return User.withUsername(u.getUsername())
                    .password(u.getPassword())
                    .disabled(false)
                    .authorities(
                        new org.springframework.security.core.authority.SimpleGrantedAuthority(
                            "ROLE_" + role.trim().toUpperCase()
                        )
                    )
                    .build();
            })
            .orElseThrow(() ->
                new UsernameNotFoundException(
                    "Invalid username or password"
                )
            );
    }

    @Primary
    @Bean("passwordEncoder")
    public PasswordEncoder passwordEncoder() {

        int saltLength = 16;
        int hashLength = 255;
        int parallelism = 2;
        int memory = 65536;
        int iterations = 3;

        return new Argon2PasswordEncoder(saltLength, hashLength, parallelism, memory, iterations);
        
    }
    
    @Bean("auditHasher")
    public PasswordEncoder auditHasher() {
        int saltLength = 16;
        int hashLength = 32;
        int parallelism = 2;
        int memory = 32768;
        int iterations = 2;
        return new Argon2PasswordEncoder(saltLength, hashLength, parallelism, memory, iterations);
    }
    
}
