# Graph Report - celerant  (2026-12-22)

## Corpus Check
- 220 files · ~143,777 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 28 file(s) not represented in the graph (top: .tsv 9, (none) 4, .patch 3)

## Summary
- 2928 nodes · 6583 edges · 205 communities (126 shown, 79 thin omitted)
- Extraction: 92% EXTRACTED · 8% INFERRED · 0% AMBIGUOUS · INFERRED: 513 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `a26ba766`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- com.mojang.blaze3d.vertex.PoseStack
- Toon Assets Python Tooling
- VRM Rig and Mixins
- CelerantConfig.java
- VrmRuntime
- Worldgen Validation Scripts
- de.javagl.jgltf.model.NodeModel
- Paper Plugin API Patterns
- js-yaml Minified Copy A
- js-yaml Minified Copy B
- Worldgen JSON Validation
- Minecraft Commands Reference
- .roundTripBytes
- CI Build Workflow
- RemoteAvatarManager.java
- Minified JS Bundle A
- Minified JS Bundle B
- Props
- Radial Menu Actions
- 5. Adoption plan
- OscCodec
- BlueprintEngine
- Remote Cache Management
- ToonStyle
- net.minecraft.network.protocol.common.custom.CustomPacketPayload
- steps
- Hardened Avatar Upload
- CelerantApiImpl
- Implementation run 2026-12-15 11:20 — P0/P1/P4
- VrmRuntime
- Celerant Config Screen
- Publishing Gradle Patterns
- Bone Cloth Simulator
- org.spongepowered.asm.mixin.Mixin
- Test Layout Validation
- docs/README.md player guide
- BlueprintEngine
- Minified JS Bundle C
- Minified JS Bundle D
- Radial Menu Document Concepts
- Minified JS Bundle E
- Minified JS Bundle F
- Resource Pack Assets
- Server Admin Checklists
- .register
- .resolveRenderViews
- Minified JS Bundle G
- Minified JS Bundle H
- Toon Sidecar Derivation Docs
- VrmLocomotion
- EssentialsX Ops Checklists
- Worldgen JSON Formats
- with
- EmoteCatalog
- VrmRuntime.java
- MotionStudio
- GitHub SEO Planning
- Issue Template Forms
- Fabric API Patterns
- Data Generation Patterns
- Minified JS Bundle I
- Minecraft Image Asset Recipes
- Minified JS Bundle J
- Resource Pack Validation
- WorldEdit Safety Checklists
- fetch-mcgltf.sh
- jobs
- NeoForgePlatformHelper
- Multiloader Registration Patterns
- Architectury Layout Reference
- Datapack Validation Scripts
- Plugin Layout Validation
- Community and Contributing Docs
- NeoForge Modding Patterns
- AGENTS Visual Gates
- org.junit.jupiter.api.Test
- .start
- Sendagaya Example Tooling
- CI Secret Environment
- NeoForge Item Patterns
- Forge Data Generation
- .handle
- neoforge
- Paper Plugin Main Class
- Changelog Migration Notes
- FabricPlatformHelper
- TwitchChatBridge
- Sendagaya Cloth ILM Map
- Untangle Decision Concepts
- LangParityTest.java
- Sendagaya Face SDF Map
- Genshin ILM Channel Packing
- Sendagaya Eye ILM Regions
- Sendagaya Eye Material ILM
- Sendagaya Hair Crown ILM
- VrmClientCommands.java
- VmcState
- path
- docs/modrinth.md Modrinth page copy
- curseforge.md
- net.minecraft.client.KeyMapping
- Paper Plugin Descriptor
- Sendagaya Material 2 ILM
- Sendagaya Material 4 ILM
- Toon Ramp Band Rows
- Sendagaya Hair Ramp Texture
- Loco Facade Concepts
- IdlePresetCatalog
- CI Environment Variables
- Release Version Outputs
- SharedSkinningMixin.java
- Image Prompt Patterns
- Asset Brief Scaffolding
- Build Check Scripts
- Version Sanity Scripts
- org.spongepowered.asm.mixin.injection.Inject
- Sendagaya Face Shadow Encoding
- Sendagaya Material 11 ILM
- Sendagaya Material 12 ILM
- Sendagaya Material 13 ILM
- Sendagaya Material 14 ILM
- Sendagaya Material 1 ILM
- Sendagaya Material 6 ILM
- Sendagaya Metal MatCap
- Warudo feature parity in Celerant
- ScenePresetStore
- ItemInHandRendererMixin.java
- Locomotion Implementation Plan
- LivingEntityRendererMixin.java
- Sendagaya Material 0 ILM
- Sendagaya Material 16 ILM
- Sendagaya Material 3 ILM
- VrmLocomotion
- TwitchEventSubBridge
- GitHub Social Banner
- Paper Plugin Avatar Relay
- CelerantFabricClientGameTest
- RCON Backup Scripts
- Sendagaya Material 5 ILM
- .execute
- Spring Bone XPBD Mapping
- API CI Job
- Publish CI Job
- Minified JS Bundle M
- Minified JS Bundle N
- Continue this work on another machine
- Celerant Brand Icon
- Modrinth Project Icon
- BoneCloth Runtime Hook Docs
- XPBD BoneCloth Design Plan
- Toon Run Pack Script
- Workflow Snippet Validation
- Warudo Layering Concepts
- Release Script
- Toon Preflight Script
- NeoForge Toon Run Script
- ToonShaderProjectionMixin.java
- net.minecraft.client.Minecraft
- run-client-gametest.sh
- .tick
- .setExpression
- NeoForgePlatformHelper.java
- BlueprintEditorScreen
- MotionClip
- CelerantNeoForge.java
- .runShaderPackMatrixRow
- VrmAvatarHandle
- VirtualCameraBridge
- com.google.gson.JsonObject
- Override
- CelerantNetworking
- BlueprintGraph
- SpringBoneCollider
- Mocap hardware/software bridge design
- .step
- ICelerantPlatformHelper
- OscMessage
- .captureFrameStats
- MjpegFrame
- MatrixRow
- .graph
- .measureToonSignal
- api/README.md Celerant API
- .stopEmote

## God Nodes (most connected - your core abstractions)
1. `VrmRuntime` - 128 edges
2. `CelerantFabricClientGameTest` - 112 edges
3. `VrmRig` - 38 edges
4. `BoneClothGraph` - 34 edges
5. `Bone` - 30 edges
6. `CelerantNetworking` - 30 edges
7. `CelerantConfig` - 28 edges
8. `NeoForgePlatformHelper` - 25 edges
9. `Props` - 24 edges
10. `Celerant` - 23 edges

## Surprising Connections (you probably didn't know these)
- `Status summary` --references--> `VrmAvatarHandle`  [INFERRED]
  docs/warudo-parity.md → api/src/main/java/io/github/westernbear/celerant/api/VrmAvatarHandle.java
- `Goal` --references--> `VmcState`  [INFERRED]
  docs/mocap-bridge-design.md → common/src/main/java/io/github/westernbear/celerant/client/vmc/VmcState.java
- `Normalized frame contract` --references--> `VmcState`  [INFERRED]
  docs/mocap-bridge-design.md → common/src/main/java/io/github/westernbear/celerant/client/vmc/VmcState.java
- `Modrinth page toon shading boundary` --semantically_similar_to--> `ToonShader compositing boundary`  [INFERRED] [semantically similar]
  docs/modrinth.md → README.md
