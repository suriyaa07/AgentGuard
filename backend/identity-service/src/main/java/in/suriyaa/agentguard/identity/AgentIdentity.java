package in.suriyaa.agentguard.identity;

import in.suriyaa.agentguard.contracts.Guard;
import in.suriyaa.agentguard.contracts.Guard.Identity;
import java.security.Principal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AgentIdentity {
    @Bean
    InMemoryUserDetailsManager agents(@Value("${agentguard.demo-key}") String key) {
        if (key.isBlank()) throw new IllegalArgumentException("Set AGENTGUARD_DEMO_KEY");
        // The launcher generates a one-session credential for this loopback-only demo.
        return new InMemoryUserDetailsManager(User.withUsername(Guard.AGENT)
                .password("{noop}" + key).roles("SUPPORT").build());
    }

    @Bean
    SecurityFilterChain authentication(HttpSecurity http) throws Exception {
        return http.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.requestMatchers("/actuator/health").permitAll()
                        .anyRequest().hasRole("SUPPORT"))
                .httpBasic(Customizer.withDefaults()).build();
    }

    @GetMapping("/internal/identity")
    Identity identity(Principal principal) {
        return new Identity(principal.getName());
    }
}
