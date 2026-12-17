package io.jh.demo.main;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.module.SimpleModule;

@Configuration
public class ApplicationTimezoneConfiguration {

	public static final ZoneId TIME_ZONE = ZoneId.of("Asia/Shanghai");

	@Bean
	public JacksonModule instantTimezoneModule() {
		SimpleModule module = new SimpleModule("asia-shanghai-instant");
		module.addSerializer(Instant.class, new ValueSerializer<>() {
			@Override
			public void serialize(Instant value, JsonGenerator generator, SerializationContext context)
					throws JacksonException {
				generator.writeString(DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(value.atZone(TIME_ZONE)));
			}
		});
		return module;
	}
}
