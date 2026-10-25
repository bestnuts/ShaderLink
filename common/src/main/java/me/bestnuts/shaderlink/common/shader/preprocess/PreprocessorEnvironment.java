package me.bestnuts.shaderlink.common.shader.preprocess;

import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Macros a shader is compiled with, before its own {@code #define} lines run.
 *
 * <p>A listed name is either defined with a body or unknown. Unknown covers macros the compiler adds on
 * its own whose value depends on the device. Names that are not listed are undefined, which is how the
 * compiler treats them, except the {@code GL_} and {@code __} prefixes that compilers reserve for their
 * own macros; those are unknown unless listed.
 */
public final class PreprocessorEnvironment {

    public static final PreprocessorEnvironment EMPTY = builder().build();

    private static final Pattern NAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

    private final Map<String, MacroDefinition> macros;

    private PreprocessorEnvironment(Map<String, MacroDefinition> macros) {
        this.macros = Map.copyOf(macros);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Nullable MacroDefinition macro(String name) {
        return macros.get(name);
    }

    Map<String, MacroDefinition> macros() {
        return macros;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof PreprocessorEnvironment environment && macros.equals(environment.macros);
    }

    @Override
    public int hashCode() {
        return macros.hashCode();
    }

    @Override
    public String toString() {
        return "PreprocessorEnvironment" + new TreeMap<>(macros);
    }

    static String requireName(String name) {
        String macroName = Objects.requireNonNull(name, "name");
        if (!NAME.matcher(macroName).matches()) {
            throw new IllegalArgumentException("Invalid macro name: " + macroName);
        }
        return macroName;
    }

    /**
     * @param body replacement text, or {@code null} when the value is unknown
     */
    record MacroDefinition(@Nullable String body, boolean functionLike) {

        static final MacroDefinition UNKNOWN = new MacroDefinition(null, false);

        boolean known() {
            return body != null;
        }
    }

    public static final class Builder {

        private final Map<String, MacroDefinition> macros = new LinkedHashMap<>();

        private Builder() {
        }

        public Builder define(String name) {
            return define(name, "");
        }

        public Builder define(String name, String body) {
            String replacement = Objects.requireNonNull(body, "body");
            if (replacement.indexOf('\n') >= 0 || replacement.indexOf('\r') >= 0) {
                throw new IllegalArgumentException("Macro body must be a single line: " + name);
            }
            macros.put(requireName(name), new MacroDefinition(replacement.strip(), false));
            return this;
        }

        public Builder unknown(String name) {
            macros.put(requireName(name), MacroDefinition.UNKNOWN);
            return this;
        }

        public PreprocessorEnvironment build() {
            return new PreprocessorEnvironment(macros);
        }
    }
}
