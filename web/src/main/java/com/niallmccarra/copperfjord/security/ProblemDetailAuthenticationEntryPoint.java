package com.niallmccarra.copperfjord.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import tools.jackson.databind.json.JsonMapper;

/**
 * Answers a missing or invalid API key with a 401 problem detail, like every other error in the
 * API. It runs in the security filter chain, before Spring MVC, so the MVC exception handler can't
 * produce it.
 */
class ProblemDetailAuthenticationEntryPoint implements AuthenticationEntryPoint {

  private final JsonMapper json;

  ProblemDetailAuthenticationEntryPoint(JsonMapper json) {
    this.json = json;
  }

  @Override
  public void commence(
      HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
      throws IOException {
    var problem = new LinkedHashMap<String, Object>();
    problem.put("type", "about:blank");
    problem.put("title", "Unauthorized");
    problem.put("status", HttpStatus.UNAUTHORIZED.value());
    problem.put(
        "detail",
        "Writes need a valid API key in the " + SecurityConfiguration.API_KEY_HEADER + " header.");
    problem.put("instance", request.getRequestURI());

    response.setStatus(HttpStatus.UNAUTHORIZED.value());
    response.setContentType("application/problem+json");
    json.writeValue(response.getOutputStream(), problem);
  }
}
