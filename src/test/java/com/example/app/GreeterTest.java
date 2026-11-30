package com.example.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GreeterTest {

    private final Greeter greeter = new Greeter();

    @Test
    void greetsByName() {
        assertEquals("Hello, Ada!", greeter.greet("Ada"));
    }

    @Test
    void trimsWhitespace() {
        assertEquals("Hello, Ada!", greeter.greet("  Ada  "));
    }

    @Test
    void fallsBackWhenBlank() {
        assertEquals("Hello, JavaFX!", greeter.greet("   "));
    }

    @Test
    void handlesNull() {
        assertEquals("Hello, JavaFX!", greeter.greet(null));
    }

    @Test
    void preservesNameCaseAndPunctuation() {
        assertEquals("Hello, ADA!", greeter.greet("ADA"));
    }
}
