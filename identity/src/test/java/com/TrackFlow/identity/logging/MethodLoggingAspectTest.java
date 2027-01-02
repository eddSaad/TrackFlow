package com.TrackFlow.identity.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.persistence.OptimisticLockException;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.LoggerFactory;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class MethodLoggingAspectTest {

    private static final String SECRET = "SECRET-123";

    private final Logger logger = (Logger) LoggerFactory.getLogger(MethodLoggingAspectTest.class.getPackageName());
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private final MethodLoggingAspect aspect = new MethodLoggingAspect();
    private final SampleService service = proxyOf(new SampleService());
    private final SampleController controller = proxyOf(new SampleController(service));

    @BeforeEach
    void captureLogs() {
        logger.setLevel(Level.DEBUG);
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void releaseLogs() {
        logger.detachAppender(logs);
        logger.setLevel(null);
    }

    @Test
    void logsOneLinePerSuccessfulCallWithTheLoggerOfTheTarget() {
        assertThat(controller.echo(SECRET)).isEqualTo(SECRET);

        assertThat(logs.list).hasSize(2);
        assertLine(logs.list.get(0), Level.DEBUG, SampleService.class, "SERVICE SampleService\\.echo OK in \\d+ ms");
        assertLine(logs.list.get(1), Level.INFO, SampleController.class, "HTTP SampleController\\.echo OK in \\d+ ms");
    }

    @Test
    void neverLogsTheValues() {
        controller.echo(SECRET);
        catchThrowable(() -> controller.fail(new IllegalStateException(SECRET)));

        assertThat(logs.list).hasSize(3).allSatisfy(line -> {
            assertThat(line.getFormattedMessage()).doesNotContain(SECRET);
            assertThat(line.getThrowableProxy()).isNull();
        });
    }

    @Test
    void rethrowsTheSameBusinessExceptionAndLogsItOnceAtWarn() {
        SampleBusinessException exception = new SampleBusinessException();

        assertThat(catchThrowable(() -> controller.fail(exception))).isSameAs(exception);

        assertThat(exception).hasNoCause().hasNoSuppressedExceptions();
        assertThat(logs.list).hasSize(1);
        assertLine(logs.list.getFirst(), Level.WARN, SampleService.class,
                "SERVICE SampleService\\.fail SampleBusinessException in \\d+ ms");
    }

    @Test
    void rethrowsTheSameGenericExceptionAndLogsItOnceAtError() {
        IllegalStateException exception = new IllegalStateException();

        assertThat(catchThrowable(() -> controller.fail(exception))).isSameAs(exception);

        assertThat(logs.list).hasSize(1);
        assertLine(logs.list.getFirst(), Level.ERROR, SampleService.class,
                "SERVICE SampleService\\.fail IllegalStateException in \\d+ ms");
    }

    @ParameterizedTest
    @MethodSource("expectedRefusals")
    void logsAnExpectedRefusalOnceAtWarn(RuntimeException exception) {
        assertThat(catchThrowable(() -> controller.fail(exception))).isSameAs(exception);

        assertThat(logs.list).hasSize(1);
        assertLine(logs.list.getFirst(), Level.WARN, SampleService.class,
                "SERVICE SampleService\\.fail " + exception.getClass().getSimpleName() + " in \\d+ ms");
    }

    static Stream<RuntimeException> expectedRefusals() {
        return Stream.of(
                new AccessDeniedException(SECRET),
                new BadCredentialsException(SECRET),
                new ObjectOptimisticLockingFailureException(SECRET, null),
                new OptimisticLockException(SECRET),
                new ConstraintViolationException(SECRET, Set.of()),
                new DuplicateKeyException(SECRET));
    }

    @Test
    void logsAGenericRuntimeExceptionAtError() {
        catchThrowable(() -> controller.fail(new RuntimeException()));

        assertThat(logs.list).hasSize(1);
        assertLine(logs.list.getFirst(), Level.ERROR, SampleService.class,
                "SERVICE SampleService\\.fail RuntimeException in \\d+ ms");
    }

    @Test
    void logsASlowCallAtWarn() throws InterruptedException {
        service.sleep(1100);

        assertThat(logs.list).hasSize(1);
        assertLine(logs.list.getFirst(), Level.WARN, SampleService.class, "SERVICE SampleService\\.sleep OK in \\d+ ms");
    }

    @Test
    void ignoresScheduledMethods() {
        service.runEveryTwoSeconds();

        assertThat(logs.list).isEmpty();
    }

    private void assertLine(ILoggingEvent line, Level level, Class<?> source, String pattern) {
        assertThat(line.getLevel()).isEqualTo(level);
        assertThat(line.getLoggerName()).isEqualTo(source.getName());
        assertThat(line.getFormattedMessage()).matches(pattern);
    }

    private <T> T proxyOf(T target) {
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.setProxyTargetClass(true);
        factory.addAspect(aspect);
        return factory.getProxy();
    }

    @RestController
    static class SampleController {

        private final SampleService service;

        SampleController(SampleService service) {
            this.service = service;
        }

        public String echo(String value) {
            return service.echo(value);
        }

        public void fail(RuntimeException exception) {
            service.fail(exception);
        }
    }

    @Service
    static class SampleService {

        public String echo(String value) {
            return value;
        }

        public void fail(RuntimeException exception) {
            throw exception;
        }

        public void sleep(long millis) throws InterruptedException {
            Thread.sleep(millis);
        }

        @Scheduled(fixedDelay = 2000)
        public void runEveryTwoSeconds() {
        }
    }

    static class SampleBusinessException extends RuntimeException {
    }
}
