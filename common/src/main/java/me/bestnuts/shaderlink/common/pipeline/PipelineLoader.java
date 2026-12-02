package me.bestnuts.shaderlink.common.pipeline;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.BlockRenderLayer;
import me.bestnuts.shaderlink.api.pipeline.ColorWriteMask;
import me.bestnuts.shaderlink.api.pipeline.DepthTest;
import me.bestnuts.shaderlink.api.pipeline.RenderPass;
import me.bestnuts.shaderlink.api.pipeline.RenderPassDefinition;
import me.bestnuts.shaderlink.api.pipeline.RenderState;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.ItemTextureMarker;
import me.bestnuts.shaderlink.api.pipeline.ItemPositionYAbove;
import me.bestnuts.shaderlink.api.pipeline.ItemPositionYBelow;
import me.bestnuts.shaderlink.api.pipeline.ItemRenderMode;
import me.bestnuts.shaderlink.api.pipeline.ItemSelector;
import me.bestnuts.shaderlink.api.pipeline.ItemSelectorGroup;
import me.bestnuts.shaderlink.api.pipeline.ItemVertexColor;
import me.bestnuts.shaderlink.api.pipeline.ColorRange;
import me.bestnuts.shaderlink.api.pipeline.ShaderPipelineDefinition;
import me.bestnuts.shaderlink.api.pipeline.WorldRenderStage;
import me.bestnuts.shaderlink.api.shader.ShaderProgramDefinition;
import me.bestnuts.shaderlink.api.shader.ShaderResource;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class PipelineLoader {

    private static final Set<String> PIPELINE_FIELDS = Set.of("passes");
    private static final Set<String> PASS_FIELDS = Set.of(
            "name",
            "type",
            "stage",
            "vertex",
            "fragment",
            "blend",
            "state",
            "selectors",
            "mode",
            "priority"
    );
    private static final Set<String> STATE_FIELDS = Set.of(
            "depth_test",
            "depth_write",
            "cull",
            "color_write",
            "block_layers"
    );

    public ShaderPipelineDefinition load(String id, InputStream input) {
        Objects.requireNonNull(input, "input");
        return load(id, new InputStreamReader(input, StandardCharsets.UTF_8));
    }

    public ShaderPipelineDefinition load(String id, Reader source) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(source, "source");

        try {
            JsonReader reader = new JsonReader(source);
            reader.setStrictness(Strictness.STRICT);
            JsonElement document = JsonParser.parseReader(reader);
            JsonObject pipeline = object(document, "$", id);
            rejectUnknownFields(pipeline, PIPELINE_FIELDS, "$", id);
            JsonArray passes = array(required(pipeline, "passes", "$", id), "$.passes", id);

            List<RenderPass> definitions = new ArrayList<>(passes.size());
            for (int index = 0; index < passes.size(); index++) {
                definitions.add(pass(passes.get(index), index, id));
            }

            return new ShaderPipelineDefinition(id, definitions);
        } catch (PipelineLoadingException exception) {
            throw exception;
        } catch (JsonParseException | IllegalStateException exception) {
            throw failure(id, "$", "malformed JSON", exception);
        } catch (IllegalArgumentException exception) {
            throw failure(id, "$", exception.getMessage(), exception);
        }
    }

    private RenderPass pass(JsonElement element, int index, String id) {
        String path = "$.passes[" + index + "]";
        JsonObject pass = object(element, path, id);
        rejectUnknownFields(pass, PASS_FIELDS, path, id);

        String name = string(required(pass, "name", path, id), path + ".name", id);
        RenderPassType type = enumValue(
                RenderPassType.class,
                string(required(pass, "type", path, id), path + ".type", id),
                path + ".type",
                id
        );
        Optional<WorldRenderStage> worldStage = pass.has("stage")
                ? Optional.of(enumValue(
                        WorldRenderStage.class,
                        string(pass.get("stage"), path + ".stage", id),
                        path + ".stage",
                        id
                ))
                : type.worldStage();
        ShaderResource vertex = resource(pass, "vertex", path, id);
        ShaderResource fragment = resource(pass, "fragment", path, id);
        BlendMode blendMode = pass.has("blend")
                ? enumValue(BlendMode.class, string(pass.get("blend"), path + ".blend", id), path + ".blend", id)
                : BlendMode.OPAQUE;
        RenderState renderState = pass.has("state")
                ? renderState(pass.get("state"), type, path + ".state", id)
                : RenderState.defaults(type);
        int priority = pass.has("priority")
                ? integer(pass.get("priority"), path + ".priority", id)
                : 0;
        List<ItemSelector> selectors = pass.has("selectors")
                ? itemSelectors(pass.get("selectors"), path + ".selectors", id)
                : List.of();
        ItemRenderMode itemRenderMode = pass.has("mode")
                ? enumValue(ItemRenderMode.class, string(pass.get("mode"), path + ".mode", id), path + ".mode", id)
                : ItemRenderMode.OVERLAY;

        try {
            ShaderProgramDefinition program = new ShaderProgramDefinition(
                    vertex,
                    fragment
            );
            return new RenderPassDefinition(name, type, worldStage, program, blendMode, renderState, selectors, itemRenderMode, priority);
        } catch (NullPointerException | IllegalArgumentException exception) {
            throw failure(id, path, exception.getMessage(), exception);
        }
    }

    private List<ItemSelector> itemSelectors(JsonElement element, String path, String id) {
        if (element.isJsonObject()) return List.of(itemSelector(element, path, id, 0));
        return selectorList(element, path, id, 0);
    }

    private List<ItemSelector> selectorList(JsonElement element, String path, String id, int depth) {
        JsonArray values = array(element, path, id);
        if (values.isEmpty()) throw failure(id, path, "must not be empty");
        List<ItemSelector> selectors = new ArrayList<>(values.size());
        for (int index = 0; index < values.size(); index++) selectors.add(itemSelector(values.get(index), path + "[" + index + "]", id, depth));
        return selectors;
    }

    private ItemSelector itemSelector(JsonElement element, String path, String id, int depth) {
        if (depth > 16) throw failure(id, path, "selector nesting exceeds 16 levels");
        JsonObject selector = object(element, path, id);
        if (selector.has("all") || selector.has("any")) {
            String operator = selector.has("all") ? "all" : "any";
            rejectUnknownFields(selector, Set.of(operator), path, id);
            return new ItemSelectorGroup(operator.equals("all"), selectorList(selector.get(operator), path + "." + operator, id, depth + 1));
        }
        String type = string(required(selector, "type", path, id), path + ".type", id);
        if (type.equals("texture_marker")) {
            rejectUnknownFields(selector, Set.of("type", "rgb", "alpha"), path, id);
            int[] rgb = integers(required(selector, "rgb", path, id), 3, path + ".rgb", id);
            int[] alpha = integers(required(selector, "alpha", path, id), 2, path + ".alpha", id);
            return new ItemTextureMarker(rgb[0], rgb[1], rgb[2], alpha[0], alpha[1]);
        }
        if (type.equals("position_y_below")) {
            rejectUnknownFields(selector, Set.of("type", "value"), path, id);
            return new ItemPositionYBelow(number(required(selector, "value", path, id), path + ".value", id));
        }
        if (type.equals("position_y_above")) {
            rejectUnknownFields(selector, Set.of("type", "value"), path, id);
            return new ItemPositionYAbove(number(required(selector, "value", path, id), path + ".value", id));
        }
        if (type.equals("vertex_color")) {
            rejectUnknownFields(selector, Set.of("type", "red", "green", "blue"), path, id);
            if (!selector.has("red") && !selector.has("green") && !selector.has("blue")) throw failure(id, path, "at least one color channel is required");
            return new ItemVertexColor(colorRange(selector, "red", path, id), colorRange(selector, "green", path, id), colorRange(selector, "blue", path, id));
        }
        throw failure(id, path + ".type", "unsupported value: " + type);
    }

    private ColorRange colorRange(JsonObject selector, String channel, String path, String id) {
        if (!selector.has(channel)) return new ColorRange(0, 255);
        String channelPath = path + "." + channel;
        JsonArray values = array(selector.get(channel), channelPath, id);
        if (values.size() < 1 || values.size() > 2) throw failure(id, channelPath, "expected [value] or [min, max]");
        int min = integer(values.get(0), channelPath + "[0]", id);
        int max = values.size() == 1 ? min : integer(values.get(1), channelPath + "[1]", id);
        try {
            return new ColorRange(min, max);
        } catch (IllegalArgumentException exception) {
            throw failure(id, channelPath, exception.getMessage(), exception);
        }
    }

    private int[] integers(JsonElement element, int size, String path, String id) {
        JsonArray values = array(element, path, id);
        if (values.size() != size) throw failure(id, path, "expected " + size + " integers");
        int[] result = new int[size];
        for (int index = 0; index < size; index++) result[index] = integer(values.get(index), path + "[" + index + "]", id);
        return result;
    }

    private RenderState renderState(JsonElement element, RenderPassType type, String path, String id) {
        JsonObject state = object(element, path, id);
        rejectUnknownFields(state, STATE_FIELDS, path, id);
        RenderState defaults = RenderState.defaults(type);
        DepthTest depthTest = state.has("depth_test")
                ? enumValue(
                        DepthTest.class,
                        string(state.get("depth_test"), path + ".depth_test", id),
                        path + ".depth_test",
                        id
                )
                : defaults.depthTest();
        boolean depthWrite = state.has("depth_write")
                ? bool(state.get("depth_write"), path + ".depth_write", id)
                : defaults.depthWrite();
        boolean cull = state.has("cull")
                ? bool(state.get("cull"), path + ".cull", id)
                : defaults.cull();
        ColorWriteMask colorWrite = state.has("color_write")
                ? enumValue(
                        ColorWriteMask.class,
                        string(state.get("color_write"), path + ".color_write", id),
                        path + ".color_write",
                        id
                )
                : defaults.colorWrite();
        Set<BlockRenderLayer> blockLayers = state.has("block_layers")
                ? blockLayers(state.get("block_layers"), path + ".block_layers", id)
                : defaults.blockLayers();
        return new RenderState(depthTest, depthWrite, cull, colorWrite, blockLayers);
    }

    private Set<BlockRenderLayer> blockLayers(JsonElement element, String path, String id) {
        JsonArray values = array(element, path, id);
        if (values.isEmpty()) {
            throw failure(id, path, "must not be empty");
        }
        EnumSet<BlockRenderLayer> layers = EnumSet.noneOf(BlockRenderLayer.class);
        for (int index = 0; index < values.size(); index++) {
            String itemPath = path + "[" + index + "]";
            BlockRenderLayer layer = enumValue(
                    BlockRenderLayer.class,
                    string(values.get(index), itemPath, id),
                    itemPath,
                    id
            );
            if (!layers.add(layer)) {
                throw failure(id, itemPath, "duplicate value: " + layer.name().toLowerCase(Locale.ROOT));
            }
        }
        return layers;
    }

    private ShaderResource resource(JsonObject object, String field, String path, String id) {
        String fieldPath = path + "." + field;
        String value = string(required(object, field, path, id), fieldPath, id);

        try {
            return ShaderResource.parse(value);
        } catch (IllegalArgumentException exception) {
            throw failure(id, fieldPath, exception.getMessage(), exception);
        }
    }

    private JsonElement required(JsonObject object, String field, String path, String id) {
        if (!object.has(field)) {
            throw failure(id, path + "." + field, "required field is missing");
        }
        return object.get(field);
    }

    private JsonObject object(JsonElement element, String path, String id) {
        if (element == null || !element.isJsonObject()) {
            throw failure(id, path, "expected object");
        }
        return element.getAsJsonObject();
    }

    private JsonArray array(JsonElement element, String path, String id) {
        if (element == null || !element.isJsonArray()) {
            throw failure(id, path, "expected array");
        }
        return element.getAsJsonArray();
    }

    private String string(JsonElement element, String path, String id) {
        if (element == null || !element.isJsonPrimitive()) {
            throw failure(id, path, "expected string");
        }

        JsonPrimitive value = element.getAsJsonPrimitive();
        if (!value.isString()) {
            throw failure(id, path, "expected string");
        }

        String string = value.getAsString();
        if (string.isBlank()) {
            throw failure(id, path, "must not be blank");
        }
        return string;
    }

    private int integer(JsonElement element, String path, String id) {
        if (element == null || !element.isJsonPrimitive()) {
            throw failure(id, path, "expected integer");
        }

        JsonPrimitive value = element.getAsJsonPrimitive();
        String number = value.getAsString();
        if (!value.isNumber() || !number.matches("-?\\d+")) {
            throw failure(id, path, "expected integer");
        }

        try {
            return Integer.parseInt(number);
        } catch (NumberFormatException exception) {
            throw failure(id, path, "integer is out of range", exception);
        }
    }

    private float number(JsonElement element, String path, String id) {
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw failure(id, path, "expected number");
        }
        float value = element.getAsFloat();
        if (!Float.isFinite(value)) throw failure(id, path, "number must be finite");
        return value;
    }

    private boolean bool(JsonElement element, String path, String id) {
        if (element == null || !element.isJsonPrimitive()) {
            throw failure(id, path, "expected boolean");
        }
        JsonPrimitive value = element.getAsJsonPrimitive();
        if (!value.isBoolean()) {
            throw failure(id, path, "expected boolean");
        }
        return value.getAsBoolean();
    }

    private <E extends Enum<E>> E enumValue(Class<E> type, String value, String path, String id) {
        try {
            return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw failure(id, path, "unsupported value: " + value, exception);
        }
    }

    private void rejectUnknownFields(JsonObject object, Set<String> fields, String path, String id) {
        for (String field : object.keySet()) {
            if (!fields.contains(field)) {
                throw failure(id, path + "." + field, "unknown field");
            }
        }
    }

    private PipelineLoadingException failure(String id, String path, String message) {
        return new PipelineLoadingException("Invalid pipeline " + id + " at " + path + ": " + message);
    }

    private PipelineLoadingException failure(String id, String path, String message, Throwable cause) {
        return new PipelineLoadingException("Invalid pipeline " + id + " at " + path + ": " + message, cause);
    }
}
