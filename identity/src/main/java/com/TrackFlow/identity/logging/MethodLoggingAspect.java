package com.TrackFlow.identity.logging;

import jakarta.persistence.OptimisticLockException;
import jakarta.validation.ConstraintViolationException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Never logs arguments, return values or exception messages: they can contain personal data or secrets.
 */
@Aspect
@Component
// Outside @Transactional, which has the lowest precedence, to also see the exceptions thrown by the commit
@Order(Ordered.LOWEST_PRECEDENCE - 1)
public class MethodLoggingAspect {

    private static final long SLOW_CALL_MS = 1000;
    private static final String BASE_PACKAGE =
            ClassUtils.getPackageName(MethodLoggingAspect.class.getPackageName()) + ".";

    // An exception crosses several layers but must be logged once. Weak, to not keep the exceptions in memory
    private final Set<Throwable> loggedExceptions =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    // The libraries have controllers too (Springdoc, Spring Boot)
    @Pointcut("within(com.TrackFlow..*) || within(org.trackflow..*)")
    void trackFlowClass() {
    }

    // They run every few seconds and would flood the logs
    @Pointcut("@annotation(org.springframework.scheduling.annotation.Scheduled)")
    void scheduledMethod() {
    }

    @Pointcut("@within(org.springframework.web.bind.annotation.RestController)"
            + " || @within(org.springframework.stereotype.Controller)")
    void controller() {
    }

    @Pointcut("@within(org.springframework.stereotype.Service)")
    void service() {
    }

    // With a wildcard: in the services without Kafka, an unknown type would silently disable the whole aspect
    @Pointcut("execution(@(org.springframework.kafka.annotation.KafkaListener*) * *(..))")
    void kafkaListener() {
    }

    @Around("trackFlowClass() && controller() && !scheduledMethod()")
    public Object logController(ProceedingJoinPoint joinPoint) throws Throwable {
        return proceedAndLog(joinPoint, "HTTP", Level.INFO);
    }

    @Around("trackFlowClass() && service() && !scheduledMethod()")
    public Object logService(ProceedingJoinPoint joinPoint) throws Throwable {
        return proceedAndLog(joinPoint, "SERVICE", Level.DEBUG);
    }

    @Around("trackFlowClass() && kafkaListener() && !scheduledMethod()")
    public Object logKafkaListener(ProceedingJoinPoint joinPoint) throws Throwable {
        return proceedAndLog(joinPoint, "KAFKA", Level.DEBUG);
    }

    private Object proceedAndLog(ProceedingJoinPoint joinPoint, String layer, Level successLevel) throws Throwable {
        Class<?> targetClass = joinPoint.getTarget().getClass();
        Logger log = LoggerFactory.getLogger(targetClass);
        String className = targetClass.getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        long start = System.nanoTime();
        try {
            Object result = joinPoint.proceed();
            long duration = millisSince(start);
            log.atLevel(duration > SLOW_CALL_MS ? Level.WARN : successLevel)
                    .log("{} {}.{} OK in {} ms", layer, className, methodName, duration);
            return result;
        } catch (Throwable ex) {
            if (loggedExceptions.add(ex)) {
                log.atLevel(isExpectedRefusal(ex) ? Level.WARN : Level.ERROR)
                        .log("{} {}.{} {} in {} ms", layer, className, methodName,
                                ex.getClass().getSimpleName(), millisSince(start));
            }
            throw ex;
        }
    }

    private static boolean isExpectedRefusal(Throwable ex) {
        return isBusinessException(ex)
                || ex instanceof AccessDeniedException
                || ex instanceof AuthenticationException
                || ex instanceof ObjectOptimisticLockingFailureException
                || ex instanceof OptimisticLockException
                || ex instanceof ConstraintViolationException
                || ex instanceof DuplicateKeyException;
    }

    private static boolean isBusinessException(Throwable ex) {
        return ex instanceof RuntimeException && ex.getClass().getName().startsWith(BASE_PACKAGE);
    }

    private static long millisSince(long start) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
    }
}
