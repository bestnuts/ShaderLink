package me.bestnuts.shaderlink.fabric.compat;

import com.mojang.renderpearl.backend.opengl.GlTextureView;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import me.bestnuts.shaderlink.fabric.render.GeometryDepthAttachment;
import me.bestnuts.shaderlink.fabric.render.GeometryDepthConvention;
import me.bestnuts.shaderlink.fabric.render.GeometryDepthFallback;
import me.bestnuts.shaderlink.fabric.render.GeometryDepthSource;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Objects;

final class IrisGeometryDepthSource implements GeometryDepthSource {

    private static final Logger LOGGER = LoggerFactory.getLogger(IrisGeometryDepthSource.class);

    private final ShaderPackState shaderPackState;
    private final Method pipelineManager;
    private final Method currentPipeline;
    private @Nullable Class<?> pipelineType;
    private @Nullable Field renderTargets;
    private @Nullable Field depthSourceFramebuffer;
    private @Nullable Method framebufferId;
    private @Nullable Method currentDepthTexture;
    private @Nullable GpuTexture capturedDepth;
    private @Nullable GpuTextureView capturedDepthView;
    private int capturedWidth;
    private int capturedHeight;
    private int drawFramebuffer;
    private boolean captured;
    private boolean failed;
    private boolean closed;

    IrisGeometryDepthSource(ShaderPackState shaderPackState) throws ReflectiveOperationException {
        this.shaderPackState = Objects.requireNonNull(shaderPackState, "shaderPackState");
        Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
        pipelineManager = iris.getMethod("getPipelineManager");
        currentPipeline = pipelineManager.getReturnType().getMethod("getPipelineNullable");
    }

    @Override
    public void beginFrame() {
        requireOpen();
        captured = false;
    }

    @Override
    public void capture(RenderTarget output) {
        RenderSystem.assertOnRenderThread();
        requireOpen();
        if (failed || !shaderPackState.active()) {
            return;
        }
        try {
            RenderTarget renderTarget = Objects.requireNonNull(output, "output");
            IrisDepthSource source = currentDepthSource();
            GlTextureView destination = prepareTarget(source.texture(), renderTarget);
            copyDepth(
                    source.framebuffer(),
                    renderTarget.width,
                    renderTarget.height,
                    destination
            );
            captured = true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
            failed = true;
            captured = false;
            LOGGER.error(
                    "ShaderLink Iris depth access failed and was disabled for this session",
                    unwrap(exception)
            );
        }
    }

    @Override
    public @Nullable GeometryDepthAttachment resolve(RenderTarget output) {
        requireOpen();
        GpuTexture target = capturedDepth;
        GpuTextureView view = capturedDepthView;
        if (!captured || target == null || view == null
                || capturedWidth != output.width || capturedHeight != output.height) {
            return null;
        }
        GlTextureView depth = requireGlTextureView(view);
        // Iris 1.11.7 keeps Minecraft's reversed depth and only inverts depth reads inside shader
        // packs, so the captured buffer is reversed like the main target (sky 0, near larger).
        return new GeometryDepthAttachment(
                depth.glId(),
                depth.fboMipLevel(),
                capturedWidth,
                capturedHeight,
                GeometryDepthConvention.REVERSED
        );
    }

    @Override
    public GeometryDepthFallback fallback() {
        return shaderPackState.active()
                ? GeometryDepthFallback.PREPASS
                : GeometryDepthFallback.OUTPUT;
    }

    private IrisDepthSource currentDepthSource() throws ReflectiveOperationException {
        Object manager = pipelineManager.invoke(null);
        Object pipeline = currentPipeline.invoke(manager);
        if (pipeline == null) {
            throw new IllegalStateException("Iris rendering pipeline is unavailable");
        }
        preparePipelineAccess(pipeline.getClass());
        Object targets = Objects.requireNonNull(renderTargets, "renderTargets").get(pipeline);
        Object framebuffer = Objects.requireNonNull(
                depthSourceFramebuffer,
                "depthSourceFramebuffer"
        ).get(targets);
        Object texture = Objects.requireNonNull(currentDepthTexture, "currentDepthTexture").invoke(targets);
        if (!(texture instanceof GpuTexture depth)) {
            throw new IllegalStateException("Iris current depth is not a GPU texture");
        }
        return new IrisDepthSource(
                (int) Objects.requireNonNull(framebufferId, "framebufferId").invoke(framebuffer),
                depth
        );
    }

