package org.trackflow.gateway.CircuitBrakerEventPublisher;

import io.github.resilience4j.core.registry.EntryAddedEvent;
import io.github.resilience4j.core.registry.EntryRemovedEvent;
import io.github.resilience4j.core.registry.EntryReplacedEvent;
import io.github.resilience4j.core.registry.RegistryEventConsumer;
import lombok.extern.slf4j.Slf4j;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
public class CircuitBreakerLoggingConfig {

    @Bean
    public RegistryEventConsumer<CircuitBreaker> circuitBreakerEventLogger(){
        return new RegistryEventConsumer<>() {
            @Override
            public void onEntryAddedEvent(EntryAddedEvent<CircuitBreaker> entryAddedEvent) {
                CircuitBreaker circuitBreaker = entryAddedEvent.getAddedEntry();
                String name = circuitBreaker.getName();

                circuitBreaker.getEventPublisher()
                        .onStateTransition(e -> log.warn(
                                "Circuit breaker '{}' changed state: {} -> {}",
                                name,
                                e.getStateTransition().getFromState(),
                                e.getStateTransition().getToState()))
                        .onCallNotPermitted(e -> log.warn(
                                "Circuit breaker '{}' rejected a call (circuit is open)", name))
                        .onError(e -> log.debug(
                                "Circuit breaker '{}' recorded an error after {} ms: {}",
                                name, e.getElapsedDuration().toMillis(), e.getThrowable().toString()));
            }

            @Override
            public void onEntryRemovedEvent(EntryRemovedEvent<CircuitBreaker> entryRemoveEvent) {

            }

            @Override
            public void onEntryReplacedEvent(EntryReplacedEvent<CircuitBreaker> entryReplacedEvent) {

            }
        };
    }
}
