package at.htl.sidequest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SidequestApplication {

	public static void main(String[] args) {
		SpringApplication.run(SidequestApplication.class, args);
	}

}
