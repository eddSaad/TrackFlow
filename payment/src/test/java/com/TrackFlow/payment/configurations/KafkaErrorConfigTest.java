package com.TrackFlow.payment.configurations;

import com.TrackFlow.payment.exceptions.InvalidEventException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.dao.RecoverableDataAccessException;
import org.springframework.kafka.listener.ListenerExecutionFailedException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.util.backoff.BackOffExecution;

import java.sql.SQLNonTransientConnectionException;
import java.sql.SQLRecoverableException;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaErrorConfigTest {

    @ParameterizedTest
    @MethodSource
    void databaseUnavailable_isTriedAgainEveryFiveSeconds_withoutLimit(Exception ex) {
        BackOffExecution tries = KafkaErrorConfig.backOffFor(inListener(ex)).start();

        assertThat(IntStream.range(0, 10_000).mapToLong(i -> tries.nextBackOff())).containsOnly(5000L);
    }

    static Stream<Exception> databaseUnavailable_isTriedAgainEveryFiveSeconds_withoutLimit() {
        return Stream.of(
                new CannotCreateTransactionException("no transaction"),
                new DataAccessResourceFailureException("no connection"),
                new RecoverableDataAccessException("connection lost"),
                new CannotAcquireLockException("locked"),
                new QueryTimeoutException("too slow"),
                new TransactionSystemException("no commit", new SQLRecoverableException("connection lost")),
                new TransactionSystemException("no commit", new SQLNonTransientConnectionException("closed")));
    }

    @ParameterizedTest
    @MethodSource
    void otherErrors_keepTheDefaultTries(Exception ex) {
        assertThat(KafkaErrorConfig.backOffFor(inListener(ex))).isNull();
    }

    static Stream<Exception> otherErrors_keepTheDefaultTries() {
        return Stream.of(
                new InvalidEventException("unknown type"),
                new DataIntegrityViolationException("duplicate"),
                new IllegalStateException("bug"));
    }

    private static Exception inListener(Exception ex) {
        return new ListenerExecutionFailedException("listener failed", ex);
    }
}
