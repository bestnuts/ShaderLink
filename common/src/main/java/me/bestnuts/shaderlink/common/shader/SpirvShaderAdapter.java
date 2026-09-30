package me.bestnuts.shaderlink.common.shader;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Adapts a vertex and fragment shader written for the OpenGL GLSL front end to the Vulkan GLSL rules
 * that a SPIR-V compiler enforces.
 *
 * <p>Every stage input and output receives an explicit {@code layout(location = N)}. Vertex inputs use
 * the index of the attribute in the vertex format. Values passed from the vertex to the fragment stage
 * are matched by name so that both stages agree. Fragment outputs are numbered in declaration order.
 * Locations that the author already declared are kept and never reused. The vertex and instance index
 * built-ins are renamed to their Vulkan spelling, and identifiers named {@code sampler}, a Vulkan type
 * keyword, are renamed.
 *
 * <p>Each input line produces exactly one output line so that compiler diagnostics keep their line
 * numbers. Declarations that span several lines or use interface blocks are left unchanged.
 */
public final class SpirvShaderAdapter {

    private static final Pattern VERSION = Pattern.compile("^[\\t ]*#[\\t ]*version[\\t ]+(\\d+)\\b.*$");
    private static final String SEPARATE_SHADER_OBJECTS = "GL_ARB_separate_shader_objects";
    private static final int CORE_VARYING_LOCATION_VERSION = 410;
    private static final Pattern DECLARATION = Pattern.compile(
            "^(?<indent>[\\t ]*)"
                    + "(?:layout[\\t ]*\\((?<layout>[^)]*)\\)[\\t ]*)?"
                    + "(?<pre>(?:(?:flat|smooth|noperspective|centroid|sample|invariant|precise)[\\t ]+)*)"
                    + "(?<direction>in|out)[\\t ]+"
                    + "(?<post>(?:(?:flat|smooth|noperspective|centroid|sample|highp|mediump|lowp)[\\t ]+)*)"
                    + "(?<type>[A-Za-z_][A-Za-z0-9_]*(?:[\\t ]*\\[[^\\]]*\\])?)[\\t ]+"
                    + "(?<declarators>[^;{}()]+?)[\\t ]*;"
                    + "(?<tail>[\\t ]*(?://.*)?)$"
    );
    private static final Pattern DECLARATOR = Pattern.compile(
            "^[\\t ]*([A-Za-z_][A-Za-z0-9_]*)[\\t ]*(\\[[^\\]]*\\])?[\\t ]*$"
    );
    private static final Pattern LOCATION = Pattern.compile("\\blocation[\\t ]*=[\\t ]*(\\d+)");
    private static final Pattern DEFINE = Pattern.compile(
            "(?m)^[\\t ]*#[\\t ]*define[\\t ]+([A-Za-z_][A-Za-z0-9_]*)[\\t ]+(\\d+)[\\t ]*$"
    );
    private static final Pattern MATRIX = Pattern.compile("^(d?)mat([234])(?:x([234]))?$");
    private static final Pattern VERTEX_INDEX = Pattern.compile("\\bgl_VertexID\\b");
    private static final Pattern INSTANCE_INDEX = Pattern.compile("\\bgl_InstanceID\\b");
    /**
     * {@code sampler} is a type keyword in Vulkan GLSL. In OpenGL GLSL it can only be an identifier, so it
     * is renamed wherever it is not followed by a declared name.
     */
    private static final Pattern SAMPLER_IDENTIFIER = Pattern.compile("\\bsampler\\b(?![\\t ]+[A-Za-z_])");

    private SpirvShaderAdapter() {
    }

    public static Adapted adapt(String vertexSource, String fragmentSource, List<String> vertexAttributes) {
        Stage vertex = Stage.parse(Objects.requireNonNull(vertexSource, "vertexSource"));
        Stage fragment = Stage.parse(Objects.requireNonNull(fragmentSource, "fragmentSource"));
        List<String> attributes = List.copyOf(Objects.requireNonNull(vertexAttributes, "vertexAttributes"));

        Map<String, Integer> inputs = assignInputs(vertex.declarations("in"), attributes);
        Map<String, Integer> varyings = assignShared(vertex.declarations("out"), fragment.declarations("in"));
        Map<String, Integer> outputs = assignShared(fragment.declarations("out"), List.of());

        String adaptedVertex = vertex.render(Map.of("in", inputs, "out", varyings));
        String adaptedFragment = fragment.render(Map.of("in", varyings, "out", outputs));
        adaptedVertex = INSTANCE_INDEX.matcher(VERTEX_INDEX.matcher(adaptedVertex).replaceAll("gl_VertexIndex"))
                .replaceAll("gl_InstanceIndex");
        return new Adapted(renameSampler(adaptedVertex), renameSampler(adaptedFragment));
    }

    private static String renameSampler(String source) {
        return SAMPLER_IDENTIFIER.matcher(source).replaceAll("shaderlink_sampler");
    }

