package io.jh.demo.main;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import tools.jackson.databind.ObjectMapper;

@SpringBootTest
class DemoApplicationTests {

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void contextLoads() {
	}

	@Test
	void serializesInstantsWithTheAsiaShanghaiOffset() throws Exception {
		assertEquals("\"2026-01-01T18:00:00+08:00\"",
				objectMapper.writeValueAsString(Instant.parse("2026-01-01T10:00:00Z")));
	}

	@Test
	void databaseSessionsUseAsiaShanghaiTimezone() {
		assertEquals("Asia/Shanghai",
				jdbcTemplate.queryForObject("SHOW TIME ZONE", String.class));
	}

}