- `Paper JAR relay installation` --conceptually_related_to--> `Paper avatar ciphertext and locomotion relay`  [INFERRED]
  docs/modrinth.md → celerant-paper/README.md

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Material 15 ILM Channel Encoding** — docs_examples_sendagaya_shino_sendagaya_toon_light_15_genshin_ilm_channel_packing, docs_examples_sendagaya_shino_sendagaya_toon_light_15_red_specular_intensity_channel, docs_examples_sendagaya_shino_sendagaya_toon_light_15_green_shadow_threshold_channel, docs_examples_sendagaya_shino_sendagaya_toon_light_15_blue_highlight_threshold_channel, docs_examples_sendagaya_shino_sendagaya_toon_light_15_alpha_ramp_selector_channel [EXTRACTED 1.00]
- **ILM Atlas UV Islands** — docs_examples_sendagaya_shino_sendagaya_toon_light_9_large_rectangular_garment_islands, docs_examples_sendagaya_shino_sendagaya_toon_light_9_central_upper_crown_shapes, docs_examples_sendagaya_shino_sendagaya_toon_light_9_bilaterally_symmetric_lower_shapes, docs_examples_sendagaya_shino_sendagaya_toon_light_9_small_repeated_detail_strips, docs_examples_sendagaya_shino_sendagaya_toon_light_9_bottom_center_dome_island [EXTRACTED 1.00]
- **GitHub Social Preview Presentation** — docs_images_github_social_preview_github_social_preview_banner, docs_images_github_social_preview_celerant, docs_images_github_social_preview_vrm_character_avatar [EXTRACTED 1.00]
- **Hardened Multiplayer Flow** — docs_superpowers_plans_2026_08_27_multiplayer_hardened_paper_plugin_relay, docs_superpowers_plans_2026_08_27_multiplayer_hardened_plugin_channels, docs_superpowers_plans_2026_08_27_multiplayer_hardened_avatar_envelope_aes_gcm, docs_superpowers_plans_2026_08_27_multiplayer_hardened_encrypted_avatar_cache, docs_superpowers_specs_2026_08_27_vrm_avatar_protection_research_celerant_hardened_recipe [EXTRACTED 1.00]
- **Minecraft Testing Strategies (JUnit, MockBukkit, NeoForge and Fabric GameTests)** — _agents_skills_minecraft_testing_skill_junit_pure_unit_tests, _agents_skills_minecraft_testing_skill_mockbukkit_testing, _agents_skills_minecraft_testing_skill_neoforge_gametests_current, _agents_skills_minecraft_testing_skill_fabric_gametests_current [EXTRACTED 1.00]
- **Untangle Loader Deduplication** — docs_untangle_decision_log_loader_duplication, docs_untangle_decision_log_common_config_unification, docs_untangle_decision_log_common_mixins_bootstrap, docs_untangle_decision_log_payload_list_unification [EXTRACTED 1.00]
- **One-change-at-a-time tuning and verification pattern** — agents_skills_minecraft_server_admin_skill_performance_tuning_playbook, agents_skills_minecraft_server_admin_references_deployment_checklists_performance_investigation, agents_skills_minecraft_essentials_ops_skill_safe_config_rollout, agents_skills_minecraft_imagegen_references_prompt_patterns_revision_loop_one_variable [INFERRED 0.65]
- **Minecraft version format gating (resource pack, worldgen, legacy JSON)** — agents_skills_minecraft_resource_pack_skill_pack_metadata_format_versions, agents_skills_minecraft_resource_pack_references_conditional_assets_26_3_model_shader_migration, agents_skills_minecraft_world_generation_skill_version_boundary_26x_vs_1_21, agents_skills_minecraft_world_generation_references_legacy_1_21_worldgen_json_legacy_minecraft_1_21_5_worldgen_json [INFERRED 0.75]
- **Architectury Multiloader Architecture** — _agents_skills_minecraft_multiloader_skill_expectplatform_abstraction, _agents_skills_minecraft_multiloader_skill_shared_common_code, _agents_skills_minecraft_multiloader_skill_multiloader_project_layout, _agents_skills_minecraft_multiloader_skill_fabric_and_neoforge_entrypoints, _agents_skills_minecraft_multiloader_references_architectury_reference_shared_code_boundaries [INFERRED 0.85]
- **Datapack Execution Stack (pack metadata, load/tick tags, storage, execute/selectors/scoreboards)** — _agents_skills_minecraft_datapack_skill_pack_mcmeta_metadata, _agents_skills_minecraft_datapack_skill_function_tags_load_tick, _agents_skills_minecraft_datapack_skill_storage_nbt_state, _agents_skills_minecraft_commands_scripting_references_command_reference_execute_command, _agents_skills_minecraft_commands_scripting_references_command_reference_target_selectors, _agents_skills_minecraft_commands_scripting_references_command_reference_scoreboards [INFERRED 0.85]
- **Sendagaya Face Shadow System** — docs_examples_sendagaya_shino_sendagaya_toon_face_shadow_sendagaya_shino_toon_face_shadow_texture, docs_examples_sendagaya_shino_sendagaya_toon_face_shadow_alpha_only_force_lit_encoding, docs_examples_sendagaya_shino_sendagaya_toon_face_shadow_eye_force_lit_regions, docs_examples_sendagaya_shino_sendagaya_toon_face_shadow_directional_face_shadow_pairing [INFERRED 0.85]
- **Material 10 Cloth ILM UV Layout** — docs_examples_sendagaya_shino_sendagaya_toon_light_10_material_10, docs_examples_sendagaya_shino_sendagaya_toon_light_10_ilm_light_map, docs_examples_sendagaya_shino_sendagaya_toon_light_10_cloth_garment_uv_islands, docs_examples_sendagaya_shino_sendagaya_toon_light_10_bright_green_uncovered_texels, docs_examples_sendagaya_shino_sendagaya_toon_light_10_cloth_ilm_channel_encoding [INFERRED 0.85]
- **Material 11 UV Layout** — docs_examples_sendagaya_shino_sendagaya_toon_light_11_material_11, docs_examples_sendagaya_shino_sendagaya_toon_light_11_uv_islands, docs_examples_sendagaya_shino_sendagaya_toon_light_11_pink_fill_encoding [INFERRED 0.85]
- **Material 16 ILM Lighting** — docs_examples_sendagaya_shino_sendagaya_toon_light_16_sendagaya_shino_toon_light_map_16, docs_examples_sendagaya_shino_sendagaya_toon_light_16_material_16_ilm_light_map, docs_examples_sendagaya_shino_sendagaya_toon_light_16_per_material_vrm_toon_ilm_light_map, docs_examples_sendagaya_shino_sendagaya_toon_light_16_teal_field_with_two_vertical_bands [INFERRED 0.85]
- **Per-Material VRM Toon ILM Atlas for Sendagaya Shino Material 2** — docs_examples_sendagaya_shino_sendagaya_toon_light_2_sendagaya_shino_toon_light_map_material_2, docs_examples_sendagaya_shino_sendagaya_toon_light_2_vrm_toon_ilm_light_map, docs_examples_sendagaya_shino_sendagaya_toon_light_2_material_2, docs_examples_sendagaya_shino_sendagaya_toon_light_2_uv_atlas_layout [INFERRED 0.85]
- **Material 6 ILM Encoding** — docs_examples_sendagaya_shino_sendagaya_toon_light_6_sendagaya_shino_toon_light_map_material_6, docs_examples_sendagaya_shino_sendagaya_toon_light_6_paired_oval_uv_islands, docs_examples_sendagaya_shino_sendagaya_toon_light_6_green_channel_dominance, docs_examples_sendagaya_shino_sendagaya_toon_light_6_specular_highlight_spots [INFERRED 0.85]
- **Hair Toon Ramp Material Shading** — docs_examples_sendagaya_shino_sendagaya_toon_ramp_hair_hair_toon_ramp_texture, docs_examples_sendagaya_shino_sendagaya_toon_ramp_hair_hair_toon_ramp, docs_examples_sendagaya_shino_sendagaya_toon_ramp_hair_light_to_shadow_gradient, docs_examples_sendagaya_shino_sendagaya_toon_ramp_hair_hair_material_shading [INFERRED 0.85]
- **Loader Networking Patterns (Fabric payloads, NeoForge payloads, Forge SimpleChannel)** — _agents_skills_minecraft_modding_references_fabric_api_networking_serverplaynetworking, _agents_skills_minecraft_modding_references_neoforge_api_neoforge_network_payloads, _agents_skills_minecraft_modding_references_forge_1_20_1_api_forge_networking_simplechannel [INFERRED 0.85]
- **Locomotion L3 Stack Flow** — docs_superpowers_plans_2026_08_27_loco_ui_i18n_locoparams, docs_superpowers_plans_2026_08_27_loco_ui_i18n_loco_layer_mixer, docs_superpowers_plans_2026_08_27_loco_ui_i18n_vrm_locomotion_facade, docs_superpowers_specs_2026_08_27_multiplayer_vrm_loco_design_loco_stack_l3, docs_superpowers_specs_2026_08_27_multiplayer_vrm_loco_design_vrchat_param_sync [INFERRED 0.85]
- **Metal MatCap Sphere Lookup** — docs_examples_sendagaya_shino_sendagaya_toon_matcap_metal_metal_matcap_texture, docs_examples_sendagaya_shino_sendagaya_toon_matcap_metal_metal_matcap, docs_examples_sendagaya_shino_sendagaya_toon_matcap_metal_radial_gradient, docs_examples_sendagaya_shino_sendagaya_toon_matcap_metal_metallic_material_response [INFERRED 0.85]
- **Paper Plugin Runtime Stack (descriptors, lifecycle commands, schedulers, PDC, Adventure)** — _agents_skills_minecraft_plugin_dev_skill_paper_plugin_yml_descriptor, _agents_skills_minecraft_plugin_dev_references_paper_plugin_commands_brigadier_lifecycle_registration, _agents_skills_minecraft_plugin_dev_references_runtime_patterns_folia_schedulers, _agents_skills_minecraft_plugin_dev_references_runtime_patterns_pdc_patterns, _agents_skills_minecraft_plugin_dev_references_runtime_patterns_adventure_minimessage_patterns [INFERRED 0.85]
- **Per-Material VRM Toon Light Map** — docs_examples_sendagaya_shino_sendagaya_toon_light_1_sendagaya_toon_light_1, docs_examples_sendagaya_shino_sendagaya_toon_light_1_vrm_toon_ilm_light_map, docs_examples_sendagaya_shino_sendagaya_toon_light_1_material_1, docs_examples_sendagaya_shino_sendagaya_toon_light_1_twin_oval_uv_islands [INFERRED 0.85]
- **Release Verification Flow (tag convention, verifyReleaseVersion, changelog, release script)** — _agents_skills_minecraft_ci_release_skill_version_tag_convention, _agents_skills_minecraft_ci_release_skill_tagged_github_release_workflow, _agents_skills_minecraft_ci_release_skill_tag_release_script, _agents_skills_minecraft_ci_release_references_publishing_gradle_release_version_changelog_gradle [INFERRED 0.85]
- **Rollback and verify-before-proceed pattern across server, EssentialsX and WorldEdit operations** — agents_skills_minecraft_server_admin_skill_plugin_operations_and_rollback, agents_skills_minecraft_server_admin_skill_backup_and_recovery, agents_skills_minecraft_essentials_ops_skill_safe_config_rollout, agents_skills_minecraft_worldedit_ops_skill_undo_history_safety, agents_skills_minecraft_worldedit_ops_references_safety_checklists_destructive_edit_preflight [INFERRED 0.85]
- **Sendagaya Shino Material 0 Light Map Encoding** — docs_examples_sendagaya_shino_sendagaya_toon_light_0_sendagaya_shino_toon_light_map_material_0, docs_examples_sendagaya_shino_sendagaya_toon_light_0_vrm_toon_ilm_light_map, docs_examples_sendagaya_shino_sendagaya_toon_light_0_g_channel_lighting_map, docs_examples_sendagaya_shino_sendagaya_toon_light_0_material_0_uv_islands [INFERRED 0.85]
- **Sendagaya Shino Material 13 Light Map Encoding** — docs_examples_sendagaya_shino_sendagaya_toon_light_13_sendagaya_shino_toon_light_map_material_13, docs_examples_sendagaya_shino_sendagaya_toon_light_13_vrm_toon_ilm_light_map, docs_examples_sendagaya_shino_sendagaya_toon_light_13_magenta_pink_channel_fill, docs_examples_sendagaya_shino_sendagaya_toon_light_13_material_13_uv_islands, docs_examples_sendagaya_shino_sendagaya_toon_light_13_metallic_material [INFERRED 0.85]
- **Sendagaya Shino Material 4 Skin Light Map Encoding** — docs_examples_sendagaya_shino_sendagaya_toon_light_4_sendagaya_shino_toon_light_map_material_4, docs_examples_sendagaya_shino_sendagaya_toon_light_4_vrm_toon_ilm_light_map, docs_examples_sendagaya_shino_sendagaya_toon_light_4_g_channel_shadow_threshold_map, docs_examples_sendagaya_shino_sendagaya_toon_light_4_material_4_uv_islands, docs_examples_sendagaya_shino_sendagaya_toon_light_4_skin_light_parameters [INFERRED 0.85]
- **Sendagaya Material 5 ILM Light Map Pattern** — docs_examples_sendagaya_shino_sendagaya_toon_light_5_material_5_toon_light_map, docs_examples_sendagaya_shino_sendagaya_toon_light_5_paired_oval_uv_islands, docs_examples_sendagaya_shino_sendagaya_toon_light_5_green_dominant_light_gradient [INFERRED 0.85]
- **Sendagaya Material 8 Eye ILM Encoding** — docs_examples_sendagaya_shino_sendagaya_toon_light_8_sendagaya_shino_toon_light_map_material_8_image, docs_examples_sendagaya_shino_sendagaya_toon_light_8_eye_material_category, docs_examples_sendagaya_shino_sendagaya_toon_light_8_uniform_green_channel_255, docs_examples_sendagaya_shino_sendagaya_toon_light_8_alpha_ramp_selector_0_30, docs_examples_sendagaya_shino_sendagaya_toon_light_8_ilm_rb_specular_highlight_encoding [INFERRED 0.85]
- **Sendagaya Shino Material 14 ILM Light Map Layout** — docs_examples_sendagaya_shino_sendagaya_toon_light_14_sendagaya_shino_toon_light_map_14, docs_examples_sendagaya_shino_sendagaya_toon_light_14_vrm_toon_ilm_light_map, docs_examples_sendagaya_shino_sendagaya_toon_light_14_single_uv_island_mesh_region [INFERRED 0.85]
- **Sendagaya Shino Material 3 ILM Texture Composition** — docs_examples_sendagaya_shino_sendagaya_toon_light_3_material_3_ilm_light_map, docs_examples_sendagaya_shino_sendagaya_toon_light_3_green_channel_dominance, docs_examples_sendagaya_shino_sendagaya_toon_light_3_hair_fringe_uv_panels, docs_examples_sendagaya_shino_sendagaya_toon_light_3_lower_rectangular_uv_island [INFERRED 0.85]
- **Mirrored Face Shading** — docs_examples_sendagaya_shino_sendagaya_toon_face_face_sdf_encoding, docs_examples_sendagaya_shino_sendagaya_toon_face_bilateral_color_gradient, docs_examples_sendagaya_shino_sendagaya_toon_face_magenta_cyan_cheek_regions, docs_examples_sendagaya_shino_sendagaya_toon_face_central_face_uv_island [INFERRED 0.85]
- **Sendagaya Shino Toon Ramp Structure** — docs_examples_sendagaya_shino_sendagaya_toon_ramp_flat_shadow_band, docs_examples_sendagaya_shino_sendagaya_toon_ramp_highlight_gradient_to_white, docs_examples_sendagaya_shino_sendagaya_toon_ramp_cool_lavender_shadow_tints, docs_examples_sendagaya_shino_sendagaya_toon_ramp_ten_duplicated_ramp_rows [INFERRED 0.85]
- **Shared avatar Paper relay flow** — celerant_paper_avatar_relay, celerant_paper_no_plaintext_vrm, docs_readme_multiplayer_relay_scope, docs_modrinth_paper_relay_installation, api_readme_locoparams [INFERRED 0.85]
- **Toon sidecar derivation pipeline** — readme_vrm_toon_assets_script, readme_toon_sidecar_v2, readme_check_vrm_corpus_script, docs_examples_sendagaya_shino_generate_wrapper, docs_examples_sendagaya_shino_shared_derivation_script, docs_examples_sendagaya_shino_procedural_face_sdf, changelog_automatic_sidecar_derivation [INFERRED 0.85]
- **ToonShader visual evaluation flow** — agents_capture_protocol, agents_face_sdf_gate, agents_material_aware_ramps_gate, agents_smooth_normals_gate, agents_outlines_gate, agents_rim_and_specular_gate, agents_colour_and_compositing_gate, readme_shaderpack_matrix_testing [INFERRED 0.85]
- **Face UV Layout of Material 7 Light Map** — docs_examples_sendagaya_shino_sendagaya_toon_light_7_face_uv_island, docs_examples_sendagaya_shino_sendagaya_toon_light_7_eye_regions, docs_examples_sendagaya_shino_sendagaya_toon_light_7_mouth_slit [INFERRED 0.95]

