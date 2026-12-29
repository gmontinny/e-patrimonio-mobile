# Arquitetura e Estrutura Técnica — e-Patrimônio MT (KMP)

Este documento descreve de forma completa a **arquitetura**, a **estrutura de diretórios**, o **fluxo de dados offline-first**, a **configuração por ambiente (`.env`)** e as **tecnologias adotadas** no aplicativo **e-Patrimônio MT** (Android & iOS em Kotlin Multiplatform).

---

## 1. Visão Geral e Princípios Arquiteturais

O aplicativo foi projetado como um cliente **Tablet-First** e **Offline-First** para gestão e inventário patrimonial do **Governo do Estado de Mato Grosso**, aderente às normas **NBC TSP 07 / MCASP / PCASP** e integrado à API REST Nível 3 (HATEOAS / HAL + RFC 9457) em `/api/v1/**`.

Princípios fundamentais:
- **Código 100% compartilhado em `commonMain`** para UI (Compose Multiplatform), estado (ViewModels + `StateFlow`), regras de domínio, persistência local (SQLDelight) e rede (Ktor).
- **Isolamento de recursos nativos via `expect`/`actual`**: apenas câmera/scanner, GPS, mapa vetorial nativo, driver SQLite, engine HTTP e cofre criptográfico de tokens ficam em `androidMain` e `iosMain`.
- **Offline-First com Outbox e Optimistic Locking**: toda operação em campo grava primeiro no SQLite local (`flag = 1`), permitindo trabalho contínuo sem conectividade, e sincroniza em ordem referencial com controle de versão (`version` / `HTTP 409`) e resolução guiada na **Central de Sincronização**.
- **Configuração externa sem hardcode (`.env`)**: URLs de API e servidor de tiles Martin são injetadas em tempo de build via `.env` → `AppEnvConfig`, com possibilidade de *override* em tempo de execução no app.
- **Segurança por padrão**: zero armazenamento de senhas em texto puro, JWT armazenado em cofre criptográfico, HTTPS obrigatório no build `release` e ofuscação/shrinking R8 ativo.

---

## 2. Diagrama de Arquitetura em Camadas

```mermaid
flowchart TD
    subgraph UI["Camada de Apresentação (Compose Multiplatform + Material 3)"]
        Shell["MainShell (Adaptive: Drawer / Rail / Modal)"]
        Screens["Telas: Login, Home, Patrimônio (2-pane), Inventário Coletor, Transferência, Baixa, Cadastros, Sync Center"]
        VMs["ViewModels (StateFlow / Coroutines)"]
    end

    subgraph Domain["Camada de Domínio (commonMain)"]
        Models["DomainModels (Enums Fase 8, RbacPermissions, SyncState)"]
        Geo["GeoValidator (SRID 4326, Bounds MT, Haversine, GeoJSON, Martin Style)"]
        Valid["CpfCnpjValidator"]
    end

    subgraph Data["Camada de Dados (commonMain)"]
        Repos["Repositórios: AuthRepository, PatrimonioRepository, SyncRepository, ServerConfigRepository"]
        Env["AppEnvConfig (Gerado via Gradle a partir de .env)"]
        Api["EPatrimonioApiClient (Ktor 3 + JWT Mutex Refresh + HAL + RFC 9457)"]
        Local["EPatrimonioDatabase (SQLDelight 2 — e_patrimonio_v2.db)"]
    end

    subgraph Platform["Adaptadores Nativos (expect / actual)"]
        Android["androidMain: OkHttp, AndroidSqliteDriver, EncryptedSharedPreferences, CameraX + ML Kit, FusedLocation, MapLibre Android"]
        iOS["iosMain: Darwin, NativeSqliteDriver, Keychain/NSUserDefaults, AVFoundation"]
    end

    Shell --> Screens --> VMs
    VMs --> Domain
    VMs --> Repos
    Repos --> Env
    Repos --> Api
    Repos --> Local
    Api --> Platform
    Local --> Platform
    Screens --> Platform
```

---

## 3. Stack Tecnológica Adotada

Todas as versões são centralizadas em [`gradle/libs.versions.toml`](../gradle/libs.versions.toml):

