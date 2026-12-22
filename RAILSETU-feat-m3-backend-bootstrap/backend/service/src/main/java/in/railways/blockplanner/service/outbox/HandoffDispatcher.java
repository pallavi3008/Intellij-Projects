package in.railways.blockplanner.service.outbox;

import org.jspecify.annotations.NullMarked;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Downstream outbox dispatcher, strictly disabled by default until explicitly enabled by signed
 * deployment configuration.
 */
@Component
@ConditionalOnProperty(prefix = "blockplanner.handoff", name = "enabled", havingValue = "true")
@NullMarked
public class HandoffDispatcher {

    private static final Logger log = LoggerFactory.getLogger(HandoffDispatcher.class);

    public HandoffDispatcher() {
        log.info("HandoffDispatcher enabled under explicit deployment configuration.");
    }
}
