# Registro de Alterações (Changelog)

Todas as alterações relevantes feitas no projeto **e-Patrimônio (KMP — Android & iOS)** são documentadas neste arquivo.

## [2.1.0] - 2026-12-29

### Adicionado — Evolução Completa App Tablet Governo de MT + API v1 (Fases 0 a 7)
- **Fase 1 — Identidade Visual Governo de Mato Grosso & UX Adaptativa para Tablets**:
  - Nova paleta institucional Light/Dark Material 3 (`#1B3281` Azul MT, `#007D3E` Verde MT, `#FFC72C` Ouro MT) em `ui/theme/Color.kt` e `ui/theme/Theme.kt`, recurso oficial `brasao_mt.png`, `MtFlagAccentBar`, splash nativa Android 12+ (`values-v31/themes.xml`) e Edge-to-Edge em `MainActivity.kt`.
  - Shell adaptativo por tamanho de tela (`AdaptiveLayout.kt`, `MainShell.kt`): `PermanentNavigationDrawer` (`>= 840dp`), `NavigationRail` (`600–839dp`), `ModalNavigationDrawer` (`< 600dp`), `MasterDetailLayout` 2-pane e `ConnectivitySyncBanner`.
- **Fase 2 — Migração para API REST v1 (`/api/v1/**`), JWT e RBAC**:
  - Novo `EPatrimonioApiClient.kt` com autenticação JWT Bearer, rotação automática de `refreshToken` protegida por `Mutex`, parser Spring HATEOAS HAL (`HalCollectionParser`) e tratamento estruturado de erros RFC 9457 (`ProblemDetailDto` / `ApiException`).
  - Armazenamento seguro de tokens via `EncryptedSharedPreferences` (`SecureTokenStorage`), decodificador multiplataforma `JwtPayloadDecoder`, remoção completa de senhas em texto puro e cache local de permissões RBAC (`RbacPermissions`).
  - Configuração de URL da API v1 (`http://10.0.2.2:8080/api/v1/`) e URL de tiles Martin (`http://10.0.2.2:3000`) em `ServerConfigRepository.kt`.
- **Fase 3 — Schema SQLDelight v2 (`e_patrimonio_v2.db`), Outbox e Central de Sincronização**:
  - Evolução do banco local para `e_patrimonio_v2.db` com UUID em `usuario.idusuario` (sem `senusuario`), `version` para optimistic locking, campos públicos Fase 8, coordenadas GPS, `ente`, `unidade_gestora`, `termo_responsabilidade`, `inventario_anual`, `inventario_item`, `permissao_usuario` e fila `sync_queue`.
  - Motor de sincronização bidirecional (`SyncRepository.kt`) com captura de conflitos `HTTP 409` / validações `HTTP 422` e nova tela **Central de Sincronização e Pendências** (`SyncCenterScreen.kt`, `SyncCenterViewModel.kt`).
- **Fase 4 — Georreferenciamento (GPS), Fotos (CameraX) e MapLibre Native**:
  - `GeoValidator.kt` (validação SRID 4326, bounds de Mato Grosso, Haversine, geradores GeoJSON e estilo vetorial Martin MT).
  - Componentes multiplataforma (`PlatformGeoAndMap.android.kt` e `PlatformActuals.ios.kt`): `PlatformGpsCaptureButton` (FusedLocationProvider + fallback LocationManager), `PlatformPhotoCaptureDialog` (CameraX com redimensionamento e JPEG `<= 2 MB`) e `PlatformMapLibreView` (`org.maplibre.gl:android-sdk:13.8.1` com tiles Martin MT, fallback OpenFreeMap, rotas e cache offline da região de Cuiabá/MT via `OfflineManager`).
