package com.gmail.rawlxxxviii.visual_keybinder.util;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;

import java.util.*;

/**
 * Immutable snapshot of the current key mappings and their conflicts.
 *
 * <p>Bindings are indexed both by their primary key and by every modifier they use. This makes a
 * layout key such as {@code left.shift} show all bindings that depend on it (for example
 * {@code Shift + J}), not only bindings whose primary key is Shift.</p>
 *
 * <p>The snapshot exposes live {@link KeyMapping} instances, so it must be rebuilt with
 * {@link #of(KeyMapping[])} after any binding changes.</p>
 */
public final class BindingIndex {
    private final List<KeyMapping> bindings;
    private final Map<InputConstants.Key, List<KeyMapping>> byKey;
    private final Set<KeyMapping> conflicts;
    private final Set<KeyMapping> defaultConflicts;

    private BindingIndex(List<KeyMapping> bindings, Map<InputConstants.Key, List<KeyMapping>> byKey,
                         Set<KeyMapping> conflicts, Set<KeyMapping> defaultConflicts) {
        this.bindings = bindings;
        this.byKey = byKey;
        this.conflicts = conflicts;
        this.defaultConflicts = defaultConflicts;
    }

    public static BindingIndex of(KeyMapping[] mappings) {
        List<KeyMapping> bindings = new ArrayList<>(mappings.length);
        for (KeyMapping mapping : mappings) {
            if (mapping != null) bindings.add(mapping);
        }
        bindings.sort(Comparator.naturalOrder());

        Map<InputConstants.Key, List<KeyMapping>> mutableByKey = new HashMap<>();
        for (KeyMapping binding : bindings) {
            if (binding.isUnbound()) continue;
            add(mutableByKey, binding.getKey(), binding);
            for (InputConstants.Key modifierKey : binding.getKeyModifier().codes()) {
                add(mutableByKey, modifierKey, binding);
            }
        }

        Map<InputConstants.Key, List<KeyMapping>> byKey = new HashMap<>();
        mutableByKey.forEach((key, group) -> byKey.put(key, List.copyOf(group)));

        Set<KeyMapping> conflicts = new HashSet<>();
        for (List<KeyMapping> group : byKey.values()) {
            for (int i = 0; i < group.size(); i++) {
                for (int j = i + 1; j < group.size(); j++) {
                    KeyMapping first = group.get(i);
                    KeyMapping second = group.get(j);
                    if (first != second && first.same(second)) {
                        conflicts.add(first);
                        conflicts.add(second);
                    }
                }
            }
        }

        Set<KeyMapping> defaultConflicts = new HashSet<>();
        for (KeyMapping binding : bindings) {
            if (wouldConflictIfReset(binding, bindings)) defaultConflicts.add(binding);
        }

        return new BindingIndex(List.copyOf(bindings), Map.copyOf(byKey), Set.copyOf(conflicts),
                Set.copyOf(defaultConflicts));
    }

    private static void add(Map<InputConstants.Key, List<KeyMapping>> byKey, InputConstants.Key key, KeyMapping binding) {
        byKey.computeIfAbsent(key, ignored -> new ArrayList<>()).add(binding);
    }

    /** All current key mappings, sorted in the same order as the vanilla controls screen. */
    public List<KeyMapping> bindings() {
        return bindings;
    }

    /** Bindings whose primary key or modifier uses {@code key}. */
    public List<KeyMapping> bindingsFor(InputConstants.Key key) {
        return byKey.getOrDefault(key, List.of());
    }

    public boolean isConflicting(KeyMapping mapping) {
        return conflicts.contains(mapping);
    }

    /**
     * Whether restoring {@code mapping} to its default would conflict with another current
     * binding. Useful for warning before the user applies an otherwise innocent reset.
     */
    public boolean wouldConflictIfReset(KeyMapping mapping) {
        return defaultConflicts.contains(mapping);
    }

    /** Whether {@code mapping} uses {@code key} either as its primary key or as its modifier. */
    public static boolean usesKey(KeyMapping mapping, InputConstants.Key key) {
        return !mapping.isUnbound() && (mapping.getKey().equals(key) || mapping.getKeyModifier().matches(key));
    }

    private static boolean wouldConflictIfReset(KeyMapping mapping, List<KeyMapping> bindings) {
        if (mapping.isDefault() || mapping.getDefaultKey().equals(InputConstants.UNKNOWN)) return false;
        for (KeyMapping other : bindings) {
            if (other == mapping || other.isUnbound()) continue;
            if (conflicts(mapping.getKeyConflictContext(), mapping.getDefaultKeyModifier(), mapping.getDefaultKey(),
                    other.getKeyConflictContext(), other.getKeyModifier(), other.getKey())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Mirrors the comparison in {@link KeyMapping#same(KeyMapping)} for a hypothetical binding
     * without mutating the live key mappings.
     */
    private static boolean conflicts(IKeyConflictContext firstContext, KeyModifier firstModifier,
                                     InputConstants.Key firstKey, IKeyConflictContext secondContext,
                                     KeyModifier secondModifier, InputConstants.Key secondKey) {
        if (firstContext.conflicts(secondContext) || secondContext.conflicts(firstContext)) {
            if (firstModifier.matches(secondKey) || secondModifier.matches(firstKey)) return true;
            if (firstKey.equals(secondKey)) {
                return firstModifier == secondModifier
                        || (firstContext.conflicts(KeyConflictContext.IN_GAME)
                        && (firstModifier == KeyModifier.NONE || secondModifier == KeyModifier.NONE));
            }
            return false;
        }
        return firstKey.equals(secondKey);
    }
}
