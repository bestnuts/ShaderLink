# Supported versions

## Build

```powershell
.\gradlew.bat buildSupportedVersions
```

The task creates one distribution JAR for each supported Minecraft release:

- `shaderlink-1.0.0+mc1.21.11.jar`
- `shaderlink-1.0.0+mc26.1.jar`
- `shaderlink-1.0.0+mc26.1.1.jar`
- `shaderlink-1.0.0+mc26.1.2.jar`
- `shaderlink-1.0.0+mc26.2.jar`

Use `-Pminecraft26Version=26.1`, `26.1.1`, or `26.1.2` with `:fabric-26.1:build` to build one 26.1 release.

## Runtime support

| Minecraft | Java | Render support |
| --- | --- | --- |
| 1.21.11 | 21 | Fullscreen, block, entity, and item passes |
| 26.1-26.1.2 | 25 | Fullscreen and world-stage passes |
| 26.2 | 25 | Full ShaderLink pipeline |

`api` and `common` are shared. Minecraft rendering, resource reload, and remapping differences remain inside the versioned Fabric modules.

## Release checks

- Build every supported JAR...
- Start each version with its matching Fabric API...
- Reload the ShaderLink resource pack...
- Verify fullscreen, block, entity, and item pipelines on 1.21.11...
- Verify world stages on 26.1 and the complete compatibility flow on 26.2...
