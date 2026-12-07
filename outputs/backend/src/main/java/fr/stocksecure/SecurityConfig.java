package fr.stocksecure;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
import org.springframework.web.filter.OncePerRequestFilter;
import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

@Configuration @EnableMethodSecurity
class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean SecretKey jwtKey(@Value("${jwt.secret}") String secret){if(secret.getBytes(StandardCharsets.UTF_8).length<32)throw new IllegalStateException("JWT_SECRET doit contenir 32 octets minimum");return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));}
 @Bean JwtFilter jwtFilter(SecretKey key){return new JwtFilter(key);}
 @Bean SecurityFilterChain filterChain(HttpSecurity http,JwtFilter jwt,CorsConfigurationSource cors)throws Exception{return http.csrf(c->c.disable()).cors(c->c.configurationSource(cors)).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS)).exceptionHandling(e->e.authenticationEntryPoint((req,res,x)->jsonError(res,401,"Authentification requise")).accessDeniedHandler((req,res,x)->jsonError(res,403,"Accès interdit"))).authorizeHttpRequests(a->a.requestMatchers("/api/health","/api/auth/login").permitAll().anyRequest().authenticated()).addFilterBefore(jwt,UsernamePasswordAuthenticationFilter.class).build();}
 @Bean CorsConfigurationSource cors(@Value("${app.cors-origins}") String origins){CorsConfiguration c=new CorsConfiguration();c.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::trim).toList());c.setAllowedMethods(List.of("GET","POST","PUT","DELETE","OPTIONS"));c.setAllowedHeaders(List.of("Authorization","Content-Type"));c.setAllowCredentials(false);UrlBasedCorsConfigurationSource s=new UrlBasedCorsConfigurationSource();s.registerCorsConfiguration("/api/**",c);return s;}
 static void jsonError(HttpServletResponse res,int code,String msg)throws IOException{res.setStatus(code);res.setContentType(MediaType.APPLICATION_JSON_VALUE);res.getWriter().write("{\"status\":"+code+",\"message\":\""+msg+"\"}");}
}
class JwtFilter extends OncePerRequestFilter {
 private final SecretKey key; JwtFilter(SecretKey key){this.key=key;}
 protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{String h=req.getHeader("Authorization");if(h!=null&&h.startsWith("Bearer "))try{Claims c=Jwts.parser().verifyWith(key).build().parseSignedClaims(h.substring(7)).getPayload();var auth=new UsernamePasswordAuthenticationToken(c.getSubject(),null,List.of(new SimpleGrantedAuthority("ROLE_"+c.get("role",String.class))));org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);}catch(JwtException|IllegalArgumentException ignored){org.springframework.security.core.context.SecurityContextHolder.clearContext();}chain.doFilter(req,res);}
}

@org.springframework.stereotype.Service
class AuthService {
 private final UserRepository users;private final PasswordEncoder encoder;private final SecretKey key;private final long expiry,lockMinutes;
 AuthService(UserRepository u,PasswordEncoder e,SecretKey k,@Value("${jwt.expiration-ms}") long exp,@Value("${app.lock-minutes}") long lock){users=u;encoder=e;key=k;expiry=exp;lockMinutes=lock;}
 String hash(String password){return encoder.encode(password);}
 synchronized LoginResponse login(LoginRequest r){AppUser u=users.findByEmail(r.email().toLowerCase(Locale.ROOT)).orElse(null);Instant now=Instant.now();if(u==null||!u.enabled||u.lockedUntil!=null&&u.lockedUntil.isAfter(now)){if(u!=null&&!u.enabled){}throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED,"Identifiants invalides");}
  if(!encoder.matches(r.password(),u.passwordHash)){u.failedAttempts++;if(u.failedAttempts>=5){u.lockedUntil=now.plusSeconds(lockMinutes*60);u.failedAttempts=0;}users.save(u);throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED,"Identifiants invalides");}
  u.failedAttempts=0;u.lockedUntil=null;users.save(u);String token=Jwts.builder().subject(u.email).claim("role",u.role.name()).issuedAt(new Date()).expiration(new Date(System.currentTimeMillis()+expiry)).signWith(key).compact();return new LoginResponse(token,u.role.name(),u.email);
 }
}

@org.springframework.stereotype.Component
class BootstrapAdmin implements CommandLineRunner {
 private final UserRepository users;private final AuthService auth;@Value("${app.admin-email}") String email;@Value("${app.admin-password}") String password;
 BootstrapAdmin(UserRepository u,AuthService a){users=u;auth=a;}
 public void run(String... args){String normalized=email.toLowerCase(Locale.ROOT);if(users.findByEmail(normalized).isEmpty()){AppUser u=new AppUser();u.email=normalized;u.role=Role.ADMIN;u.passwordHash=auth.hash(password);users.save(u);}}
}
