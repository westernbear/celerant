# Contributing to Celerant

Search [existing issues](https://github.com/westernbear/celerant/issues) before opening a report. Include the Minecraft, loader, Celerant, and MCglTF versions, steps to reproduce, and a minimal log excerpt. Use the [security policy](SECURITY.md) for vulnerabilities.

For a pull request, describe the behavior or documentation change and how you verified it. Build instructions and the test commands are in the [README](README.md#building-from-source). For loader-specific changes, identify which loader you verified. For rendering changes, include the model's reuse terms, relevant versions, and screenshot evidence. Keep private avatar files and personal data out of public reports.

Follow the [code of conduct](CODE_OF_CONDUCT.md) in project discussions.

## Publishing to Modrinth

Tag pushes upload the Fabric, NeoForge, and Paper JARs to [Modrinth project `celerant`](https://modrinth.com/project/celerant) when the `MODRINTH_ACCESS_TOKEN` repository secret is set. The token needs the `CREATE_VERSION` scope.

To publish manually, set the same token and run `publishModrinth` with the MCglTF properties from [Building from source](README.md#building-from-source):

```bash
MODRINTH_ACCESS_TOKEN=... ./gradlew publishModrinth \
  -PlocalMcgltfApi=... -PlocalMcgltfCommon=... \
  -PlocalMcgltfFabric=... -PlocalMcgltfNeoForge=...
```

The Paper plugin is a separate build, so publish it separately:

```bash
MODRINTH_ACCESS_TOKEN=... ./gradlew -p celerant-paper build modrinth
```