| Camada | Tecnologia | Versão | Papel na Arquitetura |
| --- | --- | --- | --- |
| Linguagem & KMP | Kotlin Multiplatform | `2.2.10` | Compartilhamento de código entre Android (`JVM 17`) e iOS (`iosX64`, `iosArm64`, `iosSimulatorArm64`) |
| Build Android | Android Gradle Plugin (AGP) / Gradle | `9.5.3` / `9.6.0` | Compilação Android (`minSdk = 24`, `compileSdk/targetSdk = 35`), R8 minify/shrink em release |
| UI Declarativa | Compose Multiplatform + Material 3 | `1.7.3` | Interface responsiva Light/Dark com tema institucional do Governo de MT |
| Navegação & Estado | JetBrains Navigation & Lifecycle ViewModel Compose | `2.8.0-alpha10` / `2.8.4` | Rotas tipadas, escopo de ViewModels e reatividade via `StateFlow` |
| Concorrência | Kotlinx Coroutines | `1.10.1` | I/O assíncrono (`Dispatchers.IO`), sincronização e `Mutex` para rotação de JWT |
| Serialização | Kotlinx Serialization JSON | `1.8.0` | Parsing tipado de DTOs, HAL `_embedded` e RFC 9457 `ProblemDetail` |
| Cliente HTTP | Ktor Client (`OkHttp` / `Darwin`) | `3.0.3` | Comunicação REST `/api/v1/**`, negociação de conteúdo e logging |
| Banco Local | SQLDelight | `2.0.2` | SQL tipado em tempo de compilação com queries reativas (`Flow`) sobre SQLite (`e_patrimonio_v2.db`) |
| Cofre de Tokens | AndroidX Security Crypto | `1.1.0` | `EncryptedSharedPreferences` (AES-256) para `accessToken` e `refreshToken` |
| Leitor & Câmera | CameraX + ML Kit Barcode Scanning | `1.4.1` / `17.3.0` | Scanner de código de barras/QR em tempo real e captura fotográfica JPEG `<= 2 MB` |
| Localização | Google Play Services Location | `21.3.0` | Captura GPS de alta precisão (`FusedLocationProviderClient`) com fallback `LocationManager` |
| Mapas Vetoriais | MapLibre Native Android SDK | `13.8.1` | Renderização de vector tiles locais **Martin** (`mato-grosso.pmtiles`), GeoJSON, rotas e cache offline |
| Testes | `kotlin.test` + JUnit | `2.2.10` / `4.13.2` | Testes unitários multiplataforma em `commonTest` |

---

## 4. Estrutura Completa de Pastas e Módulos

