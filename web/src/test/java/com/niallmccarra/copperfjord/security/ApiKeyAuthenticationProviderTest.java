package com.niallmccarra.copperfjord.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;

class ApiKeyAuthenticationProviderTest {

  private final ApiKeyAuthenticationProvider provider =
      new ApiKeyAuthenticationProvider(List.of("first-key-0123456789", "second-key-0123456789"));

  @Test
  void acceptsEachConfiguredKey() {
    for (var key : List.of("first-key-0123456789", "second-key-0123456789")) {
      var result = provider.authenticate(presented(key));

      assertThat(result.isAuthenticated()).isTrue();
      assertThat(result.getName()).isEqualTo(ApiKeyAuthenticationProvider.CLIENT);
      assertThat(result.getCredentials()).as("the key isn't kept once checked").isNull();
    }
  }

  @Test
  void rejectsAnUnknownKey() {
    assertThatThrownBy(() -> provider.authenticate(presented("first-key-012345678X")))
        .isInstanceOf(BadCredentialsException.class);
  }

  @Test
  void rejectsAPrefixOfAKey() {
    assertThatThrownBy(() -> provider.authenticate(presented("first-key")))
        .isInstanceOf(BadCredentialsException.class);
  }

  private static PreAuthenticatedAuthenticationToken presented(String key) {
    return new PreAuthenticatedAuthenticationToken(null, key);
  }
}
