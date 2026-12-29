package com.gaming.stream.security;

import com.gaming.stream.config.MediaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/** /internal/** is for MediaMTX: a shared secret, and no user token is of any use here. */
@Configuration
public class InternalSecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain internalSecurity(HttpSecurity http, MediaProperties media) throws Exception {
        var mediaServer = User.withUsername(MediaProperties.INTERNAL_USER)
                .password("{noop}" + media.internalSecret()).roles("MEDIA_SERVER").build();
        var provider = new DaoAuthenticationProvider(new InMemoryUserDetailsManager(mediaServer));
        http.securityMatcher("/internal/**")
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authenticationManager(new ProviderManager(provider))
            .httpBasic(basic -> { })
            .authorizeHttpRequests(a -> a.anyRequest().hasRole("MEDIA_SERVER"));
        return http.build();
    }
}