## Communities (205 total, 79 thin omitted)

### Community 1 - "Toon Assets Python Tooling"
Cohesion: 0.08
Nodes (39): report_face(), report_light_maps(), report_ramp(), sample(), build(), check(), main(), accessor() (+31 more)

### Community 2 - "VRM Rig and Mixins"
Cohesion: 0.07
Nodes (3): Bone, VrmRig, VrmSelfCheckTest

### Community 5 - "VrmRuntime"
Cohesion: 0.09
Nodes (4): MorphBinding, ParsedModel, VrmExpression, VrmRuntime

### Community 6 - "Worldgen Validation Scripts"
Cohesion: 0.07
Nodes (55): args, collectBlockstateModels(), collectNestedFeatureRefs(), collectRecursiveProperty(), collectSounds(), collectTagEntries(), evaluateFilter(), flags (+47 more)

### Community 7 - "de.javagl.jgltf.model.NodeModel"
Cohesion: 0.13
Nodes (4): BoneClothGraph, BoundCollider, ColliderWorlds, Entry

### Community 8 - "Paper Plugin API Patterns"
Cohesion: 0.06
Nodes (39): Brigadier Command Registration via LifecycleEvents.COMMANDS, Dual plugin.yml + paper-plugin.yml Descriptor Compatibility, Paper-Only Plugins and Commands Reference, Adventure Component, MiniMessage, Title and ActionBar Patterns, BukkitScheduler Sync/Async Patterns (never block main thread), BukkitRunnable Task-Local Cancellation, Folia Schedulers by Ownership (player/region/global/async), Paper-Specific Runtime APIs (async chunks, item meta, profiles, soft-dependencies) (+31 more)

