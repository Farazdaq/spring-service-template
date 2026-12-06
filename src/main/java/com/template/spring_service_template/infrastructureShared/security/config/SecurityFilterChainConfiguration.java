
package com.template.spring_service_template.infrastructureShared.security.config;

import com.template.spring_service_template.infrastructureShared.security.authentication.jwt.JwtAuthenticationConverter;
import com.template.spring_service_template.infrastructureShared.security.authentication.mtls.MtlsCertificateFingerprint;
import com.template.spring_service_template.infrastructureShared.security.handler.accessdenied.PlatformAccessDeniedHandler;
import com.template.spring_service_template.infrastructureShared.security.handler.entrypoint.PlatformAuthenticationEntryPoint;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.web.cors.CorsConfigurationSource;
import com.template.spring_service_template.infrastructureShared.security.authentication.apiKey.ApiKeyAuthenticationFilter;
import com.template.spring_service_template.infrastructureShared.security.authentication.mtls.MtlsAuthenticationProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

@Configuration(proxyBeanMethods = false)
public class SecurityFilterChainConfiguration {

    @Bean
    @ConditionalOnMissingBean(SecurityFilterChain.class)
    public SecurityFilterChain platformSecurityFilterChain(
            HttpSecurity http,
            SecurityProperties properties,
            ObjectProvider<Customizer<HeadersConfigurer<HttpSecurity>>> headersCustomizerProvider,
            ObjectProvider<CorsConfigurationSource> corsConfigurationSourceProvider,
            ObjectProvider<JwtAuthenticationConverter> jwtConverterProvider,
            ObjectProvider<ApiKeyAuthenticationFilter> apiKeyFilterProvider,
            ObjectProvider<MtlsAuthenticationProvider>
                    mtlsAuthenticationProviderProvider,
            PlatformAuthenticationEntryPoint authenticationEntryPoint,
            PlatformAccessDeniedHandler accessDeniedHandler
    ) throws Exception {

        /*
         * 1. CSRF configuration.
         *
         * Disabled for stateless APIs using bearer/API-key headers.
         * Enable it if the application uses cookie-based authentication.
         */
        if (properties.isCsrfEnabled()) {
            http.csrf(Customizer.withDefaults());
        } else {
            http.csrf(AbstractHttpConfigurer::disable);
        }

        /*
         * 2. Session configuration.
         *
         * Authentication will be supplied through request credentials,
         * not an HTTP session.
         */
        http.sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                );

        /*
         * 3. Disable browser-oriented authentication mechanisms.
         *
         * JWT and API-key authentication will be added in later phases.
         */
        http.formLogin(AbstractHttpConfigurer::disable);
        http.httpBasic(AbstractHttpConfigurer::disable);
        http.logout(AbstractHttpConfigurer::disable);
        http.requestCache(AbstractHttpConfigurer::disable);



        /*
         * 4. CORS configuration.
         */
        if (properties.getCors().isEnabled()) {

            CorsConfigurationSource corsSource =
                    corsConfigurationSourceProvider.getIfAvailable();

            if (corsSource == null) {
                throw new IllegalStateException(
                        "CORS is enabled, but no CorsConfigurationSource bean exists."
                );
            }

            http.cors(cors ->
                    cors.configurationSource(corsSource)
            );

        } else {
            http.cors(AbstractHttpConfigurer::disable);
        }

        /*
         * 5. Security response headers.
         */
        Customizer<HeadersConfigurer<HttpSecurity>> headersCustomizer =
                headersCustomizerProvider.getIfAvailable();

        if (headersCustomizer != null) {
            http.headers(headersCustomizer);
        }

        JwtAuthenticationConverter jwtConverter =
                jwtConverterProvider.getIfAvailable();

        if (jwtConverter != null) {

            http.oauth2ResourceServer(oauth2 ->
                    oauth2.jwt(jwt ->
                            jwt.jwtAuthenticationConverter(jwtConverter)
                    )
            );
        }

        /*
         * 6. Authorization rules.
         *
         * Public endpoints are explicitly allowed.
         * Every other endpoint requires authentication.
         */
        http.authorizeHttpRequests(authorize -> {

            if (properties.getPublicPaths() != null
                    && !properties.getPublicPaths().isEmpty()) {

                authorize.requestMatchers(
                        properties.getPublicPaths().toArray(String[]::new)
                ).permitAll();
            }

            // Permit the WebSocket HTTP handshake.
            // Authentication happens in the STOMP CONNECT frame.
            authorize.requestMatchers("/ws").permitAll();

            authorize.anyRequest().authenticated();
        });

        /*
         * 7. REST API authentication failure response.
         *
         * Return HTTP 401 instead of redirecting to a login page.
         */
        http.exceptionHandling(exception ->
                exception.authenticationEntryPoint(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)
                )
        );

        ApiKeyAuthenticationFilter apiKeyFilter =
                apiKeyFilterProvider.getIfAvailable();

        if (apiKeyFilter != null) {

            http.addFilterBefore(
                    apiKeyFilter,
                    AnonymousAuthenticationFilter.class
            );
        }

        MtlsAuthenticationProvider mtlsAuthenticationProvider =
                mtlsAuthenticationProviderProvider.getIfAvailable();

        if (mtlsAuthenticationProvider != null) {

            http.authenticationProvider(mtlsAuthenticationProvider);

            http.x509(x509 -> x509
                    .x509PrincipalExtractor(
                            MtlsCertificateFingerprint::sha256
                    )
            );
        }

        return http.build();
    }
}
