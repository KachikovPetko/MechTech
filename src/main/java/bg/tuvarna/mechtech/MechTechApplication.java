package bg.tuvarna.mechtech;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class MechTechApplication {

    public static void main(String[] args) {
        // сервизът е в България - всички дати и часове са по софийско време, дори сървърът да е в UTC
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Sofia"));
        SpringApplication.run(MechTechApplication.class, args);
    }
}