### Community 9 - "js-yaml Minified Copy A"
Cohesion: 0.07
Nodes (23): constructor(), de(), dt(), $e(), fe(), Fr(), ge(), he() (+15 more)

### Community 10 - "js-yaml Minified Copy B"
Cohesion: 0.07
Nodes (23): constructor(), de(), dt(), $e(), fe(), Fr(), ge(), he() (+15 more)

### Community 11 - "Worldgen JSON Validation"
Cohesion: 0.08
Nodes (31): check_json(), check_json_once(), CONFIGURED_FEATURES, DIMENSION_TYPES, fail(), INVALID_JSON_FILES, jq(), json_query_raw() (+23 more)

### Community 12 - "Minecraft Commands Reference"
Cohesion: 0.06
Nodes (35): Bossbar and Team Commands, Minecraft Command Reference (version-scoped families), execute Command Chain (context modifiers, conditions, store), 26.3 execute if/unless slots and items Conditions, Item and Inventory Commands (give/clear/item replace/modify, components), NBT Path Syntax for Entity, Block and Storage Data, Schedule, Attribute, Effect, Particle and Sound Commands, Scoreboards: Objectives, Displays, Player Scores and Operations (+27 more)

### Community 15 - "CI Build Workflow"
Cohesion: 0.07
Nodes (42): runs-on, steps, timeout-minutes, GH_TOKEN, needs, runs-on, steps, timeout-minutes (+34 more)

### Community 17 - "Minified JS Bundle A"
Cohesion: 0.15
Nodes (32): an(), bn(), cn(), dn(), En(), F(), fn(), G() (+24 more)

### Community 18 - "Minified JS Bundle B"
Cohesion: 0.15
Nodes (32): an(), bn(), cn(), dn(), En(), F(), fn(), G() (+24 more)

### Community 20 - "Radial Menu Actions"
Cohesion: 0.12
Nodes (3): RadialMenuActions, Slice, RadialMenuScreen

### Community 21 - "5. Adoption plan"
Cohesion: 0.05
Nodes (35): Facts the new report is built on, Ranked plan (short form), Research run 2026-12-15 10:58 — VRM + Iris toon performance, Verification status, 0. What this document establishes, 1. How a frame is built, 2. The asset, measured, 3.1 CPU, animated local avatar (+27 more)

### Community 23 - "BlueprintEngine"
Cohesion: 0.20
Nodes (5): Blueprint, Rule, Trigger, BlueprintStore, BlueprintEngineTest

### Community 24 - "Remote Cache Management"
Cohesion: 0.16
Nodes (4): Incoming, RemoteAvatarManager, RemoteSlot, EncryptedAvatarCache

### Community 25 - "ToonStyle"
Cohesion: 0.23
Nodes (5): ToonStyle, ENDFIELD, GENSHIN, ZENLESS_ZONE_ZERO, ToonStyleProfileTest

### Community 26 - "net.minecraft.network.protocol.common.custom.CustomPacketPayload"
Cohesion: 0.35
Nodes (6): AvatarChunkPayload, AvatarKeyPayload, AvatarMetaPayload, HelloPayload, LocoPayload, PayloadRegistration

### Community 27 - "steps"
Cohesion: 0.42
Nodes (11): steps, steps, steps, steps, id, if, name, run (+3 more)

### Community 28 - "Hardened Avatar Upload"
Cohesion: 0.21
Nodes (3): AvatarEnvelope, AvatarKeys, SecureRoundTripTest

### Community 29 - "CelerantApiImpl"
Cohesion: 0.12
Nodes (8): AvatarLifecycleListener, Event, AVATAR_DISABLED, AVATAR_ENABLED, LOADED, UNLOADED, CelerantApi, CelerantApiImpl

### Community 30 - "Implementation run 2026-12-15 11:20 — P0/P1/P4"
Cohesion: 0.25
Nodes (7): Final follow-up (2026-12-15) - optional half-res rim + 3-pack sign-off, Handoff machine (2026-12-15) - P3-P10 landed, Handoff machine (2026-12-15, Windows 11) - P2b landed, Implementation run 2026-12-15 11:20 — P0/P1/P4, Not done, Result (same model, derived), Validation

### Community 31 - "VrmRuntime"
Cohesion: 0.22
Nodes (7): OverrideMode, BLEND, BLOCK, NONE, RawBinding, RawExpression, RawExpressions

