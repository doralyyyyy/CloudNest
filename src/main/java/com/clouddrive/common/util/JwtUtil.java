package com.clouddrive.common.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import javax.crypto.SecretKey;

public class JwtUtil {

	private final SecretKey secretKey;
	private final long expireSeconds;

	public JwtUtil(String secret, long expireSeconds) {
		this.secretKey = Keys.hmacShaKeyFor(deriveKey(secret));
		this.expireSeconds = expireSeconds;
	}

	public String createToken(Long userId, String username, String role) {
		Map<String, Object> claims = new HashMap<>();
		claims.put("uid", userId);
		claims.put("uname", username);
		claims.put("role", role);
		Instant now = Instant.now();
		return Jwts.builder()
			.claims(claims)
			.subject(String.valueOf(userId))
			.issuedAt(Date.from(now))
			.expiration(Date.from(now.plusSeconds(expireSeconds)))
			.signWith(secretKey)
			.compact();
	}

	public Claims parseToken(String token) {
		return Jwts.parser()
			.verifyWith(secretKey)
			.build()
			.parseSignedClaims(token)
			.getPayload();
	}

	public Date getExpiration(String token) {
		return parseToken(token).getExpiration();
	}

	public Long getUserId(String token) {
		Object value = parseToken(token).get("uid");
		return value == null ? null : Long.valueOf(String.valueOf(value));
	}

	public String getUsername(String token) {
		Object value = parseToken(token).get("uname");
		return value == null ? null : String.valueOf(value);
	}

	public String getRole(String token) {
		Object value = parseToken(token).get("role");
		return value == null ? null : String.valueOf(value);
	}

	private byte[] deriveKey(String secret) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return digest.digest(secret.getBytes(StandardCharsets.UTF_8));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("Failed to derive JWT key", e);
		}
	}
}
