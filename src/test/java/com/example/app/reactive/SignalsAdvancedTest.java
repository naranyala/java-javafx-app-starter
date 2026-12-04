package com.example.app.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.example.app.reactive.Signals.Effect;
import com.example.app.reactive.Signals.WritableSignal;

class SignalsAdvancedTest {

    @Test
    void untrackedReadsDoNotBecomeEffectDependencies() {
        WritableSignal<Integer> primary = Signals.signal(1);
        WritableSignal<Integer> diagnostic = Signals.signal(10);
        AtomicInteger runs = new AtomicInteger();
        AtomicInteger lastDiagnostic = new AtomicInteger();

        Effect effect = Signals.effect(() -> {
            primary.get();
            lastDiagnostic.set(Signals.untracked(diagnostic::get));
            runs.incrementAndGet();
            return null;
        });

        diagnostic.set(11);
        assertEquals(1, runs.get());
        assertEquals(10, lastDiagnostic.get());

        primary.set(2);
        assertEquals(2, runs.get());
        assertEquals(11, lastDiagnostic.get());
        effect.close();
    }

    @Test
    void scopeDisposesEffectsAndNestedScopesTogether() {
        WritableSignal<Integer> value = Signals.signal(0);
        AtomicInteger parentRuns = new AtomicInteger();
        AtomicInteger childRuns = new AtomicInteger();
        Signals.Scope scope = Signals.scope();
        scope.effect(() -> {
            value.get();
            parentRuns.incrementAndGet();
            return null;
        });
        Signals.Scope child = scope.child();
        child.effect(() -> {
            value.get();
            childRuns.incrementAndGet();
            return null;
        });

        scope.close();
        value.set(1);

        assertEquals(1, parentRuns.get());
        assertEquals(1, childRuns.get());
        assertThrows(IllegalStateException.class, () -> scope.effect(() -> null));
    }
}
