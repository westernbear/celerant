# Handoff: Minecraft 26.3 마이그레이션 (2026-12-11)

## 목표 (사용자 확정 범위)

- MCglTF도 26.3으로 포팅 + GitHub 릴리스까지
- Celerant는 새 브랜치에서 26.3으로 업그레이드
- Modrinth/CurseForge 실제 배포까지 (토큰은 레포 루트 `.env`에 있음 — 값 출력 금지)

## 완료

### MCglTF (`~/MCglTF`, westernbear/MCglTF)

- 브랜치 `26.3` ← `feat/multiloader-fabric-neoforge-api` (7bafb5b), 커밋 `2244456` 푸시 완료
- 변경: Renderpearl 패키지 마이그레이션, `COMBINED_IMAGE_SAMPLER` 선언, `RenderPipelines.register` 제거(온디맨드 컴파일), `DynamicGpuDataStorageMapped`, GLSL `#include`+`layout(location=...)`, access widener 정리, gametest mixin 갱신(`FirstPersonHandsAndItemsRenderer`), 버전 핀(`26.3-2.5.0`, Fabric API `0.169.0+26.3`, Iris `1.12.3+26.3-fabric`, Sodium `0.9.4+mc26.3`, NeoForge `26.3.0.119`, Loom `1.17.21`, ModDev `2.0.150`, Gradle `9.6.0`)
- 검증: `:api:jar :common:jar :fabric:build :neoforge:build -PirisRuntime=true` 성공. 자체 `runClientGameTest`는 `test_models/*.vrm` 부재로 SKIPPED (런타임 검증은 Celerant gametest로 대체)
- JAR: `~/MCglTF/{api,common,fabric,neoforge}/build/libs/*26.3-2.5.0.jar`, 복사본 `~/.celerant/mcgltf/`

### Celerant (이 레포, 브랜치 `feat/minecraft-26.3`)

- 버전 핀 전부 26.3: `gradle.properties` (Fabric `0.169.0+26.3`, Loader `0.19.5`, Iris `1.12.3+26.3-fabric`/`1.12.3+26.3-neoforge`, Sodium `0.9.4+mc26.3`/`mc26.3-0.9.4-neoforge`, NeoForge `26.3.0.119`, `neo_form_version=26.3-1`, `mcgltf_version=26.3-2.5.0`, OneConfig API `1.11.2`, FLK `1.14.4+kotlin.2.5.0`), Paper `26.3.build.273-stable` + `api-version: '26.3'`
- **중요**: `oneconfig_version=bLwmVvHA`, `compose_multiplatform_version=m4uSNYKb` — Modrinth 버전 ID다. 버전 번호(`v1.11.2` 등)로 Maven에서 받으면 다른 MC(1.8.9) 파일이 와서 로딩 실패함
- 코드 변경: `PoseStack.rotate`, `InputConstants.Type.KEYBOARD`, `KEY_RETURN`, `SDLMouse.SDL_BUTTON_LEFT`, `ItemInHandRendererMixin` → `FirstPersonHandsAndItemsRenderer`, `ToonShaderProjectionMixin`의 `GpuBufferSlice` renderpearl 패키지, `EntityRenderDispatcher.getRenderer` 캐스트, `RadialMenuScreen` GLFW→SDL/InputConstants, gametest의 OneConfig 버전 단언 `1.1.6`→`1.11.2`
- 문서: README, `docs/README.md`, `docs/modrinth.md`, `docs/curseforge.html`, Paper README, CHANGELOG(Unreleased) 전부 26.3으로 업데이트
- 검증 완료: `:common:test :api:build`, `:fabric:build`, `:neoforge:build -PirisRuntime=true`, 양쪽 gametest 소스 컴파일
- Fabric gametest 2차 실행: 모드 로딩 + OneConfig 플로우 진입까지 성공, `verifyOneConfigMetadata`의 1.1.6 하드코딩 단언에서 실패 → 1.11.2로 **수정만 했고 재실행 검증은 미완료** (T3 재시작으로 백그라운드 실행 취소됨)

## 다음 단계 (순서대로)

