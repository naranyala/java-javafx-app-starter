package com.example.app.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.example.app.reactive.examples.RegistrationFormModel;

/** Exercises a real view-model example through its public API. */
class SignalsWorkflowTest {

    @Test
    void formValidationAndSubmitStateDeriveFromCurrentFields() {
        RegistrationFormModel form = new RegistrationFormModel();
        List<Boolean> buttonStates = new ArrayList<>();
        form.onSubmitAvailabilityChanged(buttonStates::add);

        assertFalse(form.canSubmit());
        Signals.batch(() -> {
            form.setEmail("ada@example.test");
            form.setPassword("correct-horse");
        });
        assertTrue(form.canSubmit());
        assertEquals(List.of(false, true), buttonStates, "the UI observes one settled state per batch");

        form.setPassword("short");
        assertFalse(form.canSubmit());
        assertEquals(List.of(false, true, false), buttonStates);
        form.close();
    }
}
