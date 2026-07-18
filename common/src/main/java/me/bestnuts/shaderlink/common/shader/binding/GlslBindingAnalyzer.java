package me.bestnuts.shaderlink.common.shader.binding;

import me.bestnuts.shaderlink.common.shader.ShaderSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class GlslBindingAnalyzer {

    public ShaderBindings analyze(ShaderSource source) {
        ShaderSource shaderSource = Objects.requireNonNull(source, "source");

        try {
            return analyze(tokenize(shaderSource.content()));
        } catch (ShaderBindingException exception) {
            throw new ShaderBindingException(
                    "Invalid shader bindings in " + shaderSource.resource() + ": " + exception.getMessage(),
                    exception
            );
        }
    }

    private ShaderBindings analyze(List<Token> tokens) {
        List<ShaderSamplerBinding> samplers = new ArrayList<>();
        List<ShaderUniformBlockBinding> uniformBlocks = new ArrayList<>();

        for (int index = 0; index < tokens.size(); index++) {
            if (!tokens.get(index).value().equals("uniform") || index + 2 >= tokens.size()) {
                continue;
            }

            String typeOrBlock = tokens.get(index + 1).value();
            String following = tokens.get(index + 2).value();
            if (following.equals("{")) {
                int closingBrace = closingBrace(tokens, index + 2);
                if (!hasStd140Layout(tokens, index)) {
                    throw new ShaderBindingException(
                            "Uniform block " + typeOrBlock + " must declare layout(std140)"
                    );
                }
                uniformBlocks.add(new ShaderUniformBlockBinding(
                        typeOrBlock,
                        signature(tokens, index + 1, closingBrace)
                ));
                index = closingBrace;
            } else if (isSamplerType(typeOrBlock)) {
                index = samplers(tokens, index + 1, samplers);
            }
        }

        return new ShaderBindings(samplers, uniformBlocks);
    }

    private int samplers(
            List<Token> tokens,
            int typeIndex,
            List<ShaderSamplerBinding> bindings
    ) {
        String type = tokens.get(typeIndex).value();
        int index = typeIndex + 1;

        while (index < tokens.size()) {
            Token name = tokens.get(index);
            if (!name.identifier()) {
                throw new ShaderBindingException("Expected sampler name after " + type);
            }
            bindings.add(new ShaderSamplerBinding(name.value(), type));
            index++;

            if (index >= tokens.size()) {
                throw new ShaderBindingException("Sampler " + name.value() + " is missing ';'");
            }

            String separator = tokens.get(index).value();
            if (separator.equals("[")) {
                throw new ShaderBindingException("Sampler arrays are not supported: " + name.value());
            }
            if (separator.equals(";")) {
                return index;
            }
            if (!separator.equals(",")) {
                throw new ShaderBindingException("Unexpected token after sampler " + name.value() + ": " + separator);
            }
            index++;
        }

        throw new ShaderBindingException("Sampler declaration is missing ';'");
    }

    private int closingBrace(List<Token> tokens, int openingBrace) {
        int depth = 0;

        for (int index = openingBrace; index < tokens.size(); index++) {
            String token = tokens.get(index).value();
            if (token.equals("{")) {
                depth++;
            } else if (token.equals("}") && --depth == 0) {
                return index;
            }
        }

        throw new ShaderBindingException("Uniform block is missing '}'");
    }

    private boolean hasStd140Layout(List<Token> tokens, int uniformIndex) {
        int declarationStart = uniformIndex - 1;
        while (declarationStart >= 0) {
            String token = tokens.get(declarationStart).value();
            if (token.equals(";") || token.equals("{") || token.equals("}")) {
                break;
            }
            declarationStart--;
        }

        for (int index = declarationStart + 1; index < uniformIndex; index++) {
            if (!tokens.get(index).value().equals("layout") || index + 1 >= uniformIndex) {
                continue;
            }
            int depth = 0;
            for (int cursor = index + 1; cursor < uniformIndex; cursor++) {
                String token = tokens.get(cursor).value();
                if (token.equals("(")) {
                    depth++;
                } else if (token.equals(")")) {
                    depth--;
                } else if (depth > 0 && token.equals("std140")) {
                    return true;
                }
            }
        }

        return false;
    }

    private String signature(List<Token> tokens, int start, int end) {
        return String.join(" ", tokens.subList(start, end + 1).stream().map(Token::value).toList());
    }

    private boolean isSamplerType(String type) {
        return type.startsWith("sampler") || type.startsWith("isampler") || type.startsWith("usampler");
    }

    private List<Token> tokenize(String source) {
        List<Token> tokens = new ArrayList<>();

        for (int index = 0; index < source.length();) {
            char current = source.charAt(index);
            char next = index + 1 < source.length() ? source.charAt(index + 1) : '\0';

            if (Character.isWhitespace(current)) {
                index++;
            } else if (current == '/' && next == '/') {
                index = lineEnd(source, index + 2);
            } else if (current == '/' && next == '*') {
                index = blockCommentEnd(source, index + 2);
            } else if (current == '#') {
                index = lineEnd(source, index + 1);
            } else if (isIdentifierStart(current)) {
                int end = index + 1;
                while (end < source.length() && isIdentifierPart(source.charAt(end))) {
                    end++;
                }
                tokens.add(new Token(source.substring(index, end), true));
                index = end;
            } else {
                tokens.add(new Token(String.valueOf(current), false));
                index++;
            }
        }

        return List.copyOf(tokens);
    }

    private int lineEnd(String source, int index) {
        int end = source.indexOf('\n', index);
        return end < 0 ? source.length() : end + 1;
    }

    private int blockCommentEnd(String source, int index) {
        int end = source.indexOf("*/", index);
        if (end < 0) {
            throw new ShaderBindingException("Unterminated block comment");
        }
        return end + 2;
    }

    private boolean isIdentifierStart(char value) {
        return value == '_' || Character.isLetter(value);
    }

    private boolean isIdentifierPart(char value) {
        return value == '_' || Character.isLetterOrDigit(value);
    }

    private record Token(String value, boolean identifier) {
    }
}
