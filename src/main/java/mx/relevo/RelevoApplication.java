package mx.relevo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class RelevoApplication {
    public static void main(String[] args) {
        SpringApplication.run(RelevoApplication.class, args);
    }
}
