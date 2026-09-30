package me.bestnuts.shaderlink.fabric.render;

import java.util.Objects;

final class IdentityReference<T> {

    private final T value;

    private IdentityReference(T value) {
        this.value = Objects.requireNonNull(value, "value");
    }

    static <T> IdentityReference<T> of(T value) {
        return new IdentityReference<>(value);
    }

    T value() {
        return value;
    }

    @Override
    public boolean equals(Object object) {
        return this == object
                || object instanceof IdentityReference<?> reference && value == reference.value;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(value);
    }
}
