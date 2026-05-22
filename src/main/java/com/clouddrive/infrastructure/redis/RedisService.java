package com.clouddrive.infrastructure.redis;

import java.time.Duration;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RedisService {

	private final RedisTemplate<String, Object> redisTemplate;

	public void set(String key, Object value, Duration ttl) {
		redisTemplate.opsForValue().set(key, value, ttl);
	}

	public Object get(String key) {
		return redisTemplate.opsForValue().get(key);
	}

	public Boolean hasKey(String key) {
		return redisTemplate.hasKey(key);
	}

	public void delete(String key) {
		redisTemplate.delete(key);
	}

	public void addSet(String key, Object value) {
		redisTemplate.opsForSet().add(key, value);
	}

	public Set<Object> members(String key) {
		return redisTemplate.opsForSet().members(key);
	}

	public Boolean isMember(String key, Object value) {
		return redisTemplate.opsForSet().isMember(key, value);
	}
}