1. Fabric gametest 재실행 (메모리 스코프 필수, MC JVM 동시 1개):

   ```bash
   systemd-run --user --scope -p MemoryHigh=9G -p MemoryMax=10G -p MemorySwapMax=0 -- \
     env LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 1280x720x24" \
     ./gradlew :fabric:runClientGameTest --no-daemon --max-workers=1 -Dorg.gradle.jvmargs=-Xmx2G \
     -PlocalMcgltfApi=$HOME/.celerant/mcgltf/mcgltf-api-26.3-26.3-2.5.0.jar \
     -PlocalMcgltfCommon=$HOME/.celerant/mcgltf/mcgltf-common-26.3-26.3-2.5.0.jar \
     -PlocalMcgltfFabric=$HOME/.celerant/mcgltf/MCglTF-Fabric-26.3-2.5.0.jar
   ```

   실패 로그: `fabric/build/run/clientGameTest/logs/latest.log`. 참고: MemAvailable 약 9.4GiB로 AGENTS의 10GiB 기준 미달이었으나 스코프 캡으로 OOM 없이 로딩까지 도달함. 실행 전 잔여 MC/Gradle/Xvfb 프로세스 확인 필수.
2. NeoForge gametest: 동일 스코프, `:neoforge:runClientGameTest -PirisRuntime=true -PlocalMcgltfNeoForge=$HOME/.celerant/mcgltf/MCglTF-NeoForge-26.3-2.5.0.jar` (나머지 로컬 JAR 프로퍼티 동일)
3. Paper 빌드: `./gradlew -p celerant-paper build`
4. MCglTF GitHub 릴리스 (gametest 통과 후 발행 — toon GLSL 런타임 검증 겸용):
   `gh release create v26.3-2.5.0 --repo westernbear/MCglTF --target 26.3 <JAR 4종>` (api/common/fabric/neoforge 메인 JAR만, sources/javadoc 제외)
5. Celerant 릴리스 버전: `gradle.properties`의 `version=1.2.5` → `1.3.0`, CHANGELOG의 `## Unreleased`를 `## 1.3.0`으로 개명 (기존 항목 유지). README의 release 예시는 이미 `1.3.0`으로 맞춤 완료.
6. 배포 (`.env` 토큰 사용, 출력 금지):
   - Modrinth: 프로젝트 `celerant`(`ff5U1PHn`) 확인됨, 최신 `1.2.5` (2026-12-05), `1.3.0` 미사용. `./gradlew publishModrinth` + `./gradlew -p celerant-paper modrinth` (위 로컬 JAR 프로퍼티 필요)
   - CurseForge: 프로젝트 ID `1860473`. **사전 확인 시 CF API가 토큰에 403 반환** (토큰 만료 의심) — 배포 전 토큰 갱신/검증 필요. `./gradlew publishCurseForge`
   - 배포 후 릴리스 커밋 푸시. `scripts/release.sh`는 `main` 전용이라 위 직접 배포와 별도 경로 (원하면 main 병합 후 태그 릴리스로 전환)
7. (선택) ShaderPack 시각 매트릭스는 AGENTS.md의 ToonShader acceptance criteria 절차대로 별도 수행. 이번 범위에서는 gametest의 toon ON/OFF 픽셀 단언이 1차 검증.

## 함정/메모

- Modrinth Maven: 버전 번호로 받으면 다른 MC 버전 파일이 올 수 있다 (oneconfig `v1.11.2` → 1.8.9짜리). **버전 ID 사용**.
- NeoForm 26.3 디컴파일은 첫 시도 OOM 실패 가능 → `-Dorg.gradle.jvmargs=-Xmx2G`로 재시도하면 캐시 완료 (`~/.gradle/caches/neoformruntime`).
- 26.3에서 `RenderPipelines.register`는 private → 등록 없이 `builder.build()`만 하고 PipelineCache 온디맨드 컴파일 (MCglTF에서 제거함).
- `git add -A` 주의: 루트 미추적 파일 `GITHUB-ACTION-PLAN.md`, `GITHUB-SEO-REPORT.md`, `transformed_jingburger.vrm`은 사용자 파일 — 커밋 금지.
- Celerant CI의 `.github/scripts/fetch-mcgltf.sh` 폴백 브랜치를 `26.3`으로 변경함 (릴리스 전에도 CI가 MCglTF를 소스 빌드 가능).
- MCglTF 자체 gametest는 로컬 `fabric/test_models/transformed_wakgood.vrm` + `transformed_jingburger.vrm` 필요 (wakgood 없음 → SKIPPED 정상).
