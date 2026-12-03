package com.example.app.di;

/** Resolves application-lifetime dependencies registered in an {@link AppContainer}. */
public interface Resolver {

    <T> T get(Class<T> type);
}
