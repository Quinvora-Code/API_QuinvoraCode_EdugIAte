package com.quinvoracode.iecmcr.shared.tx;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/**
 * Transacciones cortas y explicitas. Se usan cuando una operacion tiene un tramo lento que no necesita la
 * base de datos (verificar BCrypt, subir un archivo a R2, llamar al modelo): ese tramo corre fuera de la
 * transaccion para no retener una conexion del pool mientras tanto.
 */
@Component
public class Transactions {

    private final TransactionTemplate write;
    private final TransactionTemplate readOnly;
    private final TransactionTemplate independent;

    public Transactions(PlatformTransactionManager transactionManager) {
        this.write = new TransactionTemplate(transactionManager);
        this.readOnly = new TransactionTemplate(transactionManager);
        this.readOnly.setReadOnly(true);
        this.independent = new TransactionTemplate(transactionManager);
        this.independent.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public <T> T write(Supplier<T> action) {
        return write.execute(status -> action.get());
    }

    public void write(Runnable action) {
        write.executeWithoutResult(status -> action.run());
    }

    public <T> T read(Supplier<T> action) {
        return readOnly.execute(status -> action.get());
    }

    public void read(Runnable action) {
        readOnly.executeWithoutResult(status -> action.run());
    }

    /** Transaccion propia que confirma aunque la del llamador termine en rollback. */
    public void independent(Runnable action) {
        independent.executeWithoutResult(status -> action.run());
    }
}