```text
e_patrimonio/
├── .env                              # Variáveis locais da máquina (ignorado no Git)
├── .env.example                      # Template documentado de variáveis de ambiente (versionado)
├── .gitignore                        # Ignora .env, local.properties, caches e builds
├── build.gradle.kts                  # Plugins globais KMP / AGP / Compose / SQLDelight
├── settings.gradle.kts               # Módulo único :composeApp
├── gradle/
│   └── libs.versions.toml            # Version Catalog centralizado
├── docs/
│   ├── PLANO_TABLET.md               # Plano diretor de evolução (Fases 0–7)
│   └── ARQUITETURA.md                # Este documento de arquitetura e estrutura
├── iosApp/                           # Projeto host Xcode / SwiftUI (embute ComposeApp.framework)
└── composeApp/                       # Módulo Kotlin Multiplatform principal
    ├── build.gradle.kts              # Targets Android/iOS, task generateAppEnvConfig (.env), R8 release
    ├── proguard-rules.pro            # Regras R8/ProGuard (Serialization, Ktor, SQLDelight)
    └── src/
        ├── commonMain/
        │   ├── composeResources/drawable/    # brasao_mt.png + ícones institucionais
        │   ├── sqldelight/.../EPatrimonio.sq # Schema SQLite v2 (20 tabelas + queries reativas)
        │   └── kotlin/br/gov/mt/saude/cuiaba/e_patrimonio/
        │       ├── App.kt                    # Raiz Compose: Splash -> Login -> MainShell
        │       ├── di/
        │       │   └── AppContainer.kt       # Service locator / DI manual multiplataforma
        │       ├── platform/
        │       │   └── PlatformExpects.kt    # Contratos expect (DB, HTTP, Storage, GPS, Foto, Mapa, Scanner)
        │       ├── domain/
        │       │   ├── geo/
        │       │   │   └── GeoValidator.kt   # SRID 4326, limites MT, Haversine, GeoJSON e estilo Martin
        │       │   ├── model/
        │       │   │   └── DomainModels.kt   # Enums Fase 8, RbacPermissions, DashboardStats, SyncState
        │       │   └── validation/
        │       │       └── CpfCnpjValidator.kt # Validação e máscara de CPF/CNPJ
        │       ├── data/
        │       │   ├── model/
        │       │   │   └── Entities.kt       # Entidades de domínio/persistência local
        │       │   ├── local/
        │       │   │   └── DbMappers.kt      # Mapeadores SQLDelight <-> Entities
        │       │   ├── remote/
        │       │   │   ├── ApiDtos.kt        # DTOs API v1, HalCollectionParser, ProblemDetailDto, ApiException
        │       │   │   ├── EPatrimonioApiClient.kt # Cliente REST /api/v1/** com auto-refresh JWT
        │       │   │   └── JwtPayloadDecoder.kt    # Decodificador Base64URL puro Kotlin (sub, exp)
        │       │   └── repository/
        │       │       ├── AuthRepository.kt         # Login JWT, carregamento RBAC, sessão offline, logout
        │       │       ├── PatrimonioRepository.kt   # CRUD local (patrimônio, cadastros, termos, baixas, transferências, inventário)
        │       │       ├── ServerConfigRepository.kt # URLs API e Martin (default via AppEnvConfig + override local)
        │       │       └── SyncRepository.kt         # Download completo e Outbox upload com captura de conflitos 409/422
        │       └── ui/
        │           ├── theme/                # Color.kt (Paleta MT Light/Dark), Theme.kt
        │           ├── components/           # AdaptiveLayout.kt, CommonComponents.kt
        │           ├── navigation/           # Routes.kt (AppSection, ScannerRoute)
        │           ├── main/                 # MainShell.kt, MainViewModel.kt
        │           ├── splash/               # SplashScreen.kt
        │           ├── login/                # LoginScreen.kt, LoginViewModel.kt
        │           ├── home/                 # HomeScreen.kt (Dashboard executivo)
        │           ├── patrimonio/           # PatrimonioScreen.kt (2-pane + 6 abas), PatrimonioViewModel.kt
        │           ├── inventario/           # InventarioScreen.kt (Modo Coletor HID/Câmera), InventarioViewModel.kt
        │           ├── transferencia/        # TransferenciaScreen.kt (EM_TRANSITO + rota MapLibre), TransferenciaViewModel.kt
        │           ├── baixa/                # BaixaScreen.kt (7 modalidades legais), BaixaViewModel.kt
        │           ├── cadastro/             # CadastroScreens.kt (Grupo, SubGrupo, Material, Marca, Modelo), CadastroViewModel.kt
        │           └── sync/                 # SyncCenterScreen.kt, SyncCenterViewModel.kt
        ├── commonTest/kotlin/.../
        │   ├── CpfCnpjValidatorTest.kt       # Testes de validação/máscara de CPF/CNPJ
        │   ├── ApiParsersAndJwtTest.kt       # Testes de HAL _embedded, RFC 9457 ProblemDetail e JWT
        │   └── GeoAndRbacTest.kt             # Testes de SRID 4326, bounds MT, Haversine, GeoJSON, Martin e RBAC
        ├── androidMain/
        │   ├── AndroidManifest.xml           # Permissões (INTERNET, CAMERA, FINE/COARSE LOCATION)
        │   ├── res/
        │   │   ├── values/                   # colors.xml, strings.xml, themes.xml
        │   │   ├── values-v31/themes.xml     # Splash nativa Android 12+
        │   │   └── xml/network_security_config.xml  # Release: HTTPS obrigatório (cleartext=false)
        │   └── kotlin/.../
        │       ├── EPatrimonioApplication.kt # Inicializa Contexto + MapLibre
        │       ├── MainActivity.kt           # Edge-to-Edge + host Compose
        │       ├── platform/
        │       │   ├── PlatformActuals.android.kt   # OkHttp, SQLite v2, EncryptedSharedPreferences, Scanner CameraX+ML Kit
        │       │   └── PlatformGeoAndMap.android.kt # FusedLocation GPS, CameraX Foto JPEG, MapLibre + OfflineManager
        │       └── previews/
        │           └── ScreenPreviews.kt     # Compose Previews Light/Dark para Phone e Pixel Tablet
        ├── debug/
        │   └── res/xml/network_security_config.xml  # Debug: HTTP permitido (10.0.2.2 e LAN)
        └── iosMain/kotlin/.../
            ├── MainViewController.kt         # Entry point UIKit/SwiftUI
            └── platform/PlatformActuals.ios.kt # Darwin, NativeSqliteDriver, AVFoundation, stubs/interop Geo/Mapa
```

