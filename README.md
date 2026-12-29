# e-Patrimônio MT — App Tablet & Mobile (Android & iOS — Kotlin Multiplatform)

Aplicativo multiplataforma (**Android** e **iOS**) de controle, inventário e gestão patrimonial do **Governo do Estado de Mato Grosso**, desenvolvido em **Kotlin Multiplatform (KMP)** e **Compose Multiplatform (Material 3)** com arquitetura **offline-first**, autenticação **JWT + RBAC**, captura de **GPS (SRID 4326)**, **fotos (CameraX)** e **mapas vetoriais MapLibre Native** integrados à API REST v1 (`/api/v1/**`).

---

## Sumário

- [Visão Geral & Funcionalidades](#visão-geral--funcionalidades)
- [Arquitetura & Stack Tecnológica](#arquitetura--stack-tecnológica) *(detalhes completos em [`docs/ARQUITETURA.md`](docs/ARQUITETURA.md))*
- [Estrutura do Projeto](#estrutura-do-projeto)
- [Configuração via `.env` (Sem Hardcode no Código)](#configuração-via-env-sem-hardcode-no-código)
- [Regras de Negócio & Segurança](#regras-de-negócio--segurança)
- [Contrato da API REST v1 (Backend Spring Boot 4.x)](#contrato-da-api-rest-v1-backend-spring-boot-4x)
- [Banco de Dados Local (SQLDelight v2)](#banco-de-dados-local-sqldelight-v2)
- [Como Compilar, Testar e Executar](#como-compilar-testar-e-executar)
- [Ambiente Android Studio (Dicas e Solução de Problemas)](#ambiente-android-studio-dicas-e-solução-de-problemas)
- [Configuração do Servidor, Tiles Martin e Modo Offline](#configuração-do-servidor-tiles-martin-e-modo-offline)
- [Registro de Alterações](#registro-de-alterações)

---

## Visão Geral & Funcionalidades

- **Identidade Visual Governo de Mato Grosso**:
  - Paleta institucional oficial (Light e Dark Mode Material 3): Azul Institucional (`#1B3281`), Verde MT (`#007D3E`), Amarelo Ouro (`#FFC72C`), Brasão de Mato Grosso (`brasao_mt.png`) e barra tricolor da bandeira.
  - Splash nativa Android 12+ (`values-v31/themes.xml`) integrada à `SplashScreen` multiplataforma e suporte Edge-to-Edge.
- **UX Adaptativa Tablet-First (`Compact` / `Medium` / `Expanded`)**:
  - `PermanentNavigationDrawer` em telas `>= 840dp` (tablets em paisagem), `NavigationRail` + drawer expansível em telas `600dp–839dp`, e `ModalNavigationDrawer` em celulares.
  - Layout **2-pane (`MasterDetailLayout`)** em Patrimônio e Inventário, além da barra global de conectividade e pendências (`ConnectivitySyncBanner`).
- **Autenticação JWT + Refresh Token + RBAC**:
  - Login por CPF (11 dígitos) e senha em `POST /api/v1/auth/login`, rotação automática de `refreshToken` protegida por `Mutex`, armazenamento cifrado em `EncryptedSharedPreferences` (Android) / Keychain (iOS) e **zero persistência de senha em texto puro**.
  - Decodificação multiplataforma do JWT (`JwtPayloadDecoder`), carregamento de permissões RBAC (`GET /api/v1/accounts/{userId}/permissoes`) e opção **Entrar em Modo Offline (Local)** para campo.
- **Gestão de Patrimônio (Master-Detail com 6 Abas)**:
  - Formulário completo com cascata institucional (`Ente → Unidade Gestora → Secretaria → Setor → Local`), catálogo (`Grupo → SubGrupo → Material`, `Marca → Modelo`), fornecedor e campos públicos Fase 8 (`contaPcasp`, `tipoIncorporacao`, `dataAquisicao`, `numeroEmpenho`, `notaFiscal`, `estadoConservacao`, `classificacaoInservibilidade`, `depreciavel`).
  - Abas dedicadas no detalhe do bem: **Dados**, **Mapa/GPS**, **Termos de Responsabilidade** (emitir/encerrar), **Transferências**, **Depreciação (NBC TSP 07)** e **Baixa**.
  - Bloqueio automático de edição em bens já baixados e proteção contra exclusão física de bens sincronizados.
- **Georreferenciamento, Fotos & Mapas Vetoriais (MapLibre Native)**:
  - Validação SRID 4326, limites geográficos de Mato Grosso e cálculo Haversine (`GeoValidator`).
  - Captura de GPS via `FusedLocationProviderClient` (com fallback `LocationManager`) e captura fotográfica via CameraX com redimensionamento e compressão JPEG `<= 2 MB`.
  - Mapa vetorial nativo **MapLibre Android 13.8.1** consumindo tiles locais **Martin** (`mato-grosso.pmtiles`) com fallback automático OpenFreeMap, marcadores GeoJSON, rotas Origem → Destino e download de cache offline da região de Cuiabá/MT (`OfflineManager`).
- **Transferência Patrimonial**:
  - Fluxo `EM_TRANSITO` → `RECEBIDA` / `RECUSADA`, campo `motivo`, GPS de destino, mapa interativo de rota Origem → Destino e aba exclusiva **Em Trânsito** com ações de Receber e Recusar.
- **Baixa Patrimonial Formalizada**:
  - Suporte às 7 modalidades legais (`ALIENACAO_LEILAO`, `DOACAO`, `PERMUTA`, `INUTILIZACAO`, `EXTRAVIO_FURTO`, `SINISTRO`, `TRANSFERENCIA_EXTERNA`), `processoAdministrativo` obrigatório, `laudoAta` e `valorContabilBaixado`.
- **Inventário Físico-Financeiro (Modo Coletor Contínuo)**:
  - Gestão de campanhas por Unidade Gestora (`ABERTO`, `EM_ANDAMENTO`, `ENCERRADO`) com abertura, início e encerramento.
  - **Modo Coletor Contínuo**: leitura via câmera (CameraX + ML Kit) **e leitores externos HID Bluetooth/USB** (captura de `Enter`), opção de registro automático ao bipar bem encontrado, classificação em 1 toque (`ENCONTRADO`, `NAO_LOCALIZADO`, `OUTRO_SETOR`, `SEM_TOMBAMENTO`), foto/GPS opcionais, barra de progresso em tempo real e lista de pendentes na base.
- **Central de Sincronização e Pendências (`SyncCenterScreen`)**:
  - Arquitetura Outbox (`sync_queue`) com tratamento de conflitos de optimistic locking (`HTTP 409`), validações RFC 9457 (`HTTP 422`), opção de aceitar versão do servidor ou descartar pendência local.

---

## Arquitetura & Stack Tecnológica

Padrão **MVVM + Repository + Offline-First Outbox**, com código de UI, domínio, banco local e rede compartilhado em `commonMain` e integrações nativas via `expect`/`actual`.

| Camada | Tecnologia |
| --- | --- |
| Linguagem | Kotlin `2.1.10` (Kotlin Multiplatform) |
| Interface (UI) | Compose Multiplatform `1.7.3` + Material 3 |
| Navegação & Lifecycle | JetBrains Navigation Compose + Lifecycle ViewModel Compose |
| Assincronismo | Kotlinx Coroutines `1.10.1` & StateFlow |
| Rede (REST) | Ktor Client `3.0.3` (`OkHttp` Android / `Darwin` iOS) |
| Serialização JSON | Kotlinx Serialization JSON `1.8.0` (HAL `_embedded` + RFC 9457) |
| Banco Local (SQLite) | SQLDelight `2.0.2` (`e_patrimonio_v2.db`) |
| Segurança de Sessão | AndroidX Security Crypto `1.1.0` (`EncryptedSharedPreferences`) / Keychain |
| Scanner & Câmera | CameraX `1.4.1` + ML Kit Barcode `17.3.0` (Android) / AVFoundation (iOS) |
| Localização & Mapas | Play Services Location `21.3.0` + MapLibre Android SDK `13.8.1` |
| Testes | `kotlin.test` (`commonTest`) — 15 testes unitários |

---

## Estrutura do Projeto

```text
e-patrimonio/
├── .env                              # Configuração local (ignorado no Git)
├── .env.example                      # Modelo documentado de variáveis de ambiente
├── build.gradle.kts
├── settings.gradle.kts
├── gradle/
│   └── libs.versions.toml
├── docs/
│   ├── PLANO_TABLET.md               # Plano diretor das Fases 0–7
│   └── ARQUITETURA.md                # Documentação completa de arquitetura, fluxos e tecnologias
├── composeApp/
│   ├── build.gradle.kts              # Targets Android/iOS, task generateAppEnvConfig (.env), R8 release, SQLDelight
│   ├── proguard-rules.pro            # Regras R8/ProGuard para Serialization, Ktor, SQLDelight
│   └── src/
│       ├── commonMain/
│       │   ├── composeResources/drawable/   # brasao_mt.png + ícones do app
│       │   ├── sqldelight/.../EPatrimonio.sq # Schema v2 (20 tabelas + sync_queue + inventário)
│       │   └── kotlin/br/gov/mt/saude/cuiaba/e_patrimonio/
│       │       ├── App.kt
│       │       ├── di/AppContainer.kt
│       │       ├── platform/PlatformExpects.kt
│       │       ├── domain/
│       │       │   ├── geo/GeoValidator.kt
│       │       │   ├── model/DomainModels.kt
│       │       │   └── validation/CpfCnpjValidator.kt
│       │       ├── data/
│       │       │   ├── local/DbMappers.kt
│       │       │   ├── model/Entities.kt
│       │       │   ├── remote/{ApiDtos,EPatrimonioApiClient,JwtPayloadDecoder}.kt
│       │       │   └── repository/{Auth,Patrimonio,ServerConfig,Sync}Repository.kt
│       │       └── ui/                      # theme, components, navigation, splash, login, home,
│       │                                    # patrimonio, inventario, transferencia, baixa,
│       │                                    # cadastro, sync, main
│       ├── commonTest/                      # CpfCnpjValidatorTest, ApiParsersAndJwtTest, GeoAndRbacTest
│       ├── androidMain/                     # MainActivity, PlatformActuals, PlatformGeoAndMap,
│       │                                    # CameraX/ML Kit, res/xml/network_security_config.xml (HTTPS)
│       │                                    # e previews/ScreenPreviews.kt (Light/Dark Phone & Tablet)
│       ├── debug/res/xml/                   # network_security_config.xml (cleartext apenas em debug)
│       └── iosMain/                         # MainViewController, NativeSqliteDriver, Darwin, AVFoundation
└── iosApp/                                  # Host Xcode/SwiftUI
```

---

## Configuração via `.env` (Sem Hardcode no Código)

As URLs padrão da API v1 e do servidor de tiles Martin **não ficam fixas no código Kotlin**: elas são geradas automaticamente em tempo de build pela task `generateAppEnvConfig` (`AppEnvConfig.kt` em `commonMain`) a partir do arquivo `.env` na raiz do projeto.

1. Copie `.env.example` para `.env` (já ignorado no `.gitignore`) e ajuste conforme seu ambiente:
   ```dotenv
   EPATRIMONIO_ENV_NAME=dev
   EPATRIMONIO_API_BASE_URL=http://10.0.2.2:8080/api/v1/
   EPATRIMONIO_TILES_BASE_URL=http://10.0.2.2:3000
   ```
2. Para compilar apontando para outro ambiente (ex.: homologação ou produção em CI/CD):
   ```powershell
   .\gradlew.bat :composeApp:assembleRelease -PenvFile=.env.prod
   # ou sobrescrevendo via parâmetro CLI:
   .\gradlew.bat :composeApp:assembleDebug -PEPATRIMONIO_API_BASE_URL=http://192.168.15.3:8080/api/v1/
   ```
3. Para explicação detalhada da arquitetura, diagramas de fluxo (JWT, Outbox, ER do SQLite) e justificativa de cada tecnologia, consulte [`docs/ARQUITETURA.md`](docs/ARQUITETURA.md).

---

## Regras de Negócio & Segurança

- **Zero senha em texto puro**: A tabela local `usuario` não armazena senha; apenas o perfil do usuário autenticado e os tokens JWT cifrados em `SecureTokenStorage`.
- **Auditoria no servidor**: Payloads de Transferência e Baixa não enviam `usuarioId` manual (o backend identifica o operador a partir do Bearer JWT).
- **Optimistic Locking (`version`)**: Toda atualização envia `version`; conflitos `HTTP 409` são registrados na tabela `sync_queue` para resolução guiada na Central de Sincronização.
- **Imutabilidade pós-baixa**: Bens com `statusbaixa = 1` ficam em modo somente leitura.
- **Segurança de rede por buildType**:
  - `release`: `cleartextTrafficPermitted="false"` (`src/androidMain/res/xml/network_security_config.xml`), `isMinifyEnabled = true`, `isShrinkResources = true`.
  - `debug`: `cleartextTrafficPermitted="true"` (`src/debug/res/xml/network_security_config.xml`) para desenvolvimento com emulador (`10.0.2.2`) e servidores em LAN.

---

## Contrato da API REST v1 (Backend Spring Boot 4.x)

URLs padrão (editáveis em tempo de execução no app):
- **API v1**: `http://10.0.2.2:8080/api/v1/`
- **Servidor de Tiles Martin**: `http://10.0.2.2:3000`

Principais grupos de endpoints integrados em `EPatrimonioApiClient.kt`:
- **Autenticação & RBAC**: `POST auth/login`, `POST auth/refresh`, `POST auth/logout`, `GET accounts/{id}`, `GET accounts/{id}/permissoes`.
- **Organização & Catálogo**: `patrimonio/entes`, `patrimonio/entes/{id}/unidades-gestoras`, `catalogo/{secretarias,setores,locais,grupos,subgrupos,materiais,marcas,modelos,fornecedores}`.
- **Patrimônio, Fotos & Geo**: `patrimonio/bens`, `PUT patrimonio/bens/{id}/foto`, `PATCH catalogo/locais/{id}/coordenada`.
- **Termos, Transferências, Baixas & Depreciação**: `patrimonio/termos`, `patrimonio/transferencias` (`receber`/`recusar`), `patrimonio/baixas`, `patrimonio/depreciacao/{parametros,bens/{id}}`.
- **Inventário Físico-Financeiro**: `patrimonio/inventarios` (`iniciar`, `encerrar`, `itens`).

Todas as coleções utilizam `HalCollectionParser` (suporte transparente a `_embedded` HATEOAS e array JSON) e tratamento de erros RFC 9457 (`ProblemDetailDto` / `ApiException`).

---

## Banco de Dados Local (SQLDelight v2)

Arquivo de banco: `e_patrimonio_v2.db` (`composeApp/src/commonMain/sqldelight/.../EPatrimonio.sq`).

Tabelas principais:
- `usuario` (UUID `idusuario`, sem campo de senha), `permissao_usuario`
- `ente`, `unidade_gestora`, `secretaria`, `setor`, `local` (com `latitude`/`longitude`)
- `grupo`, `subgrupo`, `material`, `marca`, `modelo`, `fornecedor`
- `patrimonio` (com campos Fase 8, `version`, `foto_base64`, `latitude`/`longitude`)
- `termo_responsabilidade`, `baixa`, `transferencia` (com `situacao`, `motivo`, GPS origem/destino)
- `inventario_anual`, `inventario_item`, `sync_queue`

---

## Como Compilar, Testar e Executar

### Pré-requisitos
- **JDK 17**
- **Android Studio** (Android SDK 35; `minSdk = 24`, `targetSdk = 35`)
- Para **iOS**: **macOS** com **Xcode 15+**

### Android (Windows / macOS / Linux)

```powershell
.\gradlew.bat :composeApp:compileCommonMainKotlinMetadata :composeApp:assembleDebug :composeApp:testDebugUnitTest
```

APK debug gerado em:
```text
composeApp/build/outputs/apk/debug/composeApp-debug.apk
```

Instalar no tablet/dispositivo conectado via USB:
```powershell
.\gradlew.bat :composeApp:installDebug
```

---

## Ambiente Android Studio (Dicas e Solução de Problemas)

### 1. Erro de versão de JVM do Gradle (`Gradle 8.13` vs `JDK 25`)
Configure o Gradle JDK para **JDK 17** (ou **JDK 21**) em **File → Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK**.

### 2. Emulador preso na lateral (*Running Devices*)
Desmarque **File → Settings → Tools → Emulator → `Launch in the Running Devices tool window`** para abrir o tablet em janela independente.

### 3. Mouse e teclado no Emulador Tablet Android 15 (API 35)
Para manter mouse + teclado físico do PC + teclado virtual funcionando simultaneamente em AVDs Pixel Tablet:
```powershell
adb shell settings put secure stylus_handwriting_enabled 0
adb shell settings put secure show_ime_with_hard_keyboard 1
```

### 4. Compose Previews (Light & Dark — Celular e Tablet) e `Render problem` / `Out of date`
- **Onde abrir os previews oficiais**: em projetos **Kotlin Multiplatform (KMP)** no Android Studio, os previews em `commonMain` (`org.jetbrains.compose.ui.tooling.preview.Preview`) têm suporte limitado no painel *Design/Split*. Por isso, todos os previews completos (Celular, Tablet, Claro e Escuro) das 14 telas ficam centralizados em `composeApp/src/androidMain/kotlin/br/gov/mt/saude/cuiaba/e_patrimonio/previews/ScreenPreviews.kt` usando `@Preview` nativo do Android (`androidx.compose.ui.tooling.preview.Preview`).
- **Se aparecer `Render problem` ou `Out of date` (ou `NoSuchMethodError` no preview)**:
  - Isso ocorre quando o **Fast Preview / Live Edit** do Android Studio mantém overlays antigos em cache (`%LOCALAPPDATA%\Temp\overlay*`) após alterações de assinatura de `@Composable` ou upgrade de Kotlin/AGP.
  - **Solução**:
    1. Execute **Build → Make Project** (`Ctrl + F9`) no Android Studio;
    2. No painel de Preview, clique em **Build & Refresh** (`Ctrl + Shift + F5`);
    3. Caso o cache da IDE persista, use **File → Invalidate Caches → Restart**.

### 5. Erro `Filename too long` ao executar `git add .` no Windows
O `.gitignore` na raiz já ignora `build/`, `.kotlin/`, `.idea/` e `.env` (evitando versionar arquivos `.dex` intermediários e segredos locais). Caso algum diretório de build tenha sido rastreado anteriormente, limpe apenas o índice com `git rm -r --cached composeApp/build .kotlin .idea` antes de commitar.

---

## Configuração do Servidor, Tiles Martin e Modo Offline

- Na tela de **Login** ou no menu lateral (**Configurar Servidor API**), é possível ajustar tanto a **URL base da API v1** quanto a **URL do servidor de tiles Martin** (`http://10.0.2.2:3000` por padrão no emulador).
- Na tela de Login, clique em **Entrar em Modo Offline (Local)** para operar integralmente com o SQLite local e sincronizar posteriormente na **Central de Sincronização**.

---

## Registro de Alterações

Consulte o histórico detalhado em [`CHANGELOG.md`](CHANGELOG.md).
