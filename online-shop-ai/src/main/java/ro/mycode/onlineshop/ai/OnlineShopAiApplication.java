package ro.mycode.onlineshop.ai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class OnlineShopAiApplication {

    public static void main(String[] args) {
        SpringApplication.run(OnlineShopAiApplication.class, args);
    }
}
