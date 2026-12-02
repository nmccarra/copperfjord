package com.niallmccarra.copperfjord.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;

/**
 * Accepts a request whose API key matches one of the configured keys.
 *
 * <p>Keys are compared as SHA-256 digests with {@link MessageDigest#isEqual}, against every key
 * without stopping early, so the time taken reveals neither how much of a key matched nor its
 * length.
 */
class ApiKeyAuthenticationProvider implements AuthenticationProvider {

  /** Who an authenticated request is. There is one kind of client: a trusted writer. */
  static final String CLIENT = "api-client";

  private final List<byte[]> keyDigests;

  ApiKeyAuthenticationProvider(List<String> keys) {
    this.keyDigests = keys.stream().map(ApiKeyAuthenticationProvider::sha256).toList();
  }

  @Override
  public Authentication authenticate(Authentication authentication) {
    var presented = sha256(String.valueOf(authentication.getCredentials()));
    boolean matched = false;
    for (byte[] key : keyDigests) {
      matched |= MessageDigest.isEqual(presented, key);
    }
    if (!matched) {
      throw new BadCredentialsException("Invalid API key");
    }
    return new PreAuthenticatedAuthenticationToken(CLIENT, null, List.of());
  }

  @Override
  public boolean supports(Class<?> authentication) {
    return PreAuthenticatedAuthenticationToken.class.isAssignableFrom(authentication);
  }

  private static byte[] sha256(String value) {
    try {
      return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("Every JVM provides SHA-256", e);
    }
  }
}
