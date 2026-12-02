# NoMoWanderer — Agent Guide

## Supported Minecraft Versions & Worktrees

Currently supported versions: **`26.1.2`**, **`26.2`**, and **`26.3`**.

- Each supported version lives on its own branch (`26.1.2`, `26.2`, `26.3`) and may be checked out in sibling git worktrees (check `git worktree list`).
- **Always ask the user** whether changes made on one version should also be ported (cherry-picked or adapted) to the other supported versions.
- Do not push branches to remote unless explicitly requested.

## Verification & Testing

- **Primary verification command**:
  ```powershell
  .\gradlew gameTests
  ```
  This runs both `:fabric:runGameTest` and `:neoforge:runGameTestServer`, verifying compilation, resource/data pack loading, registration, and gameplay behavior across both loaders at once.
- To also verify jar packaging across all modules:
  ```powershell
  .\gradlew :common:build :neoforge:build :fabric:build
  ```
- In `CommonGameTests`, use `CommonGameTests.getRelativePos(...)` instead of `GameTestHelper.relativePos(...)` to avoid a Fabric/NeoForge rotation mismatch.

## Project Structure

Multiloader Gradle project targeting **Java 25** with **zero required third-party dependencies** (Curios is optional on NeoForge):

- **`common/`**: Shared gameplay logic, blocks, items, block entities, client renderers, config, commands, and `CommonGameTests`.
  - `nomowanderer.signs`: `NoSolicitingSignRegistry`, `NoSolicitingSignVariant`, and `NoSolicitingHangingSignVariant` track dynamically discovered vanilla and modded `WoodType`s.
  - `nomowanderer.pack`: `DynamicSignPackResources` and `DynamicSignPackRepositorySource` provide an always-enabled, in-memory built-in `PackResources` (at `Pack.Position.BOTTOM` so user packs can override it) that generates sign blockstates, layered item models, fallback `en_us` lang entries, loot tables, 1:1 upgrade recipes, and tags at runtime for all vanilla and modded woods.
  - `nomowanderer.world.EntitySpawnHandler`: Cancels or moves configured entity spawns near `NoSolicitingSignBlockEntity`, `TraderRugBlockEntity`, or players carrying an enabled `AntiSolicitorTalismanItem`.
- **`neoforge/`**: Uses `RegisterEvent` (`EventPriority.LOWEST`) for dynamic sign discovery/registration, `BlockEntityTypeAddBlocksEvent` to attach dynamic sign blocks to `NO_SOLICITING_SIGN_BE`, and `AddPackFindersEvent` to register the dynamic pack.
- **`fabric/`**: Uses `RegistryEntryAddedCallback.allEntries(BuiltInRegistries.BLOCK, ...)` for dynamic sign discovery/registration, `FabricBlockEntityType.addValidBlock(...)`, and `BuiltInPackSourceMixin` (`nomowanderer.mixins.json`) to register the dynamic pack.

## Key Design Invariants

- **Backwards-compatible Oak IDs**: Oak's regular sign keeps `nomowanderer:no_soliciting_sign` (standing + item) and `nomowanderer:no_soliciting_sign_wall` (wall) so existing worlds and GameTest structures require no migration. Other vanilla woods use `<wood>_no_soliciting_sign` / `<wood>_no_soliciting_wall_sign`.
- **Hanging sign IDs**: All woods (including Oak) use `<wood>_no_soliciting_hanging_sign` and `<wood>_no_soliciting_wall_hanging_sign`.
- **Modded wood IDs**: Namespace-prefixed as `<modid>_<wood>_no_soliciting_[wall_][hanging_]sign` to avoid cross-mod collisions.
- **Keep dependency-free**: Do not introduce required external library dependencies (e.g., Moonlight Lib) for dynamic wood/resource support.
- **Tag translations**: Whenever adding new custom item tags, include `tag.item.nomowanderer.<path>` in `common/src/main/resources/assets/nomowanderer/lang/en_us.json` to keep Fabric's tag convention warnings clean.

## Version-Specific Gotchas (26.1.2 vs 26.2 vs 26.3)

Keep these API/rendering differences in mind when porting between supported branches:

- **Sign rendering (`26.1.2` vs `26.2+`)**:
  - In **`26.2` and `26.3`**, vanilla renders wooden sign bases via block models (`_rot_0..3`, `_attached_rot_0..3`, `*_wall_sign`, `*_wall_hanging_sign`), and `NoSolicitingSignBlockEntityRenderer` only renders the emerald overlay.
  - In **`26.1.2`**, vanilla renders wooden sign bases via `BlockEntityRenderer` (`Sheets` / `HangingSignRenderer`), and separate `*_wall_sign` / `*_wall_hanging_sign` block models do **not** exist—wall sign blockstates must point to the standing/ceiling particle-only block models (`<wood>_sign` / `<wood>_hanging_sign`).
- **`Pack.ResourcesSupplier` (`26.1.2`/`26.2` vs `26.3`)**:
  - **`26.3`** uses `openMetadata(PackLocationInfo)` (returning `PackMetadataResources`) and `openResources(PackLocationInfo, Pack.Metadata)` (returning `Stream<PackResources>`).
  - **`26.1.2` and `26.2`** use `openPrimary(PackLocationInfo)` and `openFull(PackLocationInfo, Pack.Metadata)` (returning `PackResources`).
- **Renderer APIs (`26.1.2`/`26.2` vs `26.3`)**:
  - **`26.3`** uses `poseStack.rotateDegrees(Axis.YP, ...)` and 7-arg `nodeCollector.submitModel(...)`.
  - **`26.1.2` and `26.2`** use `poseStack.mulPose(Axis.YP.rotationDegrees(...))` and 8-arg `nodeCollector.submitModel(..., null)`.
- **Entity type constants (`26.1.2` vs `26.2+`)**:
  - **`26.1.2`** uses `EntityType.WANDERING_TRADER`; **`26.2` and `26.3`** use `EntityTypes.WANDERING_TRADER`.
