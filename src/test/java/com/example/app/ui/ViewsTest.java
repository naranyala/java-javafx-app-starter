package com.example.app.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.example.app.di.AppContainer;

class ViewsTest {

    @Test
    void reportsMissingFxmlResourceWithItsName() {
        Views views = new Views(AppContainer.builder().build());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> views.load("not-a-real-view.fxml"));

        assertEquals("Missing FXML resource: /com/example/app/not-a-real-view.fxml", error.getMessage());
    }
}
