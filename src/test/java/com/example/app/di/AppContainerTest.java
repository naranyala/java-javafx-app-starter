package com.example.app.di;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class AppContainerTest {

    @Test
    void lazilyCreatesAndReusesSingleton() {
        AtomicInteger creations = new AtomicInteger();
        AppContainer container = AppContainer.builder()
                .singleton(Service.class, () -> {
                    creations.incrementAndGet();
                    return new Service();
                })
                .build();

        Service first = container.get(Service.class);
        Service second = container.get(Service.class);

        assertSame(first, second);
        assertEquals(1, creations.get());
    }

    @Test
    void factoryCreatesFreshInstances() {
        AppContainer container = AppContainer.builder()
                .factory(Service.class, ignored -> new Service())
                .build();

        assertNotSame(container.get(Service.class), container.get(Service.class));
    }

    @Test
    void createsDependenciesThroughResolver() {
        AppContainer container = AppContainer.builder()
                .singleton(Service.class, () -> new Service())
                .singleton(Consumer.class, resolver -> new Consumer(resolver.get(Service.class)))
                .build();

        assertSame(container.get(Service.class), container.get(Consumer.class).service);
    }

    @Test
    void rejectsDuplicateRegistrations() {
        AppContainer.Builder builder = AppContainer.builder()
                .singleton(Service.class, () -> new Service());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> builder.singleton(Service.class, () -> new Service()));

        assertTrue(error.getMessage().contains(Service.class.getName()));
    }

    @Test
    void rejectsMissingDependenciesClearly() {
        AppContainer container = AppContainer.builder().build();

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> container.get(Service.class));

        assertTrue(error.getMessage().contains("No dependency registered"));
        assertTrue(error.getMessage().contains(Service.class.getName()));
    }

    @Test
    void reportsCircularDependencyChain() {
        AppContainer container = AppContainer.builder()
                .singleton(First.class, resolver -> new First(resolver.get(Second.class)))
                .singleton(Second.class, resolver -> new Second(resolver.get(First.class)))
                .build();

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> container.get(First.class));

        assertTrue(allMessages(error).contains("Circular dependency"));
        assertTrue(allMessages(error).contains(First.class.getName()));
        assertTrue(allMessages(error).contains(Second.class.getName()));
    }

    @Test
    void builderCannotBeChangedAfterBuild() {
        AppContainer.Builder builder = AppContainer.builder().singleton(Service.class, () -> new Service());
        builder.build();

        assertThrows(IllegalStateException.class, () -> builder.singleton(OtherService.class, OtherService::new));
    }

    @Test
    void separatelyBuiltContainersOwnSeparateSingletons() {
        AppContainer first = AppContainer.builder().singleton(Service.class, () -> new Service()).build();
        AppContainer second = AppContainer.builder().singleton(Service.class, () -> new Service()).build();

        assertNotSame(first.get(Service.class), second.get(Service.class));
    }

    private static String allMessages(Throwable error) {
        StringBuilder messages = new StringBuilder();
        for (Throwable current = error; current != null; current = current.getCause()) {
            messages.append(current.getMessage()).append('\n');
        }
        return messages.toString();
    }

    private static class Service { }
    private static class OtherService { }
    private static class First { First(Second ignored) { } }
    private static class Second { Second(First ignored) { } }
    private static class Consumer {
        private final Service service;
        Consumer(Service service) { this.service = service; }
    }
}