- **Fase 5 — Evolução de Patrimônio, Transferências, Termos, Depreciação e Baixa**:
  - `PatrimonioScreen.kt` / `PatrimonioViewModel.kt`: layout Master-Detail 2-pane com 6 abas (Dados + campos Fase 8, Mapa/GPS + georreferenciamento de local, Termos de Responsabilidade, Transferências, Depreciação NBC TSP 07 e Baixa), bloqueio de edição pós-baixa e proteção contra exclusão física de bens sincronizados.
  - `TransferenciaScreen.kt` / `TransferenciaViewModel.kt`: `motivo`, GPS de destino, mapa de rota Origem → Destino e aba `EM_TRANSITO` com ações de **Receber** e **Recusar**.
  - `BaixaScreen.kt` / `BaixaViewModel.kt`: 7 modalidades legais (`ModalidadeBaixa`), `processoAdministrativo`, `laudoAta` e `valorContabilBaixado` (sem envio manual de `usuarioId`).
- **Fase 6 — Módulo de Inventário Físico-Financeiro (Modo Coletor Contínuo)**:
  - Criados `InventarioViewModel.kt` e `InventarioScreen.kt` com gerenciamento de campanhas por Unidade Gestora (`ABERTO`, `EM_ANDAMENTO`, `ENCERRADO`), **Modo Coletor Contínuo** compatível com câmera e leitores **HID Bluetooth/USB** (Enter), opção de registro automático, classificação 1-toque (`ENCONTRADO`, `NAO_LOCALIZADO`, `OUTRO_SETOR`, `SEM_TOMBAMENTO`), foto/GPS opcionais, progresso em tempo real e lista de pendentes na base.
  - Atualizado `ScreenPreviews.kt` com previews Light e Dark em `PIXEL_TABLET` e `PIXEL_7` (incluindo Patrimônio 2-pane, Inventário e Sync Center).
- **Fase 7 — Testes Unitários & Hardening de Release**:
  - Adicionados testes unitários em `commonTest` (`ApiParsersAndJwtTest.kt` e `GeoAndRbacTest.kt`) cobrindo HAL `_embedded`, RFC 9457 `ProblemDetail`, `JwtPayloadDecoder`, `GeoValidator` (SRID 4326, bounds MT, Haversine, GeoJSON, Martin style) e `RbacPermissions` (**15 testes passando**).
  - Hardening de release: `network_security_config.xml` restrito a HTTPS em `androidMain` (`cleartextTrafficPermitted="false"`) e separado para `src/debug/res/xml/` (`cleartextTrafficPermitted="true"`), regras ProGuard/R8 refinadas em `composeApp/proguard-rules.pro` e `isMinifyEnabled = true` / `isShrinkResources = true` habilitados em `release`.
  - Mantido **zero downgrade** das versões de dependências existentes no projeto.

- **Configuração de Ambiente via `.env` & Documentação de Arquitetura**:
  - Criados `.env.example` (versionado) e `.env` (ignorado no `.gitignore`) com geração automática de `AppEnvConfig` em `commonMain` pela task `generateAppEnvConfig` em `composeApp/build.gradle.kts` (conectada também a `prepareKotlinIdeaImport` para sincronização imediata no Android Studio, com suporte a `-PenvFile`, `-PEPATRIMONIO_*` e variáveis de ambiente do SO), removendo URLs fixas de `ServerConfigRepository.kt`, `PatrimonioScreen.kt`, `TransferenciaScreen.kt` e `CommonComponents.kt`.
  - Alinhamento com OpenAPI ao vivo do backend Docker (`imagem` em `UpdateBemRequestDto` e datas obrigatórias em `CreateInventarioRequestDto`/`EncerrarInventarioRequestDto`).
  - Atualização de toolchain para **AGP `9.5.3`**, **Kotlin `2.2.10`** e **Gradle `9.6.0`**, ajuste do `.gitignore` (`build/`, `.kotlin/`, `.idea/`, `.env`) para evitar erro `Filename too long` no Windows durante `git add .`, e remoção de hooks duplicados de `prepareKotlinIdeaImport` em `composeApp/build.gradle.kts`.
  - Criada documentação completa de arquitetura, fluxos, diagrama ER, stack tecnológica e diagnóstico de Compose Previews KMP (`commonMain` vs `androidMain` e cache de overlays do Fast Preview) em `docs/ARQUITETURA.md` e `README.md`.