    private static Map<String, Integer> assignInputs(List<Declaration> declarations, List<String> attributes) {
        Slots slots = new Slots();
        Map<String, Integer> assigned = new LinkedHashMap<>();
        for (Declaration declaration : declarations) {
            if (declaration.location() != null) {
                slots.reserve(declaration.location(), declaration.slots());
            }
        }
        for (int index = 0; index < attributes.size(); index++) {
            slots.reserve(index, 1);
        }
        for (Declaration declaration : declarations) {
            if (declaration.location() != null || assigned.containsKey(declaration.name())) {
                continue;
            }
            int index = attributes.indexOf(declaration.name());
            assigned.put(declaration.name(), index >= 0 ? index : slots.allocate(declaration.slots()));
        }
        return assigned;
    }

    private static Map<String, Integer> assignShared(List<Declaration> first, List<Declaration> second) {
        List<Declaration> all = new ArrayList<>(first);
        all.addAll(second);
        Slots slots = new Slots();
        Map<String, Integer> explicit = new HashMap<>();
        Map<String, Integer> size = new LinkedHashMap<>();
        for (Declaration declaration : all) {
            size.merge(declaration.name(), declaration.slots(), Math::max);
            if (declaration.location() != null) {
                explicit.putIfAbsent(declaration.name(), declaration.location());
            }
        }
        explicit.forEach((name, location) -> slots.reserve(location, size.get(name)));

        Map<String, Integer> assigned = new LinkedHashMap<>(explicit);
        for (Map.Entry<String, Integer> entry : size.entrySet()) {
            if (!assigned.containsKey(entry.getKey())) {
                assigned.put(entry.getKey(), slots.allocate(entry.getValue()));
            }
        }
        return assigned;
    }

    public record Adapted(String vertex, String fragment) {

        public Adapted {
            Objects.requireNonNull(vertex, "vertex");
            Objects.requireNonNull(fragment, "fragment");
        }
    }

    private record Declaration(int line, String direction, String name, Integer location, int slots) {
    }

    private static final class Slots {

        private final TreeMap<Integer, Integer> used = new TreeMap<>();

        void reserve(int start, int count) {
            used.put(start, Math.max(count, used.getOrDefault(start, 0)));
        }

        int allocate(int count) {
            int candidate = 0;
            while (true) {
                int end = candidate + count;
                Map.Entry<Integer, Integer> overlap = null;
                for (Map.Entry<Integer, Integer> entry : used.entrySet()) {
                    int usedStart = entry.getKey();
                    int usedEnd = usedStart + entry.getValue();
                    if (usedStart < end && candidate < usedEnd) {
                        overlap = entry;
                        break;
                    }
                }
                if (overlap == null) {
                    reserve(candidate, count);
                    return candidate;
                }
                candidate = overlap.getKey() + overlap.getValue();
            }
        }
    }

    private static final class Stage {

        private final List<String> lines;
        private final List<Matcher> matches;
        private final List<Declaration> declarations;
        private final Map<String, Integer> defines;

        private Stage(List<String> lines, List<Matcher> matches, List<Declaration> declarations, Map<String, Integer> defines) {
            this.lines = lines;
            this.matches = matches;
            this.declarations = declarations;
            this.defines = defines;
        }

        static Stage parse(String source) {
            List<String> lines = List.of(source.split("\n", -1));
            Map<String, Integer> defines = new HashMap<>();
            Matcher define = DEFINE.matcher(source);
            while (define.find()) {
                defines.put(define.group(1), Integer.parseInt(define.group(2)));
            }

            List<Matcher> matches = new ArrayList<>();
            List<Declaration> declarations = new ArrayList<>();
            int depth = 0;
            boolean blockComment = false;
            for (int index = 0; index < lines.size(); index++) {
                String line = lines.get(index);
                String code = stripComments(line, blockComment);
                boolean continuesComment = endsInsideComment(line, blockComment);
                Matcher match = null;
                if (depth == 0 && !blockComment && !code.trim().startsWith("#")) {
                    Matcher candidate = DECLARATION.matcher(line.endsWith("\r") ? line.substring(0, line.length() - 1) : line);
                    if (candidate.matches()) {
                        match = candidate;
                    }
                }
                matches.add(match);
                if (match != null) {
                    int slots = typeSlots(match.group("type"), defines);
                    Integer location = explicitLocation(match.group("layout"));
                    String[] names = match.group("declarators").split(",");
                    int offset = 0;
                    for (String declarator : names) {
                        Matcher parsed = DECLARATOR.matcher(declarator);
                        if (!parsed.matches()) {
                            matches.set(index, null);
                            break;
                        }
                        int count = slots * arrayLength(parsed.group(2), defines);
                        declarations.add(new Declaration(
                                index,
                                match.group("direction"),
                                parsed.group(1),
                                location == null ? null : location + offset,
                                count
                        ));
                        offset += count;
                    }
                }
                for (char character : code.toCharArray()) {
                    if (character == '{') {
                        depth++;
                    } else if (character == '}') {
                        depth = Math.max(0, depth - 1);
                    }
                }
                blockComment = continuesComment;
            }
            declarations.removeIf(declaration -> matches.get(declaration.line()) == null);
            return new Stage(lines, matches, declarations, defines);
        }

