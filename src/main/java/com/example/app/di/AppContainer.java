package com.example.app.di;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Small explicit dependency container. Registrations are immutable after build.
 * Singleton bindings are lazy and shared; factory bindings create a new object
 * for each request, which is useful for FXML controllers.
 */
public final class AppContainer implements Resolver {

    private final Map<Class<?>, Binding> bindings;
    private final Map<Class<?>, Object> instances = new LinkedHashMap<>();
    private final ThreadLocal<Deque<Class<?>>> resolving = ThreadLocal.withInitial(ArrayDeque::new);

    private AppContainer(Map<Class<?>, Binding> bindings) {
        this.bindings = Map.copyOf(bindings);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public synchronized <T> T get(Class<T> type) {
        Objects.requireNonNull(type, "type");
        Binding binding = bindings.get(type);
        if (binding == null) {
            throw new IllegalStateException("No dependency registered for " + type.getName());
        }

        if (binding.singleton) {
            Object existing = instances.get(type);
            if (existing != null) {
                return type.cast(existing);
            }
        }

        Deque<Class<?>> stack = resolving.get();
        if (stack.contains(type)) {
            List<String> chain = new ArrayList<>();
            stack.forEach(entry -> chain.add(entry.getName()));
            chain.add(type.getName());
            throw new IllegalStateException("Circular dependency: " + String.join(" -> ", chain));
        }

        stack.addLast(type);
        try {
            Object instance;
            try {
                instance = Objects.requireNonNull(binding.provider.apply(this),
                        "Provider returned null for " + type.getName());
            } catch (RuntimeException exception) {
                throw new IllegalStateException("Failed to create " + type.getName(), exception);
            }
            if (!type.isInstance(instance)) {
                throw new IllegalStateException("Provider for " + type.getName() + " returned "
                        + instance.getClass().getName());
            }
            if (binding.singleton) {
                instances.put(type, instance);
            }
            return type.cast(instance);
        } finally {
            stack.removeLast();
            if (stack.isEmpty()) {
                resolving.remove();
            }
        }
    }

    public static final class Builder {
        private final Map<Class<?>, Binding> bindings = new LinkedHashMap<>();
        private boolean built;

        private Builder() {
        }

        /** Registers a lazily created, app-lifetime singleton using a factory. */
        public <T> Builder singleton(Class<T> type, Function<Resolver, ? extends T> provider) {
            ensureMutable();
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(provider, "provider");
            register(type, provider, true);
            return this;
        }

        /** Registers a factory that creates a fresh instance for each request. */
        public <T> Builder factory(Class<T> type, Function<Resolver, ? extends T> provider) {
            ensureMutable();
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(provider, "provider");
            register(type, provider, false);
            return this;
        }

        private <T> void register(Class<T> type, Function<Resolver, ? extends T> provider,
                boolean singleton) {
            if (bindings.putIfAbsent(type, new Binding(provider, singleton)) != null) {
                throw new IllegalArgumentException("Duplicate dependency registration: " + type.getName());
            }
        }

        /** Registers a lazily created singleton that has no dependencies. */
        public <T> Builder singleton(Class<T> type, Supplier<? extends T> provider) {
            Objects.requireNonNull(provider, "provider");
            return singleton(type, ignored -> provider.get());
        }

        public AppContainer build() {
            ensureMutable();
            built = true;
            return new AppContainer(bindings);
        }

        private void ensureMutable() {
            if (built) {
                throw new IllegalStateException("Container builder has already been built");
            }
        }
    }

    private record Binding(Function<Resolver, ?> provider, boolean singleton) { }
}