*(O código gerado pela task `generateAppEnvConfig` fica em `composeApp/build/generated/env/commonMain/kotlin/br/gov/mt/saude/cuiaba/e_patrimonio/config/AppEnvConfig.kt` e não é versionado.)*

---

## 5. Autenticação JWT, Auto-Refresh e RBAC

```mermaid
sequenceDiagram
    participant UI as LoginScreen / ViewModel
    participant Auth as AuthRepository
    participant Api as EPatrimonioApiClient
    participant Vault as SecureTokenStorage
    participant DB as SQLDelight (usuario / permissao_usuario)

    UI->>Auth: autenticar(cpf, senha)
    Auth->>Api: POST /api/v1/auth/login (CPF 11 dígitos)
    Api-->>Vault: saveTokens(accessToken, refreshToken)
    Auth->>Auth: JwtPayloadDecoder.decode(accessToken) -> userId (UUID)
    Auth->>Api: GET /api/v1/accounts/{userId}
    Auth->>Api: GET /api/v1/accounts/{userId}/permissoes
    Auth->>DB: Salva perfil (sem senha) + matriz RBAC

    Note over Api,Vault: Durante qualquer chamada autenticada que retorne HTTP 401
    Api->>Api: refreshMutex.withLock
    Api->>Api: POST /api/v1/auth/refresh (refreshToken)
    Api-->>Vault: Rotaciona accessToken + refreshToken
    Api->>Api: Reexecuta a requisição original automaticamente
```

- **Sem senha em texto puro**: a tabela `usuario` não possui coluna de senha.
- **Auditoria delegada ao servidor**: requisições de Transferência e Baixa nunca enviam `usuarioId` manual — o backend extrai o operador diretamente do JWT.
- **RBAC offline-safe**: as permissões (`consultar`, `inserir`, `alterar`, `excluir`) ficam cacheadas em `permissao_usuario` e controlam ações na UI por meio de `RbacPermissions`.

---

## 6. Arquitetura Offline-First, Outbox e Conflitos (`HTTP 409`)

1. **Gravação local imediata**: toda criação/edição feita no tablet grava no SQLite com `flag = 1` (e `version = 0` para novos registros).
2. **Download (`sincronizarDoServidor`)**: baixa Entes, UGs, Secretarias, Setores, Locais (com coordenadas), Grupos, SubGrupos, Materiais, Marcas, Modelos, Fornecedores, Patrimônios e detalhes relacionados, **preservando registros locais ainda com `flag = 1`**.
3. **Upload (`transmitirPendentes`) em ordem de integridade referencial**:
   1. `Grupo` → 2. `SubGrupo` → 3. `Material` → 4. `Marca` → 5. `Modelo` → 6. `Patrimônio` → 7. `Transferência` → 8. `Termo de Responsabilidade` → 9. `Baixa` → 10. `Inventário` & `Itens Coletados`.
4. **Tratamento de Conflitos e Erros (`sync_queue`)**:
   - `HTTP 409 Conflict` (optimistic locking): registrado como `CONFLICT` na tabela `sync_queue`.
   - `HTTP 422 Unprocessable Entity` (RFC 9457 `campos` / `criticas`): registrado como `ERROR` com a mensagem amigável.
   - Na **Central de Sincronização (`SyncCenterScreen`)**, o operador pode **Aceitar Versão do Servidor** (rebaixando o registro atualizado) ou **Descartar Pendência Local**.

---

## 7. Modelo de Dados Local (`e_patrimonio_v2.db`)

