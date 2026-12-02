package com.niallmccarra.copperfjord.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.AuthenticationEntryPointFailureHandler;
import org.springframework.security.web.authentication.AuthenticationFilter;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;
import tools.jackson.databind.json.JsonMapper;

/**
 * Requires an API key, in the {@value #API_KEY_HEADER} header, on every request to {@code /api/v1}
 * except GET. Reads, health checks and the OpenAPI docs stay open.
 *
 * <p>Writes are protected by default: a new POST, PUT, PATCH or DELETE endpoint needs a key without
 * any change here. The API is stateless and uses no cookies, so there are no sessions or login
 * form, and it's exempt from CSRF protection. A wrong key gets a 401 on any path, not only on
 * writes.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ApiKeyProperties.class)
class SecurityConfiguration {

  static final String API_KEY_HEADER = "X-API-Key";

  /**
   * Checks presented keys. As a bean, it also stops Spring Boot creating its default user with a
   * generated password, which this API has no use for.
   */
  @Bean
  ApiKeyAuthenticationProvider apiKeyAuthenticationProvider(ApiKeyProperties properties) {
    return new ApiKeyAuthenticationProvider(properties.apiKeys());
  }

  @Bean
  SecurityFilterChain apiSecurity(
      HttpSecurity http, ApiKeyAuthenticationProvider keys, JsonMapper json) {
    var unauthorized = new ProblemDetailAuthenticationEntryPoint(json);

    var apiKeyFilter =
        new AuthenticationFilter(
            new ProviderManager(keys),
            request -> {
              var key = request.getHeader(API_KEY_HEADER);
              return key == null ? null : new PreAuthenticatedAuthenticationToken(null, key);
            });
    // Carry on to the endpoint once authenticated; the default would redirect.
    apiKeyFilter.setSuccessHandler((request, response, authentication) -> {});
    apiKeyFilter.setFailureHandler(new AuthenticationEntryPointFailureHandler(unauthorized));

    // The API authenticates with a header, not cookies, so a cross-site request can't carry the key
    // and CSRF can't apply to it. CSRF stays on everywhere else, so anything cookie-based added
    // later, such as a session login, is protected by default.
    return http.csrf(csrf -> csrf.ignoringRequestMatchers("/api/v1/**"))
        .formLogin(AbstractHttpConfigurer::disable)
        .httpBasic(AbstractHttpConfigurer::disable)
        .logout(AbstractHttpConfigurer::disable)
        .requestCache(AbstractHttpConfigurer::disable)
        .sessionManagement(
            sessions -> sessions.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .addFilterBefore(apiKeyFilter, AuthorizationFilter.class)
        .authorizeHttpRequests(requests ->
            requests
                .requestMatchers(HttpMethod.GET, "/api/v1/**")
                .permitAll()
                .requestMatchers("/api/v1/**")
                .authenticated()
                .anyRequest()
                .permitAll())
        .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(unauthorized))
        .build();
  }
}
