package tracker;

import java.security.Principal;
import java.util.*;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.cors.*;

@Configuration
class Security {
    @Bean SecurityFilterChain chain(HttpSecurity http,Optional<Accounts> accounts) throws Exception {
        CorsConfiguration cors=new CorsConfiguration();
        cors.setAllowedOrigins(List.of("http://localhost:4200"));
        cors.setAllowedMethods(List.of("GET","POST","OPTIONS"));
        cors.setAllowedHeaders(List.of("Content-Type","X-CSRF-TOKEN"));
        cors.setAllowCredentials(true);
        http.cors(c->c.configurationSource(request->cors));
        if(accounts.isEmpty())return http.csrf(c->c.disable()).authorizeHttpRequests(a->a.anyRequest().permitAll()).build();
        return http.authorizeHttpRequests(a->a.requestMatchers("/api/health","/api/session","/api/register").permitAll().anyRequest().authenticated())
            .formLogin(f->f.loginProcessingUrl("/api/login")
                .successHandler((req,res,auth)->res.setStatus(204))
                .failureHandler((req,res,ex)->res.setStatus(401)).permitAll())
            .logout(l->l.logoutUrl("/api/logout").logoutSuccessHandler((req,res,auth)->res.setStatus(204)))
            .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->res.setStatus(401))).build();
    }
}

@RestController
class SessionApi {
    private final Optional<Accounts> accounts;
    SessionApi(Optional<Accounts> accounts){this.accounts=accounts;}

    @GetMapping("/api/session")
    Object session(Principal principal,jakarta.servlet.http.HttpServletRequest request){
        if(accounts.isEmpty())return Map.of("required",false);
        var csrf=(CsrfToken)request.getAttribute(CsrfToken.class.getName());
        return Map.of("required",true,"authenticated",principal!=null,"token",csrf.getToken());
    }

    @PostMapping("/api/register")
    void register(@RequestParam("username")String name,@RequestParam("password")String password){
        accounts.orElseThrow(IllegalArgumentException::new).register(name,password);
    }
}