```mermaid
erDiagram
    ente ||--o{ unidade_gestora : possui
    secretaria ||--o{ setor : possui
    setor ||--o{ local : possui
    grupo ||--o{ subgrupo : possui
    subgrupo ||--o{ material : possui
    marca ||--o{ modelo : possui

    material ||--o{ patrimonio : classifica
    modelo ||--o{ patrimonio : especifica
    local ||--o{ patrimonio : aloca
    fornecedor ||--o{ patrimonio : fornece
    unidade_gestora ||--o{ patrimonio : vincula

    patrimonio ||--o{ termo_responsabilidade : guarda
    patrimonio ||--o{ transferencia : movimenta
    patrimonio ||--o| baixa : encerra

    unidade_gestora ||--o{ inventario_anual : abre
    inventario_anual ||--o{ inventario_item : confere
    patrimonio ||--o{ inventario_item : auditado_em

    usuario ||--o{ permissao_usuario : detem
```

Além das entidades acima, a tabela auxiliar **`sync_queue`** mantém a trilha de pendências, conflitos (`CONFLICT`) e erros (`ERROR`) com `http_status` e `error_message`.

---

## 8. Geoprocessamento, Fotos e Mapas Vetoriais

- **Validação & Cálculos (`GeoValidator`)**:
  - Valida coordenadas SRID 4326 (`latitude ∈ [-90, 90]`, `longitude ∈ [-180, 180]`, rejeitando `NaN`/`Infinity`).
  - Verifica se o ponto está dentro dos limites geográficos do Estado de Mato Grosso (`lat [-18.2, -7.2]`, `lon [-61.8, -50.1]`).
  - Calcula distância Haversine em metros entre origem e destino de transferências.
  - Constrói GeoJSON (`FeatureCollection` de pins e `LineString` de rotas) e o estilo vetorial JSON para tiles **Martin** (`{tilesBaseUrl}/mato-grosso/{z}/{x}/{y}`).
- **MapLibre Native (`PlatformMapLibreView`)**:
  - Consome tiles vetoriais do servidor **Martin** local (ou faz fallback automático para **OpenFreeMap** quando Martin está inacessível).
  - Permite baixar o pacote offline da região de Cuiabá/MT usando `OfflineManager`.
- **Fotos (`PlatformPhotoCaptureDialog`)**:
  - Captura via CameraX, redimensiona para no máximo `1280px` no maior lado e comprime JPEG adaptativamente até ficar `<= 2 MB`, codificando em Base64 para envio nos campos `imagem` / conferência de inventário.

---

## 9. UX Adaptativa para Tablets e Modo Coletor Contínuo

| Largura (`maxWidth`) | Classe (`AdaptiveWindowSizeClass`) | Navegação (`MainShell`) | Telas 2-Pane (`MasterDetailLayout`) |
| --- | --- | --- | --- |
| `< 600dp` | `COMPACT` (Celular) | `ModalNavigationDrawer` + botão hambúrguer | Alternância por abas |
| `600dp – 839dp` | `MEDIUM` (Tablet retrato / Foldable) | `NavigationRail` + FAB scanner + Drawer | Alternância por abas |
| `>= 840dp` | `EXPANDED` (Tablet paisagem) | `PermanentNavigationDrawer` (`280dp`) | Lista à esquerda + Detalhe/Formulário à direita |

No **Módulo de Inventário (`InventarioScreen`)**, o **Modo Coletor Contínuo** suporta:
- Câmera integrada (`CameraX + ML Kit`);
- **Leitores externos de código de barras HID (Bluetooth/USB)** via captura de `Key.Enter` / `Key.NumPadEnter` (`onPreviewKeyEvent`) e `ImeAction.Done`;
- Opção de **registro automático** ao bipar bens válidos da base local para conferência em alta velocidade.

---

## 10. Configuração de Ambiente via `.env` e Hardening de Segurança

### Fluxo de Variáveis de Ambiente (`.env` → `AppEnvConfig`)
A task Gradle `generateAppEnvConfig` em [`composeApp/build.gradle.kts`](../composeApp/build.gradle.kts) resolve as chaves na seguinte ordem de prioridade:

1. **Parâmetro Gradle CLI** (CI/CD):
   ```powershell
   .\gradlew.bat :composeApp:assembleRelease -PenvFile=.env.prod
   # ou sobrescrevendo uma variável específica:
   .\gradlew.bat :composeApp:assembleDebug -PEPATRIMONIO_API_BASE_URL=http://192.168.15.3:8080/api/v1/
   ```
