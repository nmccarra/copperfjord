package com.niallmccarra.copperfjord.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * The API keys that may write, under {@code copperfjord.security.api-keys}: a comma-separated list
 * in the {@code COPPERFJORD_SECURITY_API_KEYS} environment variable, which ECS fills from Secrets
 * Manager. More than one key allows rotation: add the new key, move the clients over, then remove
 * the old one.
 *
 * <p>The application won't start without at least one key, so writes can't be left open by a
 * missing setting.
 */
@Validated
@ConfigurationProperties("copperfjord.security")
record ApiKeyProperties(
    @NotEmpty(message = "set at least one API key, for example in COPPERFJORD_SECURITY_API_KEYS") List<@NotBlank @Size(min = 16, message = "must be at least 16 characters") String>
            apiKeys) {

  ApiKeyProperties {
    apiKeys = apiKeys == null ? List.of() : List.copyOf(apiKeys);
  }
}
