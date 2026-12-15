package br.edu.ifrn.achados;
import org.springframework.context.annotation.*; import org.springframework.security.config.annotation.web.builders.HttpSecurity; import org.springframework.security.web.SecurityFilterChain; import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder; import org.springframework.security.crypto.password.PasswordEncoder;
@Configuration public class SecurityConfig {
 @Bean SecurityFilterChain filterChain(HttpSecurity http) throws Exception { return http.csrf(csrf->csrf.disable()).authorizeHttpRequests(a->a.requestMatchers("/api/**","/**").permitAll()).formLogin(f->f.disable()).httpBasic(b->b.disable()).build(); }
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder(12);}
}