2. **Variável de ambiente do sistema operacional** (`EPATRIMONIO_API_BASE_URL`, `EPATRIMONIO_TILES_BASE_URL`, `EPATRIMONIO_ENV_NAME`).
3. **Arquivo `.env`** na raiz do projeto (ignorado no Git).
4. **Arquivo `.env.example`** na raiz (versionado no Git como padrão seguro).

O código gerado (`AppEnvConfig`) alimenta `ServerConfigRepository` como valor padrão inicial e de reset, preservando a possibilidade de alteração dinâmica na tela **Servidor API**.

### Hardening de Release
- **Tráfego de Rede**:
  - `release` (`composeApp/src/androidMain/res/xml/network_security_config.xml`): `cleartextTrafficPermitted="false"` (apenas HTTPS com CAs do sistema).
  - `debug` (`composeApp/src/debug/res/xml/network_security_config.xml`): `cleartextTrafficPermitted="true"` para desenvolvimento com Docker/emulador (`10.0.2.2`) e LAN.
- **Minificação e Ofuscação**:
  - `isMinifyEnabled = true` e `isShrinkResources = true` ativos no `buildType("release")`, com regras específicas em [`composeApp/proguard-rules.pro`](../composeApp/proguard-rules.pro) para `kotlinx.serialization` (`data.model` e `data.remote`), Ktor e SQLDelight.

---

## 11. Estratégia de Compose Previews em KMP (`commonMain` vs `androidMain`)

### Separação de Responsabilidades
- **Telas *stateless* em `commonMain`**: cada tela expõe um composable `*Content(...)` desacoplado de `ViewModel` e de dependências de plataforma, permitindo reutilização em testes e previews.
- **Catálogo oficial de Previews em `androidMain`**: todos os previews completos (Celular `PIXEL_7`, Tablet `PIXEL_TABLET`, tema Claro e Escuro) ficam centralizados em [`composeApp/src/androidMain/kotlin/br/gov/mt/saude/cuiaba/e_patrimonio/previews/ScreenPreviews.kt`](../composeApp/src/androidMain/kotlin/br/gov/mt/saude/cuiaba/e_patrimonio/previews/ScreenPreviews.kt), utilizando a anotação nativa `androidx.compose.ui.tooling.preview.Preview`.
- **Por que evitar depender apenas de `@Preview` em `commonMain`**: no Android Studio, o source set `commonMain` (que usa `org.jetbrains.compose.ui.tooling.preview.Preview`) é mapeado como um módulo separado do artefato Android principal, o que frequentemente impede a renderização direta no painel *Design/Split* do LayoutLib.

### Diagnóstico de `Render problem` / `Out of date` no Android Studio
Após refatorações de assinaturas de composables ou upgrades de toolchain (ex.: AGP `8.x → 9.5.3` / Kotlin `2.1.x → 2.2.10`), o painel de Preview pode exibir `Out of date` e falhar com `Render problem` (`java.lang.NoSuchMethodError` em métodos de telas como `PendingSyncChip`, `HomeScreen`, `PatrimonioScreenContent`, `BaixaScreenContent` ou `TransferenciaScreenContent`), mesmo quando o build Gradle (`:composeApp:assembleDebug`) está 100% verde.

- **Causa raiz**: o *Fast Preview / Live Edit* do Android Studio mantém overlays compilados em cache temporário (`%LOCALAPPDATA%\Temp\overlay*` no Windows) sobrepondo o bytecode atualizado de `composeApp/build/tmp/kotlin-classes/debug/`. Builds disparados externamente não invalidam esses overlays em memória.
- **Procedimento padrão de recuperação**:
  1. Executar **Build → Make Project** (`Ctrl + F9`) diretamente no Android Studio;
  2. Clicar em **Build & Refresh** (`Ctrl + Shift + F5`) na barra do painel de Preview;
  3. Abrir [`ScreenPreviews.kt`](../composeApp/src/androidMain/kotlin/br/gov/mt/saude/cuiaba/e_patrimonio/previews/ScreenPreviews.kt) no modo **Split/Design**;
  4. Se o overlay antigo ainda permanecer carregado na sessão, executar **File → Invalidate Caches → Restart**.