        List<Declaration> declarations(String direction) {
            return declarations.stream().filter(declaration -> declaration.direction().equals(direction)).toList();
        }

        String render(Map<String, Map<String, Integer>> locations) {
            List<String> output = new ArrayList<>(lines.size());
            for (int index = 0; index < lines.size(); index++) {
                Matcher match = matches.get(index);
                String line = lines.get(index);
                if (match == null || explicitLocation(match.group("layout")) != null) {
                    output.add(line);
                    continue;
                }
                Map<String, Integer> table = locations.get(match.group("direction"));
                String carriage = line.endsWith("\r") ? "\r" : "";
                StringBuilder rewritten = new StringBuilder(match.group("indent"));
                String extraLayout = match.group("layout") == null || match.group("layout").isBlank()
                        ? ""
                        : ", " + match.group("layout").trim();
                boolean first = true;
                for (String declarator : match.group("declarators").split(",")) {
                    Matcher parsed = DECLARATOR.matcher(declarator);
                    parsed.matches();
                    if (!first) {
                        rewritten.append(' ');
                    }
                    first = false;
                    rewritten.append("layout(location = ")
                            .append(table.get(parsed.group(1)))
                            .append(extraLayout)
                            .append(") ")
                            .append(match.group("pre"))
                            .append(match.group("direction"))
                            .append(' ')
                            .append(match.group("post"))
                            .append(match.group("type"))
                            .append(' ')
                            .append(declarator.trim())
                            .append(';');
                }
                output.add(rewritten.append(match.group("tail")).append(carriage).toString());
            }
            return requireSeparateShaderObjects(output);
        }

        private static String requireSeparateShaderObjects(List<String> output) {
            String joined = String.join("\n", output);
            if (joined.contains(SEPARATE_SHADER_OBJECTS)) {
                return joined;
            }
            for (int index = 0; index < output.size(); index++) {
                Matcher version = VERSION.matcher(output.get(index).replace("\r", ""));
                if (version.matches()) {
                    if (Integer.parseInt(version.group(1)) >= CORE_VARYING_LOCATION_VERSION) {
                        return joined;
                    }
                    List<String> withExtension = new ArrayList<>(output);
                    withExtension.add(index + 1, "#extension " + SEPARATE_SHADER_OBJECTS + " : require");
                    withExtension.add(index + 2, "#line " + (index + 2));
                    return String.join("\n", withExtension);
                }
            }
            return joined;
        }
    }

    private static Integer explicitLocation(String layout) {
        if (layout == null) {
            return null;
        }
        Matcher location = LOCATION.matcher(layout);
        return location.find() ? Integer.parseInt(location.group(1)) : null;
    }

    static int typeSlots(String declaredType, Map<String, Integer> defines) {
        String type = declaredType.replaceAll("\\s+", "");
        int array = 1;
        int bracket = type.indexOf('[');
        if (bracket >= 0) {
            array = arrayLength(type.substring(bracket), defines);
            type = type.substring(0, bracket);
        }
        Matcher matrix = MATRIX.matcher(type);
        if (matrix.matches()) {
            int columns = Integer.parseInt(matrix.group(2));
            int rows = matrix.group(3) == null ? columns : Integer.parseInt(matrix.group(3));
            int perColumn = !matrix.group(1).isEmpty() && rows >= 3 ? 2 : 1;
            return columns * perColumn * array;
        }
        int wide = type.equals("dvec3") || type.equals("dvec4") ? 2 : 1;
        return wide * array;
    }

    private static int arrayLength(String brackets, Map<String, Integer> defines) {
        if (brackets == null || brackets.isBlank()) {
            return 1;
        }
        String size = brackets.replaceAll("[\\[\\]\\s]", "");
        if (size.matches("\\d+")) {
            return Math.max(1, Integer.parseInt(size));
        }
        return Math.max(1, defines.getOrDefault(size, 1));
    }

    private static String stripComments(String line, boolean insideBlock) {
        StringBuilder code = new StringBuilder(line.length());
        boolean block = insideBlock;
        for (int index = 0; index < line.length(); index++) {
            if (block) {
                if (line.startsWith("*/", index)) {
                    block = false;
                    index++;
                }
                continue;
            }
            if (line.startsWith("//", index)) {
                break;
            }
            if (line.startsWith("/*", index)) {
                block = true;
                index++;
                continue;
            }
            code.append(line.charAt(index));
        }
        return code.toString();
    }

    private static boolean endsInsideComment(String line, boolean insideBlock) {
        boolean block = insideBlock;
        for (int index = 0; index < line.length(); index++) {
            if (block) {
                if (line.startsWith("*/", index)) {
                    block = false;
                    index++;
                }
            } else if (line.startsWith("//", index)) {
                return false;
            } else if (line.startsWith("/*", index)) {
                block = true;
                index++;
            }
        }
        return block;
    }
}
