package bg.tuvarna.mechtech;

import org.springframework.boot.SpringApplication;

public class TestMechTechApplication {

	public static void main(String[] args) {
		SpringApplication.from(MechTechApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
