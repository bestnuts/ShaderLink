package me.bestnuts.shaderlink.common.shader;

import me.bestnuts.shaderlink.api.shader.ShaderResource;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MojangShaderImportReader implements ShaderSourceReader {

    private static final Pattern IMPORT_DIRECTIVE = Pattern.compile(
            "(?m)^[\\t ]*#[\\t ]*(?:moj_import|include)[\\t ]+(?:\"([^\"\\r\\n]+)\"|<([^>\\r\\n]+)>)[\\t ]*(?://[^\\r\\n]*)?"
    );
    private static final Pattern VERSION_DIRECTIVE = Pattern.compile(
            "(?m)^[\\t ]*#[\\t ]*version[\\t ]+(\\d+)\\b"
    );
    private static final Pattern CONDITIONAL_DIRECTIVE = Pattern.compile(
            "(?m)^[\\t ]*#[\\t ]*(if|ifdef|ifndef|endif)\\b"
    );
    private static final String INCLUDE_GUARD_PREFIX = "SHADERLINK_INCLUDE_";
    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]+");
    private static final Pattern RESOURCE_PATH = Pattern.compile("[a-z0-9/._-]+");
    private static final String INCLUDE_ROOT = "shaders/include/";
    private static final int MAX_IMPORT_DEPTH = 64;

    private final ShaderSourceReader sourceReader;

    public MojangShaderImportReader(ShaderSourceReader sourceReader) {
        this.sourceReader = Objects.requireNonNull(sourceReader, "sourceReader");
    }

    @Override
    public String read(ShaderResource resource) throws IOException {
        ShaderResource rootResource = Objects.requireNonNull(resource, "resource");
        ImportContext context = new ImportContext();
        String source = process(rootResource, readResource(rootResource, null), 0, true, false, context);
        return applyRootVersion(source, context.glslVersion);
    }

    /**
     * Expands imports in place. A resource is expanded only once, but an expansion inside a conditional
     * block may be inactive when the shader is compiled, so a later import of the same resource cannot
     * simply be dropped. Such a resource is expanded again at each import behind a generated include guard,
     * which lets the compiler's own preprocessor keep the first active expansion.
     */
    private String process(
            ShaderResource resource,
            String source,
            int sourceId,
            boolean root,
            boolean conditional,
            ImportContext context
    ) throws IOException {
        if (context.importChain.size() >= MAX_IMPORT_DEPTH) {
            throw new ShaderImportException(
                    "Shader import depth exceeds " + MAX_IMPORT_DEPTH + ": "
                            + String.join(" -> ", context.importChain.stream().map(Object::toString).toList())
            );
        }
        context.importChain.add(resource);

        try {
            String versionedSource = processVersion(source, root, context);
            ConditionalDepth depth = new ConditionalDepth(versionedSource);
            Matcher matcher = IMPORT_DIRECTIVE.matcher(versionedSource);
            StringBuilder result = new StringBuilder(versionedSource.length());
            int cursor = 0;

            while (matcher.find()) {
                if (isCommented(versionedSource, matcher.start())) {
                    continue;
                }

                result.append(versionedSource, cursor, matcher.start());
                ShaderResource importedResource = resolveImport(
                        resource,
                        matcher.group(1),
                        matcher.group(2)
                );

                if (context.importChain.contains(importedResource)) {
                    throw cyclicImport(context.importChain, importedResource);
                }

                boolean conditionalImport = conditional || depth.at(matcher.start()) > 0;
                ImportState state = context.imports.get(importedResource);
                if (state != null && state.unconditional) {
                    result.append("/*").append(matcher.group()).append("*/");
                    cursor = matcher.end();
                    continue;
                }
                if (state == null) {
                    state = new ImportState(++context.sourceId, conditionalImport);
                    context.imports.put(importedResource, state);
                }
                if (!conditionalImport) {
                    state.unconditional = true;
                }

                String importedSource = readResource(importedResource, resource);
                String processedImport = process(
                        importedResource,
                        importedSource,
                        state.sourceId,
                        false,
                        state.guarded,
                        context
                );

                String guard = INCLUDE_GUARD_PREFIX + state.sourceId;
                if (state.guarded) {
                    result.append("#ifndef ").append(guard).append('\n');
                    result.append("#define ").append(guard).append('\n');
                }
                result.append("#line 0 ").append(state.sourceId).append('\n');
                result.append(processedImport);
                if (!processedImport.endsWith("\n")) {
                    result.append('\n');
                }
                if (state.guarded) {
                    result.append("#endif\n");
                }
                result.append("#line ")
                        .append(lineCount(versionedSource, matcher.end()))
                        .append(' ')
                        .append(sourceId)
                        .append('\n');
                cursor = matcher.end();
            }

            return result.append(versionedSource, cursor, versionedSource.length()).toString();
        } finally {
            context.importChain.removeLast();
        }
    }

    private String readResource(ShaderResource resource, ShaderResource importer) throws IOException {
        try {
            return Objects.requireNonNull(sourceReader.read(resource), "shader source");
        } catch (ShaderImportException exception) {
            throw exception;
        } catch (IOException exception) {
            if (importer == null) {
                throw exception;
            }
            throw new ShaderImportException(
                    "Could not import " + resource + " from " + importer,
                    exception
            );
        }
    }

    private static ShaderResource resolveImport(
            ShaderResource importer,
            String relativePath,
            String absolutePath
    ) throws ShaderImportException {
        if (relativePath != null) {
            if (relativePath.indexOf(':') >= 0) {
                throw new ShaderImportException("Relative shader import must not declare a namespace: " + relativePath);
            }

            int separator = importer.path().lastIndexOf('/');
            String directory = separator < 0 ? "" : importer.path().substring(0, separator + 1);
            return new ShaderResource(importer.namespace(), normalizePath(directory + relativePath, null));
        }

        int separator = absolutePath.indexOf(':');
        String namespace = separator < 0 ? "minecraft" : absolutePath.substring(0, separator);
        String path = separator < 0 ? absolutePath : absolutePath.substring(separator + 1);

        if (!NAMESPACE.matcher(namespace).matches()) {
            throw new ShaderImportException("Invalid shader import namespace: " + namespace);
        }

        String normalizedPath = normalizePath(INCLUDE_ROOT + path, INCLUDE_ROOT);
        return new ShaderResource(namespace, normalizedPath);
    }

    private static String normalizePath(String path, String requiredPrefix) throws ShaderImportException {
        if (path.indexOf('\\') >= 0) {
            throw new ShaderImportException("Shader import path must use forward slashes: " + path);
        }

        List<String> segments = new ArrayList<>();
        for (String segment : path.split("/")) {
            if (segment.isEmpty() || segment.equals(".")) {
                continue;
            }
            if (segment.equals("..")) {
                if (segments.isEmpty()) {
                    throw new ShaderImportException("Shader import escapes the resource root: " + path);
                }
                segments.removeLast();
                continue;
            }
            segments.add(segment);
        }

        String normalizedPath = String.join("/", segments);
        if (!RESOURCE_PATH.matcher(normalizedPath).matches()) {
            throw new ShaderImportException("Invalid shader import path: " + path);
        }
        if (requiredPrefix != null && !normalizedPath.startsWith(requiredPrefix)) {
            throw new ShaderImportException("Shader import escapes " + requiredPrefix + ": " + path);
        }
        return normalizedPath;
    }

    private static String processVersion(String source, boolean root, ImportContext context) {
        Matcher matcher = VERSION_DIRECTIVE.matcher(source);
        while (matcher.find()) {
            if (isCommented(source, matcher.start())) {
                continue;
            }

            context.glslVersion = Math.max(context.glslVersion, Integer.parseInt(matcher.group(1)));
            if (root) {
                return source;
            }
            return source.substring(0, matcher.start())
                    + "/*" + matcher.group() + "*/"
                    + source.substring(matcher.end());
        }
        return source;
    }

    private static String applyRootVersion(String source, int version) {
        Matcher matcher = VERSION_DIRECTIVE.matcher(source);
        while (matcher.find()) {
            if (isCommented(source, matcher.start())) {
                continue;
            }
            int rootVersion = Integer.parseInt(matcher.group(1));
            int resolvedVersion = Math.max(rootVersion, version);
            return source.substring(0, matcher.start(1))
                    + resolvedVersion
                    + source.substring(matcher.end(1));
        }
        return source;
    }

    private static boolean isCommented(String source, int end) {
        boolean blockComment = false;
        boolean lineComment = false;

        for (int index = 0; index < end; index++) {
            char current = source.charAt(index);
            char next = index + 1 < end ? source.charAt(index + 1) : '\0';

            if (lineComment) {
                if (current == '\n') {
                    lineComment = false;
                }
                continue;
            }
            if (blockComment) {
                if (current == '*' && next == '/') {
                    blockComment = false;
                    index++;
                }
                continue;
            }
            if (current == '/' && next == '/') {
                lineComment = true;
                index++;
            } else if (current == '/' && next == '*') {
                blockComment = true;
                index++;
            }
        }

        return blockComment || lineComment;
    }

    private static int lineCount(String source, int end) {
        int lines = 1;
        for (int index = 0; index < end; index++) {
            if (source.charAt(index) == '\n') {
                lines++;
            }
        }
        return lines;
    }

    private static ShaderImportException cyclicImport(
            List<ShaderResource> importChain,
            ShaderResource repeatedResource
    ) {
        List<ShaderResource> cycle = new ArrayList<>(importChain);
        cycle.add(repeatedResource);
        return new ShaderImportException(
                "Cyclic shader import: " + String.join(" -> ", cycle.stream().map(Object::toString).toList())
        );
    }

    private static final class ImportContext {

        private final Map<ShaderResource, ImportState> imports = new HashMap<>();
        private final List<ShaderResource> importChain = new ArrayList<>();
        private int sourceId;
        private int glslVersion;
    }

    private static final class ImportState {

        private final int sourceId;
        private final boolean guarded;
        private boolean unconditional;

        private ImportState(int sourceId, boolean guarded) {
            this.sourceId = sourceId;
            this.guarded = guarded;
        }
    }

    /**
     * Nesting depth of conditional blocks at a position in one source. It only counts the directives, so
     * it says whether an import sits inside a conditional block, not whether that block is active.
     */
    private static final class ConditionalDepth {

        private final List<Integer> positions = new ArrayList<>();
        private final List<Integer> deltas = new ArrayList<>();

        private ConditionalDepth(String source) {
            Matcher matcher = CONDITIONAL_DIRECTIVE.matcher(source);
            while (matcher.find()) {
                if (isCommented(source, matcher.start())) {
                    continue;
                }
                positions.add(matcher.start());
                deltas.add(matcher.group(1).equals("endif") ? -1 : 1);
            }
        }

        private int at(int position) {
            int depth = 0;
            for (int index = 0; index < positions.size() && positions.get(index) < position; index++) {
                depth += deltas.get(index);
            }
            return depth;
        }
    }
}
