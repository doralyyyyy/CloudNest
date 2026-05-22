package com.clouddrive.config;

import com.clouddrive.common.enums.ErrorCode;
import com.clouddrive.common.model.Result;
import com.clouddrive.common.util.JwtUtil;
import com.clouddrive.common.util.UserContextHolder;
import com.clouddrive.infrastructure.redis.RedisKeys;
import com.clouddrive.infrastructure.redis.RedisService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

	private final JwtUtil jwtUtil;
	private final RedisService redisService;
	private final ObjectMapper objectMapper;
	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http.csrf(csrf -> csrf.disable());
		http.formLogin(form -> form.disable());
		http.httpBasic(basic -> basic.disable());
		http.cors(Customizer.withDefaults());
		http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
		http.exceptionHandling(exception -> exception
			.authenticationEntryPoint(restAuthenticationEntryPoint(objectMapper))
			.accessDeniedHandler(restAccessDeniedHandler(objectMapper)));
		http.authorizeHttpRequests(auth -> auth
			.requestMatchers(
				"/swagger-ui.html",
				"/swagger-ui/**",
				"/v3/api-docs/**",
				"/actuator/health",
				"/",
				"/index.html",
				"/error",
				"/api/auth/register",
				"/api/auth/login",
				"/api/shares/public/**"
			).permitAll()
			.anyRequest().authenticated());
		http.addFilterBefore(new JwtAuthenticationFilter(jwtUtil, redisService, objectMapper), UsernamePasswordAuthenticationFilter.class);
		return http.build();
	}

	@Bean
	public AuthenticationEntryPoint restAuthenticationEntryPoint(ObjectMapper objectMapper) {
		return (request, response, authException) -> {
			writeResult(response, objectMapper, HttpServletResponse.SC_UNAUTHORIZED, Result.fail(ErrorCode.UNAUTHORIZED.getCode(), ErrorCode.UNAUTHORIZED.getMessage()));
		};
	}

	@Bean
	public AccessDeniedHandler restAccessDeniedHandler(ObjectMapper objectMapper) {
		return (request, response, accessDeniedException) -> {
			writeResult(response, objectMapper, HttpServletResponse.SC_FORBIDDEN, Result.fail(ErrorCode.FORBIDDEN.getCode(), ErrorCode.FORBIDDEN.getMessage()));
		};
	}

	static class JwtAuthenticationFilter extends OncePerRequestFilter {
		private final JwtUtil jwtUtil;
		private final RedisService redisService;
		private final ObjectMapper objectMapper;

		JwtAuthenticationFilter(JwtUtil jwtUtil, RedisService redisService, ObjectMapper objectMapper) {
			this.jwtUtil = jwtUtil;
			this.redisService = redisService;
			this.objectMapper = objectMapper;
		}

		@Override
		protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
			String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
			try {
				if (authHeader != null && authHeader.startsWith("Bearer ")) {
					String token = authHeader.substring(7);
					if (Boolean.TRUE.equals(redisService.hasKey(RedisKeys.LOGIN_TOKEN_BLACKLIST + token))) {
						writeUnauthorized(response, objectMapper);
						return;
					}
					Long userId = jwtUtil.getUserId(token);
					if (userId != null) {
						String username = jwtUtil.getUsername(token);
						String role = jwtUtil.getRole(token);
						UserContextHolder.set(userId, username, role);
						List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));
						UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(username, null, authorities);
						SecurityContextHolder.getContext().setAuthentication(authentication);
					}
				}
				filterChain.doFilter(request, response);
			} finally {
				UserContextHolder.clear();
				SecurityContextHolder.clearContext();
			}
		}
	}

	private static void writeResult(HttpServletResponse response, ObjectMapper objectMapper, int status, Result<Void> result) throws IOException {
		response.setStatus(status);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		objectMapper.writeValue(response.getWriter(), result);
	}

	private static void writeUnauthorized(HttpServletResponse response, ObjectMapper objectMapper) throws IOException {
		writeResult(response, objectMapper, HttpServletResponse.SC_UNAUTHORIZED, Result.fail(ErrorCode.UNAUTHORIZED.getCode(), ErrorCode.UNAUTHORIZED.getMessage()));
	}
}
