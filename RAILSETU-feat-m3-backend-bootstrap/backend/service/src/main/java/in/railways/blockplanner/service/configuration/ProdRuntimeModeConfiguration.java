package in.railways.blockplanner.service.configuration;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("prod")
@NullMarked
public class ProdRuntimeModeConfiguration {

    @Bean
    public ApplicationPorts.RuntimeModePort prodRuntimeModePort() {
        return () -> ApiEnums.OperationalMode.PRODUCTION;
    }
}
