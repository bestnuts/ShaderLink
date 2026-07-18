# Compatibility validation

## Purpose

Validate that ShaderLink reaches each render path without crashes, skipped bindings, graphics API errors, or renderer-specific hooks...

## Profiles

```powershell
.\gradlew.bat :example:runClient
.\gradlew.bat "-Pshaderlink.compat=sodium" :example:runClient
.\gradlew.bat "-Pshaderlink.compat=iris" :example:runClient
```

`shaderlink.compat` accepts `vanilla`, `sodium`, or `iris`. The default is `vanilla`. The Iris profile also includes Sodium because Iris requires it.

## Validation flow

```text
Dependency resolution
-> client startup
-> resource reload and GPU compilation
-> menu GUI, textured GUI, and text
-> world terrain, block, sky, and fullscreen stages
-> entity, item, and particle geometry
-> reload and window resize
-> skipped, failed, Iris, and OpenGL diagnostics
-> visual verification
```

An `observed` diagnostic only proves that ShaderLink reached an execution path. A profile passes only when the full run also has no renderer or graphics API error and the output is visually valid.

## Reference environment

- Minecraft 26.2...
- Fabric Loader 0.19.3...
- Fabric API 0.152.1+26.2...
- Sodium 0.9.1+mc26.2...
- Iris 1.11.2+mc26.2...
- BSL 10.1.3...
- Java 25...
- Windows 11...
- NVIDIA GeForce RTX 5070, OpenGL 3.3.0 NVIDIA 591.44...

## Result

| Profile | Result | Render paths | Diagnostics |
| --- | --- | --- | --- |
| Vanilla | Pass | Nine paths observed; particle stimulus omitted in this run | No ShaderLink skip or failure |
| Sodium | Pass | All ten paths observed | No ShaderLink skip or failure |
| Iris, shader pack disabled | Pass | All ten paths observed | No ShaderLink skip or failure |
| Iris + BSL 10.1.3, before fallback | Fail | All ten hooks observed | Six unknown runtime pipelines and repeated `GL_INVALID_OPERATION` |
| Iris + BSL 10.1.3, post-composite fallback | Pass with reduced features | Fullscreen, entity model replay, world item replay, GUI, textured GUI, text, and GUI item paths remain active; other world geometry and world-stage paths are skipped | Damage-responsive smoke was visually confirmed; geometry replay executed without unknown runtime pipeline, graphics API error, or ShaderLink failure |

The active BSL run reached every ShaderLink hook, but this is not compatibility. Iris reported ShaderLink's generated `RenderPipeline` instances as missing from its override list. The run then produced graphics API errors every frame and was terminated.

The fallback uses the public `IrisApi.isShaderPackInUse()` state. It routes fullscreen passes, captured entity model meshes, and captured world item quads through ShaderLink's independent OpenGL post-composite devices while keeping UI passes and `ItemDisplayContext.GUI` active. World-stage, block, particle, and non-model entity submissions remain blocked. Item contexts are diagnosed independently as `GUI`, `GROUND`, `FIXED`, first-person, or third-person paths.

The BSL result is composited first, captured entity and item geometry is replayed against the main color and depth attachments in capture order, and fullscreen passes run afterward. The damage-responsive smoke example was visually confirmed over BSL. Block, particle, leash, flame, shadow, name-tag, and ShaderLink-controlled foil replay remain later tasks.

## Boundary

Iris documents that arbitrary custom shaders cannot generally be merged with a shader pack's programs. `IrisApi.assignPipeline` can classify a Minecraft pipeline as an Iris program, but that allows the shader pack program to replace the custom program and does not preserve ShaderLink shader behavior.

ShaderLink does not patch Iris internals or depend on a shader-pack-specific program. An active shader pack selects independent post-composite backends for fullscreen passes and ordered entity/item geometry replay. Unsupported geometry and world-stage passes remain isolated until their delayed replay implementations exist...

## Release gate

- Vanilla profile starts, enters a world, reloads, and exits cleanly...
- Sodium profile observes all scheduled paths without skip or graphics errors...
- Iris-disabled profile behaves like Sodium...
- Iris-active profile must execute fullscreen, entity model replay, world item replay, and UI paths while skipping unsupported world geometry and world-stage pipelines...
- F3+T reload and window resize must recreate cached programs and render targets without graphics errors...
- Any supported active-pack path must be visually checked independently of execution diagnostics...
- Vulkan remains untested and unsupported...

## Sources

- https://modrinth.com/mod/sodium
- https://modrinth.com/mod/iris/versions
- https://modrinth.com/shader/bsl-shaders
- https://github.com/IrisShaders/Iris/blob/trunk/docs/development/compatibility/core-shaders.md
