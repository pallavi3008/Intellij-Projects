package in.railways.blockplanner.service.application.usecase;

import java.util.function.Supplier;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Wraps short database operations in a bounded transaction when a transaction manager is present.
 * Never used around long-running optimization or external network I/O.
 */
@Component
@NullMarked
public class ShortTransactionExecutor {

    private final @Nullable TransactionTemplate transactionTemplate;

    public ShortTransactionExecutor(@Nullable PlatformTransactionManager transactionManager) {
        this.transactionTemplate =
                transactionManager != null ? new TransactionTemplate(transactionManager) : null;
    }

    public <T> T execute(Supplier<T> action) {
        if (transactionTemplate == null) {
            return action.get();
        }
        T result = transactionTemplate.execute(status -> action.get());
        if (result == null) {
            throw new IllegalStateException("Transactional action returned null unexpectedly.");
        }
        return result;
    }
}
