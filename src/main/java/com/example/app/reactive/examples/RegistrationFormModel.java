package com.example.app.reactive.examples;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import com.example.app.reactive.Signals;
import com.example.app.reactive.Signals.Effect;
import com.example.app.reactive.Signals.ReadSignal;
import com.example.app.reactive.Signals.Scope;
import com.example.app.reactive.Signals.WritableSignal;

/** Executable example of a synchronous reactive form view-model. */
public final class RegistrationFormModel implements AutoCloseable {

    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    private final Scope lifetime = Signals.scope();
    private final WritableSignal<String> email = Signals.signal("");
    private final WritableSignal<String> password = Signals.signal("");
    private final ReadSignal<Boolean> emailValid = Signals.computed(() -> EMAIL.matcher(email.get()).matches());
    private final ReadSignal<Boolean> passwordValid = Signals.computed(() -> password.get().length() >= 12);
    private final ReadSignal<Boolean> canSubmit = Signals.computed(() -> emailValid.get() && passwordValid.get());

    public void setEmail(String value) {
        email.set(Objects.requireNonNull(value, "value"));
    }

    public void setPassword(String value) {
        password.set(Objects.requireNonNull(value, "value"));
    }

    public boolean canSubmit() {
        return canSubmit.get();
    }

    /** Registers a view update and returns its scoped effect handle. */
    public Effect onSubmitAvailabilityChanged(Consumer<Boolean> listener) {
        Objects.requireNonNull(listener, "listener");
        return lifetime.effect(() -> {
            listener.accept(canSubmit.get());
            return null;
        });
    }

    @Override
    public void close() {
        lifetime.close();
    }
}
