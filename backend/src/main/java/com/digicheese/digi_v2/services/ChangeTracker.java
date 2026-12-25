package com.digicheese.digi_v2.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

// Applies new values and remembers the labels of the fields which really changed, never their content
public class ChangeTracker {

    private final List<String> changedFields = new ArrayList<>();

    public <T> ChangeTracker set(String label, T currentValue, T newValue, Consumer<T> setter) {
        if (!Objects.equals(currentValue, newValue)) {
            setter.accept(newValue);
            add(label);
        }
        return this;
    }

    public void add(String label) {
        if (!changedFields.contains(label)) {
            changedFields.add(label);
        }
    }

    public boolean isEmpty() {
        return changedFields.isEmpty();
    }

    public String describe() {
        return "Champs modifiés : " + String.join(", ", changedFields);
    }
}
