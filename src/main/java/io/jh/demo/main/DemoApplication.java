package io.jh.demo.main;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "io.jh.demo")
@EntityScan(basePackages = "io.jh.demo")
@EnableJpaRepositories(basePackages = "io.jh.demo")
public class DemoApplication {

	public static void main(String[] args) {
		TimeZone.setDefault(TimeZone.getTimeZone(ApplicationTimezoneConfiguration.TIME_ZONE));
		SpringApplication.run(DemoApplication.class, args);
	}

}
