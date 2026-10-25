package me.bestnuts.shaderlink.common.shader.preprocess;

import me.bestnuts.shaderlink.common.shader.preprocess.PreprocessorEnvironment.MacroDefinition;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Removes the code a GLSL compiler would skip because of {@code #if}, {@code #ifdef}, {@code #ifndef},
 * {@code #elif} and {@code #else}.
 *
 * <p>Conditions are evaluated with three values. Only a branch that is certainly inactive is removed. A
 * condition that cannot be decided, because it names an unknown macro, calls a function-like macro or uses
 * syntax this evaluator does not handle, keeps its branch, so an evaluation error leaves more code rather
 * than less. Removed lines become empty lines so line numbers stay the same; the conditional directives
 * themselves are kept.
 */
public final class GlslPreprocessorEvaluator {

    private static final Pattern DIRECTIVE = Pattern.compile("^[\\t ]*#[\\t ]*([A-Za-z_][A-Za-z0-9_]*)(.*)$");
    private static final Pattern MACRO_DEFINITION = Pattern.compile("^([A-Za-z_][A-Za-z0-9_]*)(\\()?(.*)$");
    private static final Pattern FIRST_IDENTIFIER = Pattern.compile("^[\\t ]*([A-Za-z_][A-Za-z0-9_]*)");
    private static final int MAX_EXPANSION_DEPTH = 32;

    public String activeSource(String source, PreprocessorEnvironment environment) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(environment, "environment");

        String[] lines = source.split("\n", -1);
        String[] code = stripComments(source).split("\n", -1);
        Map<String, MacroDefinition> macros = new HashMap<>(environment.macros());
        Deque<Frame> frames = new ArrayDeque<>();
        StringBuilder result = new StringBuilder(source.length());

        for (int index = 0; index < lines.length; index++) {
            int last = index;
            String logical = withoutCarriageReturn(code[index]);
            Matcher directive = DIRECTIVE.matcher(logical);
            boolean isDirective = directive.matches();
            if (isDirective) {
                StringBuilder joined = new StringBuilder(logical);
                while (joined.toString().endsWith("\\") && last + 1 < lines.length) {
                    joined.setLength(joined.length() - 1);
                    joined.append(withoutCarriageReturn(code[++last]));
                }
                directive = DIRECTIVE.matcher(joined);
                isDirective = directive.matches();
            }

            Condition region = region(frames);
            boolean keep;
            if (isDirective) {
                String name = directive.group(1);
                String rest = directive.group(2).strip();
                boolean conditional = apply(name, rest, frames, macros, region);
                keep = conditional || region != Condition.FALSE;
            } else {
                keep = region != Condition.FALSE;
            }

            for (int line = index; line <= last; line++) {
                if (keep) {
                    result.append(lines[line]);
                }
                if (line < lines.length - 1) {
                    result.append('\n');
                }
            }
            index = last;
        }

        return result.toString();
    }

    /**
     * Applies one directive and reports whether it is a conditional directive.
     */
    private boolean apply(
            String name,
            String rest,
            Deque<Frame> frames,
            Map<String, MacroDefinition> macros,
            Condition region
    ) {
        switch (name) {
            case "if" -> {
                frames.push(Frame.open(region, region == Condition.FALSE ? Condition.FALSE : evaluate(rest, macros)));
                return true;
            }
            case "ifdef", "ifndef" -> {
                Condition defined = region == Condition.FALSE ? Condition.FALSE : definedCondition(firstIdentifier(rest), macros);
                frames.push(Frame.open(region, name.equals("ifdef") ? defined : defined.not()));
                return true;
            }
            case "elif" -> {
                Frame frame = frames.peek();
                if (frame != null) {
                    frame.next(() -> evaluate(rest, macros));
                }
                return true;
            }
            case "else" -> {
                Frame frame = frames.peek();
                if (frame != null) {
                    frame.next(() -> Condition.TRUE);
                }
                return true;
            }
            case "endif" -> {
                if (!frames.isEmpty()) {
                    frames.pop();
                }
                return true;
            }
            case "define" -> {
                define(rest, macros, region);
                return false;
            }
            case "undef" -> {
                String macro = firstIdentifier(rest);
                if (macro != null && region == Condition.TRUE) {
                    macros.remove(macro);
                } else if (macro != null && region == Condition.UNKNOWN) {
                    macros.put(macro, MacroDefinition.UNKNOWN);
                }
                return false;
            }
            default -> {
                return false;
            }
        }
    }

    private static void define(String rest, Map<String, MacroDefinition> macros, Condition region) {
        if (region == Condition.FALSE) {
            return;
        }
        Matcher definition = MACRO_DEFINITION.matcher(rest);
        if (!definition.matches()) {
            return;
        }
        String name = definition.group(1);
        if (region == Condition.UNKNOWN) {
            macros.put(name, MacroDefinition.UNKNOWN);
            return;
        }
        boolean functionLike = definition.group(2) != null;
        macros.put(name, new MacroDefinition(definition.group(3).strip(), functionLike));
    }

    private static Condition region(Deque<Frame> frames) {
        Frame frame = frames.peek();
        return frame == null ? Condition.TRUE : frame.current;
    }

    private static Condition definedCondition(@Nullable String name, Map<String, MacroDefinition> macros) {
        if (name == null) {
            return Condition.UNKNOWN;
        }
        MacroDefinition macro = macros.get(name);
        if (macro == null) {
            return implicitlyPredefined(name) ? Condition.UNKNOWN : Condition.FALSE;
        }
        return macro.known() ? Condition.TRUE : Condition.UNKNOWN;
    }

    private static boolean implicitlyPredefined(String name) {
        return name.startsWith("GL_") || name.startsWith("__");
    }

    private static @Nullable String firstIdentifier(String text) {
        Matcher matcher = FIRST_IDENTIFIER.matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }

    private static Condition evaluate(String expression, Map<String, MacroDefinition> macros) {
        try {
            return Condition.of(new ExpressionParser(tokenize(expression), macros, new HashSet<>(), 0).parseAll());
        } catch (UndecidableException exception) {
            return Condition.UNKNOWN;
        }
    }

    private static String stripComments(String source) {
        StringBuilder result = new StringBuilder(source.length());
        boolean lineComment = false;
        boolean blockComment = false;

        for (int index = 0; index < source.length(); index++) {
            char current = source.charAt(index);
            char next = index + 1 < source.length() ? source.charAt(index + 1) : '\0';

            if (lineComment) {
                if (current == '\n') {
                    lineComment = false;
                    result.append('\n');
                } else {
                    result.append(' ');
                }
            } else if (blockComment) {
                if (current == '*' && next == '/') {
                    blockComment = false;
                    result.append("  ");
                    index++;
                } else {
                    result.append(current == '\n' ? '\n' : ' ');
                }
            } else if (current == '/' && next == '/') {
                lineComment = true;
                result.append("  ");
                index++;
            } else if (current == '/' && next == '*') {
                blockComment = true;
                result.append("  ");
                index++;
            } else {
                result.append(current);
            }
        }

        return result.toString();
    }

    private static String withoutCarriageReturn(String line) {
        return line.endsWith("\r") ? line.substring(0, line.length() - 1) : line;
    }

    private static List<String> tokenize(String expression) {
        List<String> tokens = new ArrayList<>();
        int index = 0;
        while (index < expression.length()) {
            char current = expression.charAt(index);
            if (Character.isWhitespace(current)) {
                index++;
            } else if (Character.isLetter(current) || current == '_') {
                int end = index + 1;
                while (end < expression.length() && isIdentifierPart(expression.charAt(end))) {
                    end++;
                }
                tokens.add(expression.substring(index, end));
                index = end;
            } else if (Character.isDigit(current)) {
                int end = index + 1;
                while (end < expression.length()
                        && (isIdentifierPart(expression.charAt(end)) || expression.charAt(end) == '.')) {
                    end++;
                }
                tokens.add(expression.substring(index, end));
                index = end;
            } else {
                String pair = index + 1 < expression.length() ? expression.substring(index, index + 2) : "";
                if (List.of("||", "&&", "==", "!=", "<=", ">=", "<<", ">>").contains(pair)) {
                    tokens.add(pair);
                    index += 2;
                } else {
                    tokens.add(String.valueOf(current));
                    index++;
                }
            }
        }
        return tokens;
    }

    private static boolean isIdentifierPart(char value) {
        return Character.isLetterOrDigit(value) || value == '_';
    }

    private enum Condition {
        TRUE,
        FALSE,
        UNKNOWN;

        static Condition of(@Nullable Integer value) {
            if (value == null) {
                return UNKNOWN;
            }
            return value != 0 ? TRUE : FALSE;
        }

        @Nullable Integer value() {
            return switch (this) {
                case TRUE -> 1;
                case FALSE -> 0;
                case UNKNOWN -> null;
            };
        }

        Condition not() {
            return switch (this) {
                case TRUE -> FALSE;
                case FALSE -> TRUE;
                case UNKNOWN -> UNKNOWN;
            };
        }

        Condition and(Condition other) {
            if (this == FALSE || other == FALSE) {
                return FALSE;
            }
            return this == TRUE && other == TRUE ? TRUE : UNKNOWN;
        }

        Condition or(Condition other) {
            if (this == TRUE || other == TRUE) {
                return TRUE;
            }
            return this == FALSE && other == FALSE ? FALSE : UNKNOWN;
        }
    }

    /**
     * One {@code #if} ... {@code #endif} group.
     */
    private static final class Frame {

        private final Condition parent;
        private Condition current;
        private Condition taken;

        private Frame(Condition parent, Condition current, Condition taken) {
            this.parent = parent;
            this.current = current;
            this.taken = taken;
        }

        static Frame open(Condition parent, Condition condition) {
            return new Frame(parent, parent.and(condition), condition);
        }

        void next(Supplier<Condition> condition) {
            if (parent == Condition.FALSE || taken == Condition.TRUE) {
                current = Condition.FALSE;
                return;
            }
            Condition branch = condition.get();
            Condition reachable = taken == Condition.UNKNOWN && branch != Condition.FALSE ? Condition.UNKNOWN : branch;
            current = parent.and(reachable);
            taken = taken.or(branch);
        }
    }

    private static final class UndecidableException extends Exception {

        private UndecidableException() {
            super(null, null, false, false);
        }
    }

    /**
     * Recursive descent over the GLSL preprocessor operators. A {@code null} value means the operand is
     * unknown; parse errors and anything outside the supported grammar make the whole condition unknown.
     */
    private static final class ExpressionParser {

        private final List<String> tokens;
        private final Map<String, MacroDefinition> macros;
        private final Set<String> expanding;
        private final int depth;
        private int position;

        private ExpressionParser(
                List<String> tokens,
                Map<String, MacroDefinition> macros,
                Set<String> expanding,
                int depth
        ) {
            this.tokens = tokens;
            this.macros = macros;
            this.expanding = expanding;
            this.depth = depth;
        }

        @Nullable Integer parseAll() throws UndecidableException {
            if (tokens.isEmpty()) {
                throw new UndecidableException();
            }
            Integer value = logicalOr();
            if (position != tokens.size()) {
                throw new UndecidableException();
            }
            return value;
        }

        private @Nullable Integer logicalOr() throws UndecidableException {
            Integer left = logicalAnd();
            while (accept("||")) {
                left = Condition.of(left).or(Condition.of(logicalAnd())).value();
            }
            return left;
        }

        private @Nullable Integer logicalAnd() throws UndecidableException {
            Integer left = bitwiseOr();
            while (accept("&&")) {
                left = Condition.of(left).and(Condition.of(bitwiseOr())).value();
            }
            return left;
        }

        private @Nullable Integer bitwiseOr() throws UndecidableException {
            Integer left = bitwiseXor();
            while (accept("|")) {
                left = binary(left, bitwiseXor(), "|");
            }
            return left;
        }

        private @Nullable Integer bitwiseXor() throws UndecidableException {
            Integer left = bitwiseAnd();
            while (accept("^")) {
                left = binary(left, bitwiseAnd(), "^");
            }
            return left;
        }

        private @Nullable Integer bitwiseAnd() throws UndecidableException {
            Integer left = equality();
            while (accept("&")) {
                left = binary(left, equality(), "&");
            }
            return left;
        }

        private @Nullable Integer equality() throws UndecidableException {
            Integer left = relational();
            while (true) {
                String operator = acceptAny("==", "!=");
                if (operator == null) {
                    return left;
                }
                left = binary(left, relational(), operator);
            }
        }

        private @Nullable Integer relational() throws UndecidableException {
            Integer left = shift();
            while (true) {
                String operator = acceptAny("<", ">", "<=", ">=");
                if (operator == null) {
                    return left;
                }
                left = binary(left, shift(), operator);
            }
        }

        private @Nullable Integer shift() throws UndecidableException {
            Integer left = additive();
            while (true) {
                String operator = acceptAny("<<", ">>");
                if (operator == null) {
                    return left;
                }
                left = binary(left, additive(), operator);
            }
        }

        private @Nullable Integer additive() throws UndecidableException {
            Integer left = multiplicative();
            while (true) {
                String operator = acceptAny("+", "-");
                if (operator == null) {
                    return left;
                }
                left = binary(left, multiplicative(), operator);
            }
        }

        private @Nullable Integer multiplicative() throws UndecidableException {
            Integer left = unary();
            while (true) {
                String operator = acceptAny("*", "/", "%");
                if (operator == null) {
                    return left;
                }
                left = binary(left, unary(), operator);
            }
        }

        private @Nullable Integer unary() throws UndecidableException {
            String operator = acceptAny("!", "~", "-", "+");
            if (operator == null) {
                return primary();
            }
            Integer value = unary();
            if (value == null) {
                return null;
            }
            return switch (operator) {
                case "!" -> value == 0 ? 1 : 0;
                case "~" -> ~value;
                case "-" -> -value;
                default -> value;
            };
        }

        private @Nullable Integer primary() throws UndecidableException {
            String token = take();
            if (token.equals("(")) {
                Integer value = logicalOr();
                expect(")");
                return value;
            }
            if (token.equals("defined")) {
                boolean parenthesized = accept("(");
                String name = take();
                if (!isIdentifier(name)) {
                    throw new UndecidableException();
                }
                if (parenthesized) {
                    expect(")");
                }
                return definedCondition(name, macros).value();
            }
            if (Character.isDigit(token.charAt(0))) {
                return literal(token);
            }
            if (isIdentifier(token)) {
                return identifier(token);
            }
            throw new UndecidableException();
        }

        private @Nullable Integer identifier(String name) throws UndecidableException {
            MacroDefinition macro = macros.get(name);
            if (macro == null) {
                return implicitlyPredefined(name) ? null : 0;
            }
            if (!macro.known()) {
                return null;
            }
            if (macro.functionLike() || expanding.contains(name) || depth >= MAX_EXPANSION_DEPTH) {
                throw new UndecidableException();
            }
            expanding.add(name);
            try {
                return new ExpressionParser(tokenize(Objects.requireNonNull(macro.body())), macros, expanding, depth + 1)
                        .parseAll();
            } finally {
                expanding.remove(name);
            }
        }

        private static Integer literal(String token) throws UndecidableException {
            String digits = token.endsWith("u") || token.endsWith("U") ? token.substring(0, token.length() - 1) : token;
            try {
                long value;
                if (digits.startsWith("0x") || digits.startsWith("0X")) {
                    value = Long.parseLong(digits.substring(2), 16);
                } else if (digits.length() > 1 && digits.startsWith("0")) {
                    value = Long.parseLong(digits.substring(1), 8);
                } else {
                    value = Long.parseLong(digits);
                }
                if (value > 0xFFFFFFFFL) {
                    throw new UndecidableException();
                }
                return (int) value;
            } catch (NumberFormatException exception) {
                throw new UndecidableException();
            }
        }

        private static @Nullable Integer binary(
                @Nullable Integer left,
                @Nullable Integer right,
                String operator
        ) {
            if (left == null || right == null) {
                return null;
            }
            return switch (operator) {
                case "|" -> left | right;
                case "^" -> left ^ right;
                case "&" -> left & right;
                case "==" -> left.intValue() == right.intValue() ? 1 : 0;
                case "!=" -> left.intValue() != right.intValue() ? 1 : 0;
                case "<" -> left < right ? 1 : 0;
                case ">" -> left > right ? 1 : 0;
                case "<=" -> left <= right ? 1 : 0;
                case ">=" -> left >= right ? 1 : 0;
                case "<<" -> right < 0 || right > 31 ? null : left << right;
                case ">>" -> right < 0 || right > 31 ? null : left >> right;
                case "+" -> left + right;
                case "-" -> left - right;
                case "*" -> left * right;
                case "/" -> right == 0 ? null : left / right;
                case "%" -> right == 0 ? null : left % right;
                default -> null;
            };
        }

        private static boolean isIdentifier(String token) {
            return Character.isLetter(token.charAt(0)) || token.charAt(0) == '_';
        }

        private boolean accept(String token) {
            if (position < tokens.size() && tokens.get(position).equals(token)) {
                position++;
                return true;
            }
            return false;
        }

        private @Nullable String acceptAny(String... candidates) {
            for (String candidate : candidates) {
                if (accept(candidate)) {
                    return candidate;
                }
            }
            return null;
        }

        private void expect(String token) throws UndecidableException {
            if (!accept(token)) {
                throw new UndecidableException();
            }
        }

        private String take() throws UndecidableException {
            if (position >= tokens.size()) {
                throw new UndecidableException();
            }
            return tokens.get(position++);
        }
    }
}
