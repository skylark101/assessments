package com.reportservice.client;

import com.reportservice.dto.ApiResponseDto;
import com.reportservice.dto.StudentDto;
import com.reportservice.exception.StudentNotFoundException;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@Slf4j
public class StudentApiClient {

    private final RestTemplate restTemplate;

    @Value("${backend.base-url}")
    private String backendBaseUrl;

    @Value("${backend.login.username:admin@school-admin.com}")
    private String loginUsername;

    @Value("${backend.login.password:3OU4zn3q6Zh9}")
    private String loginPassword;

    private volatile Tokens tokens;

    public StudentApiClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public StudentDto getStudentById(int id) {
        String url = backendBaseUrl + "/api/v1/students/" + id;

        // First attempt without auth: only login if backend actually requires it (401/403).
        try {
            log.info("Calling backend student API: {}", url);
            return fetchStudent(url, null);
        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden e) {
            log.warn("Backend requires auth for student endpoint (status={}). Logging in and retrying...",
                    e.getStatusCode());
            ensureLoggedIn();
            return fetchStudent(url, tokens);
        } catch (HttpServerErrorException e) {
            log.error("Backend returned server error for student endpoint: status={}", e.getStatusCode());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Backend unavailable");
        } catch (ResourceAccessException e) {
            log.error("Backend unavailable for student API call", e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Backend unavailable");
        }
    }

    private StudentDto fetchStudent(String url, Tokens tokens) {
        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        if (tokens != null) {
            headers.add(HttpHeaders.COOKIE, "accessToken=" + tokens.accessToken + "; refreshToken=" + tokens.refreshToken);
            headers.add("x-csrf-token", tokens.csrfToken);
        }

        HttpEntity<Void> requestEntity = new HttpEntity<>(headers);

        ParameterizedTypeReference<ApiResponseDto<StudentDto>> typeRef =
                new ParameterizedTypeReference<>() {};

        try {
            ResponseEntity<ApiResponseDto<StudentDto>> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    requestEntity,
                    typeRef
            );

            ApiResponseDto<StudentDto> body = response.getBody();
            if (body == null || !body.isSuccess() || body.getData() == null) {
                log.error("Invalid backend response: {}", body);
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Invalid response from backend");
            }
            return body.getData();
        } catch (HttpClientErrorException.NotFound e) {
            // Backend returns {"error":"Student not found"} with 404.
            throw new StudentNotFoundException("Student not found");
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Backend unavailable");
        }
    }

    private synchronized void ensureLoggedIn() {
        if (tokens != null) {
            return;
        }

        String url = backendBaseUrl + "/api/v1/auth/login";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, String> payload = Map.of(
                "username", loginUsername,
                "password", loginPassword
        );

        HttpEntity<Map<String, String>> requestEntity = new HttpEntity<>(payload, headers);

        log.info("Logging in to backend for auth cookies: {}", url);
        ResponseEntity<String> response;
        try {
            response = restTemplate.exchange(url, HttpMethod.POST, requestEntity, String.class);
        } catch (ResourceAccessException e) {
            log.error("Backend unavailable during login", e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Backend unavailable");
        } catch (HttpClientErrorException e) {
            log.error("Backend login failed: status={} body={}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Backend login failed");
        }

        List<String> setCookies = response.getHeaders().get(HttpHeaders.SET_COOKIE);
        if (setCookies == null || setCookies.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Backend did not return auth cookies");
        }

        String accessToken = extractNonEmptyCookie(setCookies, "accessToken");
        String refreshToken = extractNonEmptyCookie(setCookies, "refreshToken");
        String csrfToken = extractNonEmptyCookie(setCookies, "csrfToken");

        if (accessToken == null || refreshToken == null || csrfToken == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Missing auth cookie(s) from backend login");
        }

        tokens = new Tokens(accessToken, refreshToken, csrfToken);
    }

    private String extractNonEmptyCookie(List<String> setCookies, String cookieName) {
        // Example: accessToken=<jwt>; Max-Age=900; Domain=localhost; Path=/; HttpOnly; Secure; SameSite=Lax
        Pattern pattern = Pattern.compile(cookieName + "=([^;]*)");
        for (String header : setCookies) {
            Matcher matcher = pattern.matcher(header);
            if (matcher.find()) {
                String value = matcher.group(1);
                if (value != null && !value.isBlank()) {
                    return value;
                }
            }
        }
        return null;
    }

    @Data
    private static class Tokens {
        private final String accessToken;
        private final String refreshToken;
        private final String csrfToken;
    }
}