### Community 33 - "Publishing Gradle Patterns"
Cohesion: 0.12
Nodes (16): Optional Combined Publish Task (publishSelectedDestinations only when both publishers configured), CurseForge Publishing with CurseForgeGradle 1.3.33 (TaskPublishCurseForge, explicit metadata must match JAR), Modrinth Publishing with Minotaur 2.10.0 (upload jar on 26.x, loader classifier, dependsOn verifyReleaseVersion), Gradle Publishing Reference, Release Version and Changelog Gradle (version=modVersion+mcVersion, changelogFor heading check, verifyReleaseVersion task), Branch Protection and Required Checks (observed Build/Test check names), CHANGELOG.md Convention (## [version] heading extracted by mod_version, fails if missing), Core CI Workflow NeoForge+Fabric (matrix build, Java 25 for 26.x / Java 21 legacy, exact check names for branch protection) (+8 more)

### Community 35 - "org.spongepowered.asm.mixin.Mixin"
Cohesion: 0.24
Nodes (4): AvatarRendererAccessor, AvatarRendererMixin, InputConstantsGameTestMixin, TinyFdGameTestMixin

### Community 36 - "Test Layout Validation"
Cohesion: 0.18
Nodes (17): append_legacy_neoforge_implicit_templates(), extract_class_name(), extract_fqcn(), extract_package_name(), FABRIC_GAMETEST_CLASSES, fail(), GAME_TEST_FILES, GAME_TEST_TEMPLATES (+9 more)

### Community 37 - "docs/README.md player guide"
Cohesion: 0.23
Nodes (10): LocoParams remote-player locomotion snapshot, Paper avatar ciphertext and locomotion relay, Client-side avatar replacement with optional relay, celerant-paper/README.md Paper plugin, docs/images/README.md example images, Try a CC0 sample avatar Vita guide, docs/README.md player guide, Multiplayer sharing requires Paper relay (+2 more)

### Community 38 - "BlueprintEngine"
Cohesion: 0.15
Nodes (5): Action, ActionExecutor, ActiveRule, BlueprintEngine, Blueprints

### Community 39 - "Minified JS Bundle C"
Cohesion: 0.17
Nodes (17): bt(), ct(), gt(), It(), k(), lt(), Rt(), St() (+9 more)

### Community 40 - "Minified JS Bundle D"
Cohesion: 0.17
Nodes (17): bt(), ct(), gt(), It(), k(), lt(), Rt(), St() (+9 more)

### Community 41 - "Radial Menu Document Concepts"
Cohesion: 0.12
Nodes (14): LangParityTest en_us/ko_kr Key Parity, OneConfig Motion and Multiplayer Sections, RadialMenuScreen (VRChat-like Radial), AvatarEnvelope AES-GCM, EncryptedAvatarCache, VertexObfuscator, SpringBoneCollider, XpbdSolver Stretch and Bend (+6 more)

### Community 42 - "Minified JS Bundle E"
Cohesion: 0.17
Nodes (15): b(), di(), fi(), Ft(), hi(), Ht(), mn(), Mt() (+7 more)

### Community 43 - "Minified JS Bundle F"
Cohesion: 0.17
Nodes (15): b(), di(), fi(), Ft(), hi(), Ht(), mn(), Mt() (+7 more)

### Community 44 - "Resource Pack Assets"
Cohesion: 0.18
Nodes (14): 26.3 Model and Shader Migration, Bitmap Font Providers and Private-Use Icons, Conditional Resource-Pack Assets, Current custom_model_data String Selector (1.21.4+), Legacy Overrides Numeric Predicate (1.21.3 and earlier), Sound Event Namespaces and Event Aliases, Block Models and Custom Elements, Blockstate Variants and Multipart Definitions (+6 more)

### Community 45 - "Server Admin Checklists"
Cohesion: 0.16
Nodes (13): Backup and Recovery Drill Checklist, Minecraft Server Admin Checklists, New Server Bring-Up Checklist, Performance Investigation Checklist, Proxy Change Window Checklist, Security Hardening Quick Pass, Backup Policy and Recovery Drill (RPO/RTO), Deployment Decision Matrix (Paper, Purpur, Folia, Velocity, Fabric/NeoForge) (+5 more)

### Community 47 - ".resolveRenderViews"
Cohesion: 0.15
Nodes (8): FirstPersonAnchor, RawFirstPerson, RenderViews, ViewType, AUTO, BOTH, FIRST_PERSON_ONLY, THIRD_PERSON_ONLY

### Community 48 - "Minified JS Bundle G"
Cohesion: 0.20
Nodes (14): Br(), Gr(), Hr(), Ir(), Jr(), Kr(), Lr(), qr() (+6 more)

### Community 49 - "Minified JS Bundle H"
Cohesion: 0.20
Nodes (14): Br(), Gr(), Hr(), Ir(), Jr(), Kr(), Lr(), qr() (+6 more)

### Community 50 - "Toon Sidecar Derivation Docs"
Cohesion: 0.20
Nodes (9): Celerant VRM avatar mod product, README.md Celerant VRM for Minecraft, Fabric client GameTest under llvmpipe, Humanoid rig retargeting, Local VRM avatar mode, Model compatibility limits, MTOON_OVERLAY_REQUEST opt-in gate, VRM spring bone simulation (+1 more)

### Community 51 - "VrmLocomotion"
Cohesion: 0.10
Nodes (7): LocoParams, RemoteLocoApplicator, LocoClipCatalog, Weights, LocoLayerMixer, LocoParamExtractor, LocoLayerMixerTest

### Community 52 - "EssentialsX Ops Checklists"
Cohesion: 0.23
Nodes (12): EssentialsX Config Change Smoke Test, EssentialsX Economy Rollout Checklist, EssentialsX Permissions and Rollout Checklists, EssentialsX Moderation Rollout Checklist, EssentialsX Permissions Review Checklist, Kits, Warps, Homes, Nicknames and Spawn, Minecraft EssentialsX Operations Skill, Moderation Workflows (Mute, Jail, Tempban, BanIP) (+4 more)

### Community 53 - "Worldgen JSON Formats"
Cohesion: 0.22
Nodes (12): 1.21.5 Biome and Feature Chain (Configured/Placed Features), 1.21 Dimension and Dimension Type JSON, Legacy Jigsaw Structures, Template Pools and Structure Sets, Legacy Minecraft 1.21.5 Worldgen JSON, Legacy NeoForge Biome Modifier (add_features vs remove_features), 26.3 Simple Block Feature Pattern, Worldgen Data Layout and Reference Graph (Leaves Upward), Worldgen Delivery Path Selection (Datapack, Mod+Datagen, Biome Modifier) (+4 more)

### Community 54 - "with"
Cohesion: 0.33
Nodes (6): with, distribution, if-no-files-found, java-version, name, path

### Community 57 - "MotionStudio"
Cohesion: 0.16
Nodes (3): MotionLibrary, MotionStudio, MotionClipTest

### Community 58 - "GitHub SEO Planning"
Cohesion: 0.23
Nodes (11): A3 GitHub About description and topics, GITHUB-ACTION-PLAN.md SEO action plan, GitHub SEO action execution on 2026-12-05, A1 loader-specific quickstart next to Download, A2 release notes structure, A8 repeated GitHub search measurement at weeks 2 and 4, A5 1280x640 social preview card, ArmorStand direct VRM competitor (+3 more)

### Community 59 - "Issue Template Forms"
Cohesion: 0.15
Nodes (12): description, label, options, value, body, attributes, id, type (+4 more)

### Community 60 - "Fabric API Patterns"
Cohesion: 0.17
Nodes (11): Fabric Block and Item Registration (RegistryKey/Identifier, ItemGroupEvents), Fabric Commands (CommandRegistrationCallback, GAMEMASTERS_CHECK permission), Fabric Custom Screen/GUI (identical slot order, quickMove ranges, canUse distance check), Fabric API Patterns (1.21.11), Fabric Events (ServerTickEvents, ServerLifecycleEvents, UseBlock/Attack/UseItem callbacks), fabric.mod.json (entrypoints, mixins, depends), Fabric Loom gradle.properties (Yarn mappings, loom.officialMojangMappings for shared projects), Fabric Mod Entrypoints (ModInitializer, ClientModInitializer) (+3 more)

### Community 61 - "Data Generation Patterns"
Cohesion: 0.17
Nodes (9): Data Generation (GatherDataEvent.Client/Server, createProvider, runClientData), Fabric Quick Patterns (ModInitializer, ResourceKey before construction in 26.x), Forge 1.20.1 Quick Patterns (FMLJavaModLoadingContext, RegistryObject), JSON Asset Templates (blockstate, models, item definition, loot table, recipe, language, tags), Minecraft Modding Skill, NeoForge Quick Patterns (26.x @Mod, DeferredRegister.Blocks), Platform and Version Matrix (NeoForge 26.x/Java 25, Forge 1.20.1/Java 17, Fabric 26.x, Architectury), Registries by Loader Mappings (BuiltInRegistries vs Registries) (+1 more)

### Community 62 - "Minified JS Bundle I"
Cohesion: 0.19
Nodes (13): ai(), bi(), ci(), gi(), ii(), li(), oi(), q() (+5 more)

### Community 63 - "Minecraft Image Asset Recipes"
Cohesion: 0.21
Nodes (10): Minecraft Image Asset Recipes, pack.png Icon Recipe, Release Banner Recipe (Copy-Safe Negative Space), Server Banner/Header and UI Mockup Recipes, Texture Concept Recipe, Image Generation Default Execution Workflow, Minecraft Image Generation Skill, Pack Icon Guidance (Tiny-Size Readability) (+2 more)

### Community 64 - "Minified JS Bundle J"
Cohesion: 0.19
Nodes (13): ai(), bi(), ci(), gi(), ii(), li(), oi(), q() (+5 more)

### Community 65 - "Resource Pack Validation"
Cohesion: 0.55
Nodes (11): check_json(), check_pack_metadata(), fail(), jq(), pass(), resolve_model(), resolve_sound(), resolve_texture() (+3 more)

### Community 66 - "WorldEdit Safety Checklists"
Cohesion: 0.21
Nodes (10): WorldEdit Destructive Edit Preflight Checklist, WorldEdit Large Paste Workflow Checklist, WorldEdit Post-Edit Verification Checklist, WorldEdit Safety Checklists, WorldEdit Brushes and Terraforming, WorldEdit Clipboard and Schematic Workflows, WorldEdit Core Selection Workflow, Minecraft WorldEdit Operations Skill (+2 more)

### Community 67 - "fetch-mcgltf.sh"
Cohesion: 0.83
Nodes (3): jar_present(), fetch-mcgltf.sh script, write_env()

### Community 68 - "jobs"
Cohesion: 0.17
Nodes (11): jobs, paper, name, needs, runs-on, timeout-minutes, permissions, contents (+3 more)

### Community 70 - "Multiloader Registration Patterns"
Cohesion: 0.18
Nodes (9): Forge DeferredRegister (ForgeRegistries, RegistryObject), NeoForge DeferredRegister (createBlocks/createItems, DeferredBlock/DeferredItem), Architectury Framework (architectury-loom, architectury-api, common/fabric/neoforge subprojects), @ExpectPlatform Abstraction (common contract, platform implementations), Fabric and NeoForge Multiloader Entrypoints (MyModFabric, MyModNeoForge calling MyMod.init), Minecraft Multiloader Skill (Architectury), Multiloader Project Layout (common/, fabric/, neoforge/ source sets), Shared Common Code (Architectury DeferredRegister, ResourceKey + Item.Properties#setId, MyMod.init) (+1 more)

### Community 71 - "Architectury Layout Reference"
Cohesion: 0.18
Nodes (9): Architectury Version and Layout Reference, Multiloader Release Checklist (build both jars, smoke test both clients, inspect actual jar names), Sanity Check Workflow (check-version-sanity.sh static preflight only), Architectury Version Alignment Rules (1.21.x patch suffix vs 26.x API 22 loom-no-remap), Architectury 1.21.11 Template Notes, Legacy 1.21.11 Version Pins (property names and family constraints, not a pin matrix), Legacy Metadata Anchors (fabric.mod.json ranges, neoforge.mods.toml matching 1.21.11), Legacy Shared and Loader-Specific Code Boundaries (@ExpectPlatform, mixin placement) (+1 more)

### Community 72 - "Datapack Validation Scripts"
Cohesion: 0.53
Nodes (10): check_function_tag(), check_json(), check_pack_metadata(), fail(), jq(), pass(), resolve_function_ref(), validate-datapack.sh script (+2 more)

### Community 73 - "Plugin Layout Validation"
Cohesion: 0.44
Nodes (10): extract_yaml_key(), fail(), pass(), validate-plugin-layout.sh script, trim(), validate_api_version(), validate_yaml_descriptor(), warn() (+2 more)

### Community 74 - "Community and Contributing Docs"
Cohesion: 0.16
Nodes (5): CurseForge publishing project 1860473, Modrinth publishing with publishModrinth, Removed sample avatars Sakurada Fumiriya and Darkness Shibu, A6 support link contribution guide PR template conduct security files, Community health checklist 42 percent finding

### Community 75 - "NeoForge Modding Patterns"
Cohesion: 0.20
Nodes (7): Commands NeoForge 1.21.11 (RegisterCommandsEvent on game bus, permission checks), Common Minecraft Modding Patterns, Directional Block (DirectionalBlock codec, FACING, getStateForPlacement), Entity Types NeoForge 26.x (DeferredRegister.Entities, registerEntityType), Recipes 26.x JSON (crafting_shaped/shapeless/smelting, Recipe contract + serializer + type registration), Simple Full-Cube Block Asset Set, Slab and Stairs Blocks (registerBlock, inherited models)

### Community 76 - "AGENTS Visual Gates"
Cohesion: 0.23
Nodes (3): AGENTS.md agent guidelines, Jingburger VRM known failing baseline, ShaderPack matrix testing

### Community 79 - "Sendagaya Example Tooling"
Cohesion: 0.27
Nodes (10): Corpus derivation check with check_vrm_corpus.py, generate_toon_assets.py example wrapper, Sendagaya Shino CC0 VRoid sample model, Procedural face SDF with no third-party textures, Sendagaya Shino ToonShader example assets README, Shared scripts/vrm_toon_assets.py derivation, verify_toon_assets.py sidecar checker, Capture provenance BSL 10.1.9 MCglTF 2.4.0 2026-12-09 (+2 more)

### Community 80 - "CI Secret Environment"
Cohesion: 0.24
Nodes (10): CURSEFORGE_API_TOKEN, CURSEFORGE_PROJECT_ID, MODRINTH_ACCESS_TOKEN, env, needs, runs-on, timeout-minutes, fabric (+2 more)

### Community 81 - "NeoForge Item Patterns"
Cohesion: 0.22
Nodes (9): Armor Set NeoForge 26.x (ArmorMaterial not a registry entry, equipment asset key, humanoidArmor), Tool Item NeoForge 26.x (ToolMaterial, Item.Properties sword delegate), Fabric Block Entity Persistence (ReadView/WriteView, FabricBlockEntityTypeBuilder), NeoForge API Patterns (1.21.11), NeoForge Biome Modifier (neoforge:add_spawns JSON), NeoForge Block Entity (ValueOutput/ValueInput saveAdditional/loadAdditional), NeoForge Capabilities (RegisterCapabilitiesEvent, null when absent, not Forge LazyOptional), NeoForge Entry Point (injected IEventBus, DeferredRegister.register, addListener) (+1 more)

### Community 82 - "Forge Data Generation"
Cohesion: 0.22
Nodes (6): Data Generation NeoForge (GatherDataEvent.Client/Server, ModelProvider, RecipeProvider.Runner, createProvider), Forge 1.20.1 API Patterns, Forge Data Generation (runData, GatherDataEvent on mod bus, ExistingFileHelper, provider constructors), Forge Entry Point and Event Buses (FMLJavaModLoadingContext, MinecraftForge.EVENT_BUS), Forge 1.20.1 Project Detection (ForgeGradle 6, 47.4.x, Java 17, mods.toml), NeoForge Event Buses and Datagen (mod bus vs NeoForge.EVENT_BUS, @EventBusSubscriber Dist.CLIENT, GatherDataEvent.Client/Server)

### Community 84 - "neoforge"
Cohesion: 0.50
Nodes (4): neoforge, needs, runs-on, timeout-minutes

### Community 86 - "Changelog Migration Notes"
Cohesion: 0.19
Nodes (11): 1.3.0 Minecraft 26.3 migration, Automatic Toon sidecar derivation on load, celerant-api public module, 2026-08-25 cross-pack validation pass, Fabric and NeoForge multiloader layout, OneConfig VRM control center, ICelerantPlatformHelper ServiceLoader bridge, Toon style numeric baseline restore fix (+3 more)

### Community 89 - "Sendagaya Cloth ILM Map"
Cohesion: 0.31
Nodes (9): Bright Green Uncovered Texel Fill, Central V-Shaped UV Island, Cloth Garment UV Islands, Cloth ILM Channel Encoding, ILM Light Map, VRM Material 10, Sendagaya Shino VRM, Sendagaya Shino Toon Light Map Material 10 (+1 more)

### Community 90 - "Untangle Decision Concepts"
Cohesion: 0.22
Nodes (8): Build and Script Deduplication, Common Command Tree Builder, One Common CelerantConfig, Common Mixins and Client Bootstrap, Loader Duplication / Platform Interface, Unified Payload List in CelerantNetworking, Restating Comments Removal, Untangle Decision Log

### Community 93 - "Sendagaya Face SDF Map"
Cohesion: 0.29
Nodes (7): Red-to-Green Bilateral Color Gradient, Black Eye Openings, Central Face UV Island, Magenta and Cyan Cheek Regions, Peripheral Face UV Islands, Sendagaya Shino Toon Face Map, Thin Mouth Line

### Community 94 - "Genshin ILM Channel Packing"
Cohesion: 0.32
Nodes (8): Alpha Channel Ramp Selector, Blue Channel Highlight Threshold, Genshin ILM Channel Packing, Green Channel Shadow Threshold (AO), Hair Parameters for Material 15, Red Channel Specular Intensity, Sendagaya Shino Material 15 Toon Light Map, Uncovered Texels Encoded Always Lit

### Community 95 - "Sendagaya Eye ILM Regions"
Cohesion: 0.36
Nodes (8): Four Corner UV Patches at Mid-Green Value, Bright Green Eye Oval Regions (G=255), Central Face UV Island (mid-green, G approx 221), Genshin ILM Channel Encoding (R specular, G shadow threshold, B highlight threshold, A ramp selector), Faint Horizontal Mouth Slit, Sendagaya Shino Toon Light Map Material 7 (Face ILM), Uniform Alpha 76 (Approx 0.30 Ramp Selector), Bright Green Unused UV Background (G=255)

### Community 96 - "Sendagaya Eye Material ILM"
Cohesion: 0.36
Nodes (8): Alpha Ramp Selector 0.30, Eye Material Category, ILM R/B Specular and Highlight Encoding, Sendagaya Shino, Sendagaya Shino Material 8, Sendagaya Shino Toon Light Map Material 8, Uniform Green Channel (255), VRM Toon ILM Light Map

### Community 97 - "Sendagaya Hair Crown ILM"
Cohesion: 0.29
Nodes (8): Bilaterally Symmetric Lower UV Shapes, Bottom-Centre Dome-Shaped UV Island, Central Upper Crown-Like UV Shapes, Predominantly Green Channel Encoding, Large Rectangular Garment UV Islands, Sendagaya Shino Toon Light Map Material 9 (ILM), Small Repeated Detail Strips (Bottom Rows), UV Atlas Layout

### Community 101 - "docs/modrinth.md Modrinth page copy"
Cohesion: 0.29
Nodes (7): UnityGenshinToonShader reference baseline, Lyra hero capture details, CC0 VRoid sample avatars Vivi Victoria Rubin Vita Shibu, docs/modrinth.md Modrinth page copy, Lyra Archmage lead portrait CC0, Paper JAR relay installation, CC0 sample avatar gallery Lyra Vivi Victoria Rubin Vita Shibu

### Community 102 - "curseforge.md"
Cohesion: 0.08
Nodes (23): Avatar compatibility, BSL 10.1.9, Complementary Reimagined r5.10.1, Complementary Unbound r5.10.1, Day/night cycle (BSL 10.1.9), Fabric, Fabric, Features (+15 more)

### Community 104 - "Paper Plugin Descriptor"
Cohesion: 0.29
Nodes (6): api-version, authors, description, main, name, version

### Community 105 - "Sendagaya Material 2 ILM"
Cohesion: 0.33
Nodes (7): Green Channel Encoding, Hair UV Region, Material 2, Sendagaya Shino Example, Sendagaya Shino Toon Light Map Material 2, UV Atlas Layout, VRM Toon ILM Light Map

### Community 106 - "Sendagaya Material 4 ILM"
Cohesion: 0.38
Nodes (7): G-Channel Shadow Threshold Map, Material 4 UV Islands, Mirrored Curved Lighter Region, Sendagaya Shino, Sendagaya Shino Toon Light Map (Material 4), Skin Light Parameters, VRM Toon ILM Light Map

### Community 107 - "Toon Ramp Band Rows"
Cohesion: 0.43
Nodes (6): Cool Lavender and Periwinkle Shadow Tints, Flat Shadow Band, Highlight Gradient to White, Sendagaya Shino Toon Ramp Texture, 10 Duplicated Ramp Row Pairs, Warm Peach Shadow Tint Row

### Community 108 - "Sendagaya Hair Ramp Texture"
Cohesion: 0.33
Nodes (7): Hair Material Shading, Hair Toon Ramp, Sendagaya Shino Hair Toon Ramp Texture, Light-To-Shadow Gradient, Sendagaya Shino Toon Example, Toon Shading, Warm Highlight Bands At Ramp Edge

### Community 109 - "Loco Facade Concepts"
Cohesion: 0.29
Nodes (7): LocoLayerMixer, LocoParamExtractor, LocoParams, VrmLocomotion Facade, RemoteAvatarManager and Remote Loco Sync, VRChat-Style Parameter Sync, VRChat Cache Encryption

### Community 111 - "CI Environment Variables"
Cohesion: 0.29
Nodes (7): GH_REPO, GH_TOKEN, JAVA_VERSION, LIBGL_ALWAYS_SOFTWARE, MINECRAFT_VERSION, VERSION, env

### Community 112 - "Release Version Outputs"
Cohesion: 0.29
Nodes (7): version, java, minecraft, version, outputs, runs-on, timeout-minutes

### Community 113 - "SharedSkinningMixin.java"
Cohesion: 0.13
Nodes (5): SharedSkinningMixin, Inputs, SharedSkinning, Slot, SharedSkinningTest

### Community 114 - "Image Prompt Patterns"
Cohesion: 0.33
Nodes (5): Asset Type Quick Map (Bias and Review Target), Asset Prompt Patterns (Pack Icon, Texture, Banner, UI Mockup), Image Prompt Base Spec Template, Fresh Generation and Existing Image Edit Prompt Patterns, Minecraft Image Prompt Patterns

### Community 115 - "Asset Brief Scaffolding"
Cohesion: 0.60
Nodes (5): infer_workspace_dir(), is_absolute_path(), resolve_out_dir(), scaffold-asset-brief.sh script, usage()

### Community 116 - "Build Check Scripts"
Cohesion: 0.60
Nodes (5): check_one_of(), parse_java_major(), read_gradle_property(), check-build.sh script, version_at_least()

### Community 117 - "Version Sanity Scripts"
Cohesion: 0.60
Nodes (5): fail(), pass(), read_prop(), check-version-sanity.sh script, warn()

### Community 118 - "org.spongepowered.asm.mixin.injection.Inject"
Cohesion: 0.21
Nodes (3): ChatListenerMixin, IrisFinalPassMixin, IrisFinalPassMixin

### Community 119 - "Sendagaya Face Shadow Encoding"
Cohesion: 0.60
Nodes (5): Central Face UV Island, Directional Face Shadow Pairing, Eye Force-Lit Regions, Peripheral Face UV Islands, Sendagaya Shino Toon Face Shadow Texture

### Community 120 - "Sendagaya Material 11 ILM"
Cohesion: 0.33
Nodes (6): ILM Light Map, VRM Material 11, Solid Pink Fill Encoding, Sendagaya Shino VRM, Sendagaya Shino Toon Light Map Material 11, UV Islands

### Community 121 - "Sendagaya Material 12 ILM"
Cohesion: 0.40
Nodes (6): Bright Green Background Between Spikes, Repeated Triangular Spike UV Islands, Sendagaya Shino Material 12, Sendagaya Shino Material 12 Toon ILM Light Map, Solid Dark Green Lower UV Region, VRM Toon ILM Light Map

### Community 122 - "Sendagaya Material 13 ILM"
Cohesion: 0.47
Nodes (6): Magenta-Pink Channel Fill, Material 13 UV Islands, Metallic Material (Material 13), Sendagaya Shino, Sendagaya Shino Toon Light Map (Material 13), VRM Toon ILM Light Map

### Community 123 - "Sendagaya Material 14 ILM"
Cohesion: 0.47
Nodes (6): Hair-like Strand Striations, Low-contrast Gradient Fill, Sendagaya Shino Toon Light Map 14, Single UV Island Mesh Region, Unused UV Area, VRM Toon ILM Light Map

### Community 124 - "Sendagaya Material 1 ILM"
Cohesion: 0.53
Nodes (6): Green-Dominant Channel Encoding, Material 1, Sendagaya Shino Example, Sendagaya Shino Toon Light Map Material 1, Twin Oval UV Islands, VRM Toon ILM Light Map

### Community 125 - "Sendagaya Material 6 ILM"
Cohesion: 0.47
Nodes (6): Green Channel Dominance, Paired Oval UV Islands, Sendagaya Shino Toon Light Map Material 6, Small Specular Highlight Spots, Uniform Saturated Green Field, VRM ILM Light Map

### Community 126 - "Sendagaya Metal MatCap"
Cohesion: 0.40
Nodes (6): Metal MatCap, Sendagaya Shino Metal Matcap Texture, Metallic Material Response, Radial Gradient Sphere Lookup, Sendagaya Shino Toon Example, Toon Shading

### Community 127 - "Warudo feature parity in Celerant"
Cohesion: 0.18
Nodes (11): Blueprint file format, Commands, Environment, screen, lighting, and post-processing actions, Motion clips, Props, Remaining non-portable Warudo features, Sound and music cues, Status summary (+3 more)

### Community 128 - "ScenePresetStore"
Cohesion: 0.22
Nodes (3): ScenePresetStore, SceneState, ScenePresetStoreTest

### Community 130 - "Locomotion Implementation Plan"
Cohesion: 0.40
Nodes (4): Locomotion L3 + UI U3 + i18n Implementation Plan, Research Gate + Paper Plugin + Hardened Multiplayer Implementation Plan, Multiplayer VRM + Locomotion + UI Design, VRM Avatar Protection Research

### Community 132 - "Sendagaya Material 0 ILM"
Cohesion: 0.50
Nodes (5): G-Channel Lighting Map, Material 0 UV Islands, Sendagaya Shino, Sendagaya Shino Toon Light Map (Material 0), VRM Toon ILM Light Map

### Community 133 - "Sendagaya Material 16 ILM"
Cohesion: 0.60
Nodes (5): Material 16 ILM Light Map, Per-Material VRM Toon ILM Light Map, Sendagaya Shino Example, Sendagaya Shino Toon Light Map 16, Teal Field with Two Vertical Bands

### Community 134 - "Sendagaya Material 3 ILM"
Cohesion: 0.60
Nodes (5): Bright Green Channel Dominance, Hair Fringe UV Panels with Spiky Strands, Lower Central Rectangular UV Island, Sendagaya Shino Material 3 VRM Toon ILM Light Map, VRM MToon Toon Lighting

### Community 136 - "TwitchEventSubBridge"
Cohesion: 0.08
Nodes (8): Listener, TwitchEventSubBridge, Redeem, TwitchEventSubParser, YouTubeChatBridge, ChatMessage, YouTubeChatParser, StreamParsersTest

### Community 137 - "GitHub Social Banner"
Cohesion: 0.50
Nodes (5): Celerant, GitHub Social Preview Banner, Minecraft Grass Plains Scene, VRM Avatars for Minecraft Java, VRM Character Avatar in Minecraft Scene

### Community 139 - "CelerantFabricClientGameTest"
Cohesion: 0.15
Nodes (4): BurstStats, CelerantFabricClientGameTest, FileDialogRequest, MatrixState

### Community 140 - "RCON Backup Scripts"
Cohesion: 0.50
Nodes (3): MCRCON_HOST, MCRCON_PORT, rcon-backup-warning.sh script

### Community 141 - "Sendagaya Material 5 ILM"
Cohesion: 0.83
Nodes (4): Green-Dominant Light Gradient, Sendagaya Shino Toon Light Map — Material 5, Paired Oval UV Islands, VRM Toon ILM Light Map

### Community 143 - "Spring Bone XPBD Mapping"
Cohesion: 0.50
Nodes (4): BoneClothGraph, BoneClothSimulator, VrmSpringBoneParser, SpringBone to XPBD Parameter Mapping

### Community 144 - "API CI Job"
Cohesion: 0.50
Nodes (4): needs, runs-on, timeout-minutes, api

### Community 145 - "Publish CI Job"
Cohesion: 0.40
Nodes (5): publish, needs, runs-on, steps, timeout-minutes

### Community 146 - "Minified JS Bundle M"
Cohesion: 1.00
Nodes (3): Je(), v(), ye()

### Community 147 - "Minified JS Bundle N"
Cohesion: 1.00
Nodes (3): Je(), v(), ye()

### Community 148 - "Continue this work on another machine"
Cohesion: 0.29
Nodes (6): Cautions, Continue this work on another machine, Remaining work, Restore, State, Verify

### Community 149 - "Celerant Brand Icon"
Cohesion: 0.67
Nodes (3): Celerant Brand Identity, Celerant Wordmark Icon, Handwritten Wordmark Style

### Community 150 - "Modrinth Project Icon"
Cohesion: 0.67
Nodes (3): Circular Character Portrait, Cyan Cube Badge, Modrinth Project Icon

### Community 177 - "run-client-gametest.sh"
Cohesion: 0.33
Nodes (5): GALLIUM_DRIVER, LIBGL_ALWAYS_SOFTWARE, SDL_VIDEO_DRIVER, run-client-gametest.sh script, XDG_RUNTIME_DIR

### Community 178 - ".tick"
Cohesion: 0.12
Nodes (9): CelerantNeoForgeGameTestRunner, Phase, CAPTURE, DONE, LOAD_MODEL, PREP_MODEL, RUN_SMOKE, SETUP_SCENE (+1 more)

### Community 179 - ".setExpression"
Cohesion: 0.14
Nodes (7): ScenePresets, ActiveExpression, ExpressionGroup, BLINK, CUSTOM, LOOK_AT, MOUTH

### Community 192 - "BlueprintGraph"
Cohesion: 0.29
Nodes (6): BlueprintGraph, Edge, Kind, ACTION, TRIGGER, Node

### Community 193 - "SpringBoneCollider"
Cohesion: 0.29
Nodes (5): Shape, CAPSULE, SPHERE, SpringBoneCollider, SpringBoneColliderTest

### Community 194 - "Mocap hardware/software bridge design"
Cohesion: 0.18
Nodes (9): Adapter categories, Architecture, Goal, Implementation phases, Mocap hardware/software bridge design, Normalized frame contract, Out of scope, Security (+1 more)

### Community 203 - "api/README.md Celerant API"
Cohesion: 0.60
Nodes (5): AvatarLifecycleListener callbacks, CelerantApi facade, compileOnly celerant-api Gradle coordinate, api/README.md Celerant API, VrmAvatarHandle read-only local avatar state

## Ambiguous Edges - Review These
- `Hair UV Region` → `UV Atlas Layout`  [AMBIGUOUS]
  docs/examples/sendagaya-shino/sendagaya-toon-light-2.png · relation: conceptually_related_to
- `Hair Toon Ramp` → `Warm Highlight Bands At Ramp Edge`  [AMBIGUOUS]
  docs/examples/sendagaya-shino/sendagaya-toon-ramp-hair.png · relation: conceptually_related_to
- `Four Corner UV Patches at Mid-Green Value` → `Central Face UV Island (mid-green, G approx 221)`  [AMBIGUOUS]
  docs/examples/sendagaya-shino/sendagaya-toon-light-7.png · relation: conceptually_related_to

## Knowledge Gaps
- **243 isolated node(s):** `MCRCON_HOST`, `MCRCON_PORT`, `SOURCE_SCAN_ROOTS`, `GAME_TEST_FILES`, `GAME_TEST_TEMPLATES` (+238 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 748 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **79 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `VrmRuntime` connect `VrmRuntime` to `com.mojang.blaze3d.vertex.PoseStack`, `ItemInHandRendererMixin.java`, `VRM Rig and Mixins`, `LivingEntityRendererMixin.java`, `net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext`, `CelerantConfig.java`, `de.javagl.jgltf.model.NodeModel`, `.execute`, `RemoteAvatarManager.java`, `Props`, `VrmRuntime`, `Celerant Config Screen`, `Bone Cloth Simulator`, `org.spongepowered.asm.mixin.Mixin`, `.resolveRenderViews`, `.setExpression`, `VrmLocomotion`, `VrmRuntime.java`, `MotionStudio`, `com.google.gson.JsonObject`, `Override`, `.start`, `.handle`, `path`?**
  _High betweenness centrality (0.098) - this node is a cross-community bridge._
- **What connects `MCRCON_HOST`, `MCRCON_PORT`, `SOURCE_SCAN_ROOTS` to the rest of the system?**
  _243 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Toon Assets Python Tooling` be split into smaller, more focused modules?**
  _Cohesion score 0.07511737089201878 - nodes in this community are weakly interconnected._
- **Why does `README.md Celerant VRM for Minecraft` connect `Toon Sidecar Derivation Docs` to `Mocap hardware/software bridge design`, `docs/README.md player guide`, `docs/modrinth.md Modrinth page copy`, `Community and Contributing Docs`, `api/README.md Celerant API`, `AGENTS Visual Gates`, `Sendagaya Example Tooling`, `Changelog Migration Notes`?**
  _High betweenness centrality (0.060) - this node is a cross-community bridge._
- **Should `VRM Rig and Mixins` be split into smaller, more focused modules?**
  _Cohesion score 0.0711849957374254 - nodes in this community are weakly interconnected._

### Low-confidence Hints
_AMBIGUOUS edges — the extractor was unsure. Verify before acting on these._

- **What is the exact relationship between `Hair UV Region` and `UV Atlas Layout`?**
  _Edge tagged AMBIGUOUS (relation: conceptually_related_to) - confidence is low._
- **What is the exact relationship between `Hair Toon Ramp` and `Warm Highlight Bands At Ramp Edge`?**
  _Edge tagged AMBIGUOUS (relation: conceptually_related_to) - confidence is low._