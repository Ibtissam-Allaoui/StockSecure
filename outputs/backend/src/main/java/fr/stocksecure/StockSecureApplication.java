package fr.stocksecure;

import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.*;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@ConfigurationPropertiesScan
public class StockSecureApplication {
 public static void main(String[] args) { SpringApplication.run(StockSecureApplication.class, args); }
}