    private void preparePipelineAccess(Class<?> type) throws ReflectiveOperationException {
        if (pipelineType == type) {
            return;
        }
        Field targets = type.getDeclaredField("renderTargets");
        targets.setAccessible(true);
        Field sourceFramebuffer = targets.getType().getDeclaredField("depthSourceFb");
        sourceFramebuffer.setAccessible(true);
        Method id = sourceFramebuffer.getType().getMethod("getId");
        Method texture = targets.getType().getMethod("getDepthTexture");
        pipelineType = type;
        renderTargets = targets;
        depthSourceFramebuffer = sourceFramebuffer;
        framebufferId = id;
        currentDepthTexture = texture;
    }

    private GlTextureView prepareTarget(GpuTexture source, RenderTarget output) {
        GpuTexture target = capturedDepth;
        if (target == null
                || capturedWidth != output.width
                || capturedHeight != output.height
                || target.getFormat() != source.getFormat()) {
            destroyCapturedDepth();
            int usage = GpuTexture.USAGE_COPY_DST
                    | GpuTexture.USAGE_TEXTURE_BINDING
                    | GpuTexture.USAGE_RENDER_ATTACHMENT;
            capturedDepth = RenderSystem.getDevice().createTexture(
                    "ShaderLink Iris geometry depth",
                    usage,
                    source.getFormat(),
                    output.width,
                    output.height,
                    1,
                    1
            );
            capturedDepthView = RenderSystem.getDevice().createTextureView(capturedDepth);
            capturedWidth = output.width;
            capturedHeight = output.height;
        }
        return requireGlTextureView(Objects.requireNonNull(capturedDepthView, "capturedDepthView"));
    }

    private void copyDepth(
            int sourceFramebuffer,
            int width,
            int height,
            GlTextureView destination
    ) {
        ensureFramebuffers();
        int previousRead = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int previousDraw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        try {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, sourceFramebuffer);
            requireComplete(GL30.GL_READ_FRAMEBUFFER, "source");

            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, drawFramebuffer);
            GL30.glFramebufferTexture2D(
                    GL30.GL_DRAW_FRAMEBUFFER,
                    GL30.GL_DEPTH_ATTACHMENT,
                    GL11.GL_TEXTURE_2D,
                    destination.glId(),
                    destination.fboMipLevel()
            );
            GL11.glDrawBuffer(GL11.GL_NONE);
            requireComplete(GL30.GL_DRAW_FRAMEBUFFER, "destination");

            while (GL11.glGetError() != GL11.GL_NO_ERROR) {
            }
            GL30.glBlitFramebuffer(
                    0,
                    0,
                    width,
                    height,
                    0,
                    0,
                    destination.getWidth(0),
                    destination.getHeight(0),
                    GL11.GL_DEPTH_BUFFER_BIT,
                    GL11.GL_NEAREST
            );
            int error = GL11.glGetError();
            if (error != GL11.GL_NO_ERROR) {
                throw new IllegalStateException("Iris depth blit failed: 0x" + Integer.toHexString(error));
            }
        } finally {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, previousRead);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousDraw);
        }
    }

    private GlTextureView requireGlTextureView(GpuTextureView view) {
        if (view instanceof GlTextureView depth) {
            return depth;
        }
        throw new IllegalStateException("captured Iris depth texture is not backed by OpenGL");
    }

    private void ensureFramebuffers() {
        if (drawFramebuffer == 0) {
            drawFramebuffer = GL30.glGenFramebuffers();
        }
    }

    private void requireComplete(int target, String name) {
        int status = GL30.glCheckFramebufferStatus(target);
        if (status != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException(
                    "Iris depth " + name + " framebuffer is incomplete: 0x" + Integer.toHexString(status)
            );
        }
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("Iris geometry depth source is closed");
        }
    }

    private Throwable unwrap(Throwable throwable) {
        if (throwable instanceof InvocationTargetException invocation && invocation.getCause() != null) {
            return invocation.getCause();
        }
        return throwable;
    }

    private void destroyCapturedDepth() {
        if (capturedDepthView != null) {
            capturedDepthView.close();
            capturedDepthView = null;
        }
        if (capturedDepth != null) {
            capturedDepth.close();
            capturedDepth = null;
        }
        capturedWidth = 0;
        capturedHeight = 0;
    }

    @Override
    public void close() {
        if (!closed) {
            RenderSystem.assertOnRenderThread();
            closed = true;
            destroyCapturedDepth();
            if (drawFramebuffer != 0) {
                GL30.glDeleteFramebuffers(drawFramebuffer);
                drawFramebuffer = 0;
            }
        }
    }

    private record IrisDepthSource(int framebuffer, GpuTexture texture) {

        private IrisDepthSource {
            Objects.requireNonNull(texture, "texture");
        }
    }
}