### Verificação
- `Gradle Sync`: concluído com sucesso (`AGP 9.5.3` / `Kotlin 2.2.10` / `Gradle 9.6.0`).
- `composeApp:compileCommonMainKotlinMetadata`: sucesso.
- `composeApp:assembleDebug` e `composeApp:assembleRelease`: sucesso.
- `composeApp:testDebugUnitTest`: `15 passed, 0 skipped, 0 failed`.

---

## [2.0.1] - 2026-12-13

### Corrigido
- **Incompatibilidade de JVM no Gradle (`Gradle 8.13` vs `JDK 25`)**:
  - Atualizado `.gradle/config.properties` (`java.home`) do JBR 25 embutido no Android Studio para **JDK 17** (`C:\java\jdk-17.0.11`), compatível com Gradle 8.13 (faixa suportada: Java 8 a 23), AGP `8.9.1` e o `JvmTarget.JVM_17` do projeto.
- **Tela branca na inicialização (Splash Screen perdida)**:
  - Corrigido o ícone do aplicativo em `composeApp/src/androidMain/AndroidManifest.xml` de `@mipmap/ic_avatar` / `@mipmap/ic_avatar_round` (silhueta cinza clara) para `@mipmap/ic_launcher` (logo oficial do e-Patrimônio).
  - Configurada a cor de fundo da janela em `composeApp/src/androidMain/res/values/themes.xml` e a Splash Screen nativa do Android 12+ em `composeApp/src/androidMain/res/values-v31/themes.xml` utilizando `composeApp/src/androidMain/res/values/colors.xml`.
  - Adicionada a tela de Splash multiplataforma em `App.kt` durante a inicialização (`1,5s` mínimos + verificação de sessão).
- **Estabilidade do fluxo de sessão e entrada de texto no Login**:
  - Estabilizado `observarUsuarioAtual()` em `composeApp/src/commonMain/kotlin/br/gov/mt/saude/cuiaba/e_patrimonio/App.kt` com `remember(container)` para impedir recriação do `Flow` em recomposições.
  - Adicionado `android:windowSoftInputMode="adjustResize"` na `MainActivity` em `composeApp/src/androidMain/AndroidManifest.xml` para redimensionamento adequado com `enableEdgeToEdge()` e teclado virtual.
  - Adicionada navegação de foco entre campos (`ImeAction.Next` → Senha; `ImeAction.Done` → ocultar teclado e autenticar) e rótulo explícito **`CPF (somente números)`** em `LoginScreen.kt`.

- **Cliques do mouse deslocados e recolhimento do teclado virtual no Emulador Tablet Android 15 (API 35)**:
  - Diagnosticado deslocamento de coordenadas de toque no AVD `e-Patrimonio Tablet API 35` (`2560×1600`) causado por `hw.initialOrientation=portrait` + moldura `pixel_tablet` (`showDeviceFrame=yes`), que enviava cliques do mouse fora da área dos campos e botões.
  - Corrigido `config.ini` do AVD para `hw.initialOrientation=landscape`, `showDeviceFrame=no`, `skin.name=2560x1600`, `skin.path=_no_skin` com **Cold Boot** (`-no-snapshot-load`).
  - Desativado o *Stylus Handwriting* (`stylus_handwriting_enabled=0`) mantendo `show_ime_with_hard_keyboard=1`, restaurando o uso simultâneo de mouse, teclado físico do PC e teclado virtual na tela em todos os campos e diálogos.

### Adicionado
- **Tela de Splash Multiplataforma**:
  - Criado `composeApp/src/commonMain/kotlin/br/gov/mt/saude/cuiaba/e_patrimonio/ui/splash/SplashScreen.kt`.
- **Suporte completo a Compose Preview no Android Studio (todas as telas)**:
  - Extraídos composables *stateless* (`*Content`) e criado `composeApp/src/androidMain/kotlin/br/gov/mt/saude/cuiaba/e_patrimonio/previews/ScreenPreviews.kt`.
- **Documentação de Ambiente e Solução de Problemas**:
  - Atualizado `README.md` com instruções de ambiente e solução de problemas no emulador Android 15.

### Verificação
- `Gradle Sync` concluído com sucesso para todos os targets do módulo `:composeApp`.
- Build e testes validados via `composeApp:assembleDebug` e `composeApp:testDebugUnitTest` (`4 passed, 0 failed`).
