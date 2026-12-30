package bg.tuvarna.mechtech.ai;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({AiProperties.class, ClassifierProperties.class})
public class AiConfig {
}
