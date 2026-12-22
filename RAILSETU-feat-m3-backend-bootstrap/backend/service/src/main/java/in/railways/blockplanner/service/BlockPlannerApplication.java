package in.railways.blockplanner.service;

import in.railways.blockplanner.service.configuration.BlockPlannerProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({
    BlockPlannerProperties.SafetyProperties.class,
    BlockPlannerProperties.HandoffProperties.class
})
public class BlockPlannerApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlockPlannerApplication.class, args);
    }
}
