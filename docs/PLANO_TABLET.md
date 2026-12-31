# Plano de Evolução — Aplicativo Tablet e-Patrimônio (Kotlin Multiplatform / Android)

## 1. Contexto e Objetivo
Evoluir o aplicativo mobile/tablet **e-Patrimônio** já iniciado em `C:\projeto-android\e_patrimonio` (**Kotlin Multiplatform + Compose Multiplatform + SQLDelight + Ktor 3 + CameraX/ML Kit**) para:
1. **Adotar integralmente a identidade visual, cores e temas do Governo do Estado de Mato Grosso (MT)** — substituindo a paleta antiga verde da SMS Cuiabá (`#00A859` / `#FFF212`) em Compose Material 3 (Claro/Escuro) e recursos nativos Android (`colors.xml`, `themes.xml`, Splash Android 12+).
2. **Otimizar a interface para uso produtivo em Tablets** (layouts adaptativos `Compact / Medium / Expanded` com `NavigationRail`, `PermanentNavigationDrawer` e telas Master-Detail em paisagem/retrato).
3. **Migrar 100% da comunicação de rede** do antigo Back-End legado (`/mobile/validaUsuario/...`, `*/receberDadosTablet`) para o novo **Back-End Spring Boot 4.x / Java 25** (`C:\projeto-spring\e-patrimonio\gmontinny`, `/api/v1/**`), mantendo o modo **Offline-First** robusto para trabalho de campo.
4. **Incorporar as novas capacidades de campo:** Georreferenciamento via GPS do tablet (SRID 4326 / PostGIS), **Inventário Físico-Financeiro em campo** (leitura contínua de código de barras/QR), **Transferências com fluxo de aceite** (`EM_TRANSITO → RECEBIDA / RECUSADA`), **Termos de Responsabilidade**, **Baixa formalizada** e consulta de **Depreciação**.

- **Referências Obrigatórias para o Agente de IA:**
  - **Aplicativo Atual:** `C:\projeto-android\e_patrimonio` (módulo `composeApp`: `commonMain`, `androidMain`, `iosMain`).
  - **Back-End Oficial (`/api/v1`):** `C:\projeto-spring\e-patrimonio\gmontinny` (`docs\PLANO_MIGRACAO.md` e Swagger em `/swagger-ui.html`).
  - **Unidade Visual e Mapas Vetoriais com o Front-End Web:** `C:\projeto-angular\e-patrimonio\docs\PLANO_FRONTEND.md` (mesma paleta institucional do Governo de MT, `docs\brasao.png` e servidor vetorial OpenStreetMap de MT via **Martin** / `mato-grosso.pmtiles`).

---

## 2. Regras Inegociáveis para Agentes de IA (Guardrails)

1. **PROIBIÇÃO ABSOLUTA DE DOWNGRADE:**
   - **Nunca** realizar downgrade de versões já adotadas no projeto (`Kotlin 2.1.10+`, `AGP 8.13.2+`, `Compose Multiplatform 1.7.3+`, `Ktor 3.0.3+`, `SQLDelight 2.0.2+`, `CameraX 1.4.1+`, `compileSdk/targetSdk 35+`) sem **autorização explícita do programador responsável**.
   - Caso uma atualização ou biblioteca nova apresente conflito com Kotlin/KMP/Compose, interromper, reportar o erro exato e propor alternativa compatível antes de alterar versões.
2. **Preservar a Arquitetura KMP + Offline-First:**
   - Manter a lógica de domínio, rede, persistência SQLDelight e UI compartilhadas em `commonMain`, isolando recursos nativos (GPS, CameraX, armazenamento seguro de tokens, mapa nativo) via `expect/actual` em `androidMain` e `iosMain` sem quebrar a compilação dos alvos.
3. **Segurança e Zero Credenciais em Texto Claro:**
   - **Remover imediatamente** o endpoint legado `GET usuario/mobile/validaUsuario/{cpf}/{senha}` (que enviava senha na URL) e **nunca** persistir senha em texto claro na tabela SQLite local (`usuario.senusuario`).
   - Armazenar `accessToken` e `refreshToken` em armazenamento seguro da plataforma (Android Keystore / criptografia local em `androidMain`; Keychain em `iosMain`).
   - **Nunca** enviar `usuarioId` no payload de transferências/baixas (o Back-End extrai a autoria UUID exclusivamente do JWT).
4. **Integridade Patrimonial (Normas Públicas):**
   - **Nunca** oferecer exclusão física (`DELETE`) de bem patrimonial tombado sincronizado (usar apenas fluxo formal de **Baixa**).
   - Respeitar `version` (concorrência otimista) e tratar conflitos `409` sem sobrescrever dados do servidor silenciosamente.
5. **Mapas Vetoriais 100% Gratuitos (MapLibre Native) Integrados ao Servidor Martin de MT:**
   - **Proibido** utilizar SDKs pagos, com billing ou proprietários (Google Maps SDK pago, Mapbox proprietário com token).
   - Utilizar **MapLibre Native** (`maplibre-android` em `androidMain` e `MapLibre` em `iosMain`, encapsulado via `expect/actual`) consumindo o **mesmo servidor vetorial Martin (`mato-grosso.pmtiles`)** provisionado no Front-End (`C:\projeto-angular\e-patrimonio\docker-compose.yml` — `/tiles/mato-grosso/{z}/{x}/{y}`, com `glyphs` e nomes de cidades/bairros/ruas) e fallback gratuito **OpenFreeMap** (`https://tiles.openfreemap.org/styles/liberty`) quando online fora da intranet.
   - Suportar **cache/pacote offline de tiles vetoriais de MT** no dispositivo (`OfflineManager` do MapLibre ou `.pmtiles` local) para operação contínua em prédios/municípios sem sinal de internet.

---

## 3. Diagnóstico do Estado Atual (`C:\projeto-android\e_patrimonio`)

| Componente | Estado Atual no Projeto | Ação Necessária |
| :--- | :--- | :--- |
| **Stack KMP/Compose** | Kotlin `2.1.10`, AGP `8.13.2`, Compose MP `1.7.3`, Ktor `3.0.3`, SQLDelight `2.0.2`, CameraX `1.4.1`, ML Kit `17.3.0`, SDK `35`. | Manter atualizado (sem downgrade); adicionar localização GPS (`play-services-location` / `LocationManager` no `androidMain`) e suporte a mapa. |
| **Tema & Cores** | Paleta antiga verde SMS Cuiabá (`#00A859`, `#02924E`, `#FFF212`) em `Color.kt`, `Theme.kt`, `MainShell.kt` (`DrawerHeader` hardcoded), `colors.xml`, `themes.xml`, `values-v31/themes.xml`. | Substituir integralmente pela **Paleta Oficial do Governo do Estado de Mato Grosso** (Material 3 Light/Dark + Splash/System Bars). |
| **Layout Tablet** | `MainShell.kt` usa apenas `ModalNavigationDrawer` (fluxo de smartphone) e telas em coluna única. | Implementar navegação adaptativa por largura (`ModalNavigationDrawer` → `NavigationRail` → `PermanentNavigationDrawer`) e layouts Master-Detail (2 colunas) para tablets. |
| **API Client (`EPatrimonioApiClient.kt`)** | Aponta para endpoints legados (`/mobile/validaUsuario`, `/mobile/importar*`, `/receberDadosTablet`, `fornecedore`). | Reescrever para os contratos `/api/v1/**` do Back-End Spring Boot 4.x (JWT + Refresh, HAL/HATEOAS `_embedded`/`_links`, `ProblemDetail` RFC 9457). |
| **SQLDelight (`EPatrimonio.sq`)** | Sem `version`, `usuario.idusuario` como `INTEGER` (e salvando `senusuario`), sem coordenadas GPS, sem `ente`/`unidade_gestora`, sem `inventario`, sem `termo_responsabilidade` e sem campos públicos (Fase 8). | Evoluir schema (com migração limpa), trocar `usuario_id` para `TEXT` (UUID), remover senha local, adicionar `version`, coordenadas, outbox de sincronização e novas tabelas. |
| **Funcionalidades de Campo** | Home, Patrimônio, Cadastros (Grupo/Subgrupo/Material/Marca/Modelo), Baixa simples, Transferência simples, Scanner Barcode. | Evoluir com **GPS automático**, **Inventário Anual em campo**, **Aceite/Recusa de Transferência**, **Termo de Responsabilidade**, **Baixa formalizada** e **Consulta de Depreciação**. |

---

## 4. Diretrizes de Identidade Visual e UX para Tablet

### 4.1 Paleta Oficial — Governo do Estado de Mato Grosso (Material 3)
Alinhada 100% com o Front-End Web ([PLANO_FRONTEND.md](file:///C:/projeto-angular/e-patrimonio/docs/PLANO_FRONTEND.md)) e o Manual de Identidade Visual do Governo de MT (GCOM / Pantone 2758C + cores da bandeira de MT):

| Token Material 3 | Papel Visual (Governo de MT) | Light Mode (Hex) | Dark Mode (Hex) | Uso no App Tablet |
| :--- | :--- | :--- | :--- | :--- |
| `primary` | **Azul Institucional MT** *(GCOM / Pantone 2758C)* | `#1B3281` | `#B5C4FF` | TopAppBar, PermanentDrawer header, botões principais, FAB de scanner, abas ativas. |
| `onPrimary` | Texto sobre Azul MT | `#FFFFFF` | `#081A57` | Ícones e rótulos sobre superfícies primárias. |
| `primaryContainer` | Azul Institucional Suave | `#DCE2FF` | `#122460` | Item selecionado no NavigationRail/Drawer, chips de filtro ativos, cards de destaque. |
| `onPrimaryContainer` | Texto sobre Container Azul | `#081A57` | `#DCE2FF` | Textos de alto contraste sobre containers primários. |
| `secondary` | **Verde Mato Grosso** *(Bandeira MT)* | `#008B47` | `#66DB9B` | Ações secundárias, badges de bem `ATIVO` / sincronizado / conferido no inventário. |
| `onSecondary` | Texto sobre Verde MT | `#FFFFFF` | `#00391B` | Rótulos e ícones em badges de sucesso/ativo. |
| `secondaryContainer` | Verde Suave Institucional | `#C8F2DA` | `#005228` | Indicadores de sincronização em dia, status `ENCONTRADO` no inventário. |
| `tertiary` | **Amarelo / Dourado MT** *(Estrela da Bandeira MT)* | `#F2C200` | `#FFD84D` | Alertas, pendências de transmissão, transferências `EM_TRANSITO`, divergências de inventário. |
| `onTertiary` | **Grafite Institucional MT** *(Manual GCOM)* | `#231F20` | `#2B2100` | **Obrigatório texto escuro sobre amarelo** para garantir contraste WCAG AA. |
| `tertiaryContainer` | Dourado Suave | `#FFF2B3` | `#4D3C00` | Banners de modo offline e pendências de sincronização. |
| `background` / `surface` | Fundos Sóbríos Governamentais | `#F4F6FA` / `#FFFFFF` | `#0E1322` / `#171E31` | Fundo principal e painéis/cards de alta legibilidade sob luz intensa em campo. |
| `onBackground` / `onSurface` | **Grafite Institucional MT** | `#231F20` | `#E3E6F0` | Tipografia principal, tabelas, etiquetas e formulários. |
| `surfaceVariant` | Cinza Azulado Neutro | `#E9EEF7` | `#222B42` | Campos de busca, cabeçalhos de seções, separadores e painéis laterais. |
| `error` | Vermelho Semântico | `#C62828` | `#FFB4AB` | Erros `ProblemDetail`, validações, baixas, recusas e falhas de sincronização. |

- **Arquivos a atualizar obrigatoriamente:**
  - `composeApp/src/commonMain/.../ui/theme/Color.kt` (substituir `BrandGreenPrimary` etc. por tokens `MtBluePrimary`, `MtGreenSecondary`, `MtGoldTertiary`, `MtGraphite`, etc.).
  - `composeApp/src/commonMain/.../ui/theme/Theme.kt` (estruturar `InstitutionalPalette` tendo **Governo de MT** como padrão e pronto para Multi-UF; configurar Light + Dark `ColorScheme`).
  - `composeApp/src/commonMain/.../ui/main/MainShell.kt`, `SplashScreen.kt`, `LoginScreen.kt`, `HomeScreen.kt` e `CommonComponents.kt` (remover qualquer referência direta a cores antigas e usar exclusivamente `MaterialTheme.colorScheme.*`).
  - `composeApp/src/androidMain/res/values/colors.xml`, `themes.xml`, `values-v31/themes.xml` (Splash Screen nativa Android 12+ em `#1B3281`, Edge-to-Edge com `enableEdgeToEdge()` e status bar harmonizada).
  - `composeApp/src/androidMain/res/values/strings.xml`, `composeApp/src/commonMain/composeResources/drawable/` e cabeçalhos institucionais (incorporar o **Brasão Oficial do Estado de Mato Grosso** — referência `C:\projeto-angular\e-patrimonio\docs\brasao.png` — na Splash, tela de Login e `DrawerHeader`, com identificação **e-Patrimônio — Governo do Estado de Mato Grosso**).

### 4.2 Design Adaptativo para Tablets (Material 3 Window Size Classes)
- **Breakpoints obrigatórios no `MainShell`:**
  - **Compact (`< 600.dp` — Celular):** `ModalNavigationDrawer` + layout em coluna única.
  - **Medium (`600.dp..839.dp` — Tablet Retrato):** `NavigationRail` lateral fixa com ícones/labels + botão destacado de Scanner + área principal ampla.
  - **Expanded (`>= 840.dp` — Tablet Paisagem):** `PermanentNavigationDrawer` lateral fixa com cabeçalho institucional MT (`#1B3281`, avatar, usuário, Ente/UG ativa e badge de pendências) + **Layout 2 Painéis (Master-Detail)** nas telas de Patrimônio, Transferências, Baixas, Inventário e Cadastros.
- **Ergonomia de Campo em Tablet:**
  - Alvos de toque mínimos de `48.dp`, tipografia legível em ambientes iluminados, atalho rápido para **Leitor de Código de Barras / QR Code** na barra superior e suporte nativo a leitores Bluetooth/USB (teclado HID + `Enter` automático no campo de patrimônio).
  - Barra persistente discreta de **Status de Conectividade & Sincronização** (Online / Offline + quantidade de pendências na fila).

---

## 5. Integração com o Back-End Spring Boot 4.x (`/api/v1`) e Estratégia Offline-First

### 5.1 Autenticação JWT + Refresh Token + RBAC
- **Login:** `POST /api/v1/auth/login` com `{ "cpf": "...", "password": "..." }` → `{ accessToken, refreshToken, _links }`.
- **Refresh Automático:** Interceptor/plugin Ktor que, ao receber `401 Unauthorized`, executa `POST /api/v1/auth/refresh` de forma serializada (Mutex) e repete a requisição; se o refresh falhar, preserva os dados locais offline e solicita nova autenticação sem apagar pendências do usuário.
- **Logout:** `POST /api/v1/auth/logout` (revoga no Redis/Back-End) e limpa tokens seguros locais (alertando antes se existirem pendências locais não transmitidas).
- **Permissões RBAC:** Consultar `/api/v1/accounts/{userId}` e `/api/v1/accounts/{userId}/permissoes`, armazenar em cache local no SQLDelight e controlar visibilidade de menus e botões (`CREATE`, `READ`, `UPDATE`, `DELETE`).
- **Modo Offline Seguro:** Somente permitir acesso offline após ao menos um login autenticado válido (ou mediante modo contingência controlado), sem armazenar senha em texto plano.

### 5.2 Consumo de HAL/HATEOAS e Erros RFC 9457 (`ProblemDetail`)
- Criar wrappers `@Serializable` reutilizáveis em `data/remote/`:
  - `HalCollectionDto<T>` (`_embedded`, `_links`) e `ProblemDetailDto` (`type`, `title`, `status`, `detail`, `campos`).
- Traduzir `401`, `403`, `404`, `409` (`conflito-versao` / `ja-cadastrado`), `422` (`campos` / `operacao-invalida`) e `429` (`Retry-After`) em mensagens claras e acionáveis na UI.

### 5.3 Mapeamento de Endpoints da API (`/api/v1`) para o Tablet
- **Identidade:** `POST /api/v1/auth/login`, `/refresh`, `/logout`, `/forgot-password` *(Fase 16)*; `GET /api/v1/accounts/{id}`, `GET /api/v1/accounts/{id}/permissoes`.
- **Paginação e Rastreamento (`Fase 16`):** Suportar leitura paginada (`PagedModel`: `?page=&size=`) na sincronização incremental do `SyncRepository` (evitando estourar memória do tablet em bases com milhares de bens) e enviar/registrar `X-Correlation-Id` nos erros de sincronização na `sync_queue`.
- **Organização & Catálogos (Fronteira Web × Tablet):**
  - **Somente leitura (`GET`) no tablet** *(governança exclusiva do Front-End Web para preservar o organograma oficial e evitar duplicidades contábeis/TCE)*: `GET /api/v1/patrimonio/entes`, `GET /api/v1/patrimonio/entes/{enteId}/unidades-gestoras`, `GET /api/v1/catalogo/{secretarias,setores,locais,fornecedores}`. **Não criar telas de cadastro/edição de Secretaria, Setor, Local, Fornecedor, Ente ou UG no tablet.**
  - **Georreferenciamento em campo de `Local` já existente:** `PATCH /api/v1/catalogo/locais/{id}/coordenada` (permite apenas atualizar a coordenada GPS de um local oficial previamente cadastrado no Web).
  - **Catálogos auxiliares editáveis no tablet (condicionados à permissão RBAC `catalogo:CREATE/UPDATE`):** `GET/POST/PUT /api/v1/catalogo/{grupos,subgrupos,materiais,marcas,modelos}`.
- **Patrimônio & Operações de Campo:**
  - `GET/POST/PUT /api/v1/patrimonio/bens` (incluindo campos públicos Fase 8 e coordenadas iniciais).
  - `PUT/GET/DELETE /api/v1/patrimonio/bens/{id}/imagem` e `PUT/GET /api/v1/accounts/{id}/imagem` (upload `multipart/form-data` e download autenticado de fotos armazenadas no **Silo / `pgsty/silo`** pelo Back-End).
  - `POST/GET/DELETE /api/v1/patrimonio/bens/{id}/anexos` e `GET .../anexos/{anexoId}/download` (anexos PDF/fotos adicionais do bem armazenados no **Silo**).
  - `GET/POST /api/v1/patrimonio/bens/{bemId}/transferencias` + `PATCH .../{transferenciaId}/receber?version=` e `/recusar?version=` (com coordenadas destino via GPS e motivo).
  - `GET/POST /api/v1/patrimonio/bens/{bemId}/termos` + `PATCH .../vigente/encerrar`.
  - `GET/POST /api/v1/patrimonio/bens/{bemId}/baixa` (`modalidade`, `processoAdministrativo`, `laudoAta`, `valorContabilBaixado`).
  - `GET /api/v1/patrimonio/bens/{bemId}/depreciacao/{parametros,historico,simulacao}` e `GET /api/v1/patrimonio/bens/{bemId}/ajustes-valor` (consulta de depreciação, reavaliações e impairments na ficha do bem).
  - `GET /api/v1/patrimonio/imoveis`, `GET /api/v1/patrimonio/imoveis/geojson`, `GET /api/v1/patrimonio/imoveis/{bemId}/sobreposicoes` (consulta de bens imóveis, polígonos `MultiPolygon` no mapa vetorial e vistoria fundiária em campo).
  - `GET/POST /api/v1/patrimonio/inventarios`, `PATCH /{id}/iniciar`, `PATCH /{id}/encerrar`, `GET/POST /{id}/itens` (conferência *in loco*).
  - Consultas espaciais PostGIS (Fase 11 do Back-End): busca de bens próximos por raio/coordenada.

### 5.4 Sincronização Offline-First com Outbox e Resolução de Conflitos (`409`)
- **Nunca descartar dados pendentes:** Durante a sincronização (`Baixar do Servidor`), atualizar tabelas espelho preservando registros marcados na fila local de pendências (`sync_queue` / `sync_status = PENDING | CONFLICT | ERROR`).
- **Ordem determinística de transmissão:**
  1. Cadastros auxiliares criados/atualizados offline (`grupos → subgrupos → materiais`, `marcas → modelos`) e atualizações de coordenada GPS de locais existentes (`PATCH /locais/{id}/coordenada`). *(Secretarias, Setores, Fornecedores, Entes e UGs são apenas sincronizados via `GET` do servidor.)*
  2. Bens patrimoniais (criação/alteração com `version`).
  3. **Fotos e Anexos de Bens (Silo S3):** Upload `multipart/form-data` das imagens/PDFs pendentes (`PUT /bens/{id}/imagem` e `POST /bens/{id}/anexos`) a partir dos arquivos salvos no armazenamento privado do tablet (**nunca** trafegar Base64 em JSON nem armazenar binário/Base64 no SQLite).
  4. Transferências (criação e aceite/recusa com `version`) e Termos de Responsabilidade.
  5. Itens de Inventário conferidos em campo.
  6. Baixas patrimoniais formalizadas.
- **Resolução de Conflitos (`409 Conflict` / `422`):** Registrar o erro no item da fila sem abortar o restante do lote e exibir tela **"Central de Sincronização e Pendências"** permitindo inspecionar o motivo, atualizar a versão do servidor ou reenviar.

---

## 6. Etapas Ordenadas de Execução (Roadmap para Agentes)

> **Instrução ao Agente:** Execute as fases em ordem dentro de `C:\projeto-android\e_patrimonio`. Valide a compilação (`.\gradlew.bat :composeApp:assembleDebug testDebugUnitTest`) ao final de cada fase. **Nunca** faça downgrade de Kotlin, AGP, Compose Multiplatform, Ktor, SQLDelight ou SDK Android.

### Fase 0 — Auditoria do Projeto Atual e Validação de Build
- **Ações:**
  1. Verificar que `.\gradlew.bat :composeApp:assembleDebug testDebugUnitTest` compila e passa no estado atual.
  2. Inventariar todas as ocorrências de cores antigas (`BrandGreen*`, `BrandYellow*`, `#00A859`, `#02924E`, `#FFF212`) e referências legadas (`SMS Cuiabá`, `fornecedore`, `validaUsuario`, `senusuario`).
  3. Conferir os contratos atuais do Back-End em `C:\projeto-spring\e-patrimonio\gmontinny\src\main\java\br\com\gmontinny\ports\http\`.
- **Checkpoint:** Build atual verde e inventário completo de arquivos a migrar.

### Fase 1 — Identidade Visual Governo de MT + Layout Adaptativo para Tablet
- **Ações:**
  1. Atualizar `Color.kt` e `Theme.kt` com o Material 3 Light/Dark da **Paleta Oficial do Governo do Estado de Mato Grosso** (`#1B3281`, `#008B47`, `#F2C200`, `#231F20`, `#F4F6FA`, `#C62828`) e estrutura `InstitutionalPalette` preparada para Multi-UF.
  2. Atualizar `colors.xml`, `themes.xml`, `values-v31/themes.xml` (Splash Screen Android 12+ em `#1B3281`), `strings.xml` e `MainActivity.kt` (Edge-to-Edge com cores institucionais).
  3. Refatorar `SplashScreen`, `LoginScreen`, `HomeScreen`, `CommonComponents` e `DrawerHeader` removendo cores hardcoded antigas.
  4. Evoluir `MainShell.kt` com **Navegação Adaptativa para Tablet** (`ModalNavigationDrawer` < 600dp, `NavigationRail` 600–839dp, `PermanentNavigationDrawer` ≥ 840dp), barra de conectividade/pendências e suporte a **Master-Detail (2 painéis)** em paisagem.
- **Checkpoint:** App exibindo 100% do tema Governo de MT (Light e Dark), Splash nativa azul institucional e layout responsivo em tablet paisagem/retrato e smartphone.

### Fase 2 — Camada de Rede v1 (JWT/Refresh + HAL + ProblemDetail) e Segurança Local
- **Ações:**
  1. Criar `SecureTokenStorage` via `expect/actual` (armazenamento criptografado em `androidMain` e Keychain em `iosMain`) removendo armazenamento de senha em texto claro.
  2. Criar modelos `HalCollectionDto`, `ProblemDetailDto` e DTOs alinhados aos endpoints `/api/v1/**` do Back-End.
  3. Reescrever `EPatrimonioApiClient` com Ktor 3 + Bearer JWT + Refresh Token automático com `Mutex` (tratamento de `401`, `403`, `409`, `422`, `429`).
  4. Reescrever `AuthRepository` e `LoginViewModel` para `POST /api/v1/auth/login`, `/refresh`, `/logout`, carregamento de perfil/permissões RBAC e controle de acesso por recurso.
- **Checkpoint:** Login real contra o Back-End Spring Boot 4.x (sem senha na URL), renovação automática de token, logout revogando sessão e menu filtrado por permissões.

### Fase 3 — Evolução do SQLDelight (Offline-First) e Motor de Sincronização (Outbox)
- **Ações:**
  1. Atualizar `EPatrimonio.sq`, `Entities.kt`, `DbMappers.kt` e `DomainModels.kt`:
     - `usuario.idusuario` para `TEXT` (UUID), removendo `senusuario`.
     - Adicionar `version` em todas as entidades sincronizáveis.
     - Adicionar tabelas: `ente`, `unidade_gestora`, `termo_responsabilidade`, `inventario_anual`, `inventario_item`, `bem_anexo`, `bem_imovel` (com `geojson_poligono` em cache local para visualização offline de imóveis/terrenos), `ajuste_valor_contabil` (consulta offline), `permissao_usuario`, `sync_queue` (outbox com status e mensagem de erro).
     - **Mídia Offline-First (sem Base64 no SQLite):** Armazenar fotos comprimidas (JPEG/WebP ≤ 2 MB) e anexos capturados em campo em diretório privado do dispositivo (`PlatformFileStorage` via `expect/actual`: `filesDir/media/` no Android e `Application Support/media/` no iOS), guardando no SQLDelight apenas `local_file_path`, `remote_object_key`, `sha256` e `media_sync_status` (`PENDING_UPLOAD | SYNCED | ERROR`).
     - Adicionar colunas de coordenadas (`latitude`, `longitude`) em `local`, `patrimonio` e `transferencia`, colunas `sigla TEXT` e `unidade_gestora_id INTEGER` (somente leitura sincronizadas via `GET`, fechando a cascata offline `Ente → UG → Secretaria → Setor → Local`) em `secretaria` para exibição compacta `SIGLA - Nome` nos seletores/filtros do tablet, e campos públicos Fase 8 em `patrimonio`, `transferencia` e `baixa`.
  2. Reescrever `SyncRepository` para sincronizar com `/api/v1/**` preservando pendências locais, respeitando ordem de dependências e registrando falhas `409`/`422` por item na `sync_queue`.
  3. Criar tela **"Central de Sincronização"** (progresso por etapa, lista de pendências, visualização de conflitos `409` e retry individual/em lote).
- **Checkpoint:** Sincronização bidirecional funcionando com o Back-End real sem perda de dados offline e com tratamento visível de conflitos de versão.

### Fase 4 — GPS Nativo, Georreferenciamento, MapLibre Vetorial (Martin MT) e Captura de Foto (Campo)
- **Ações:**
  1. Implementar `PlatformLocationProvider` via `expect/actual` (`FusedLocationProviderClient` / `LocationManager` + permissões runtime no `androidMain`; `CLLocationManager` no `iosMain`), validando `SRID 4326` e exibindo precisão (em metros) na UI.
  2. Implementar captura de foto de bem via CameraX com compressão automática (JPEG/WebP ≤ 2 MB), persistência em arquivo local (`PlatformFileStorage`, sem Base64 no SQLite), preview na ficha do bem e upload `multipart/form-data` via Ktor (`submitFormWithBinaryData`) para `PUT /api/v1/patrimonio/bens/{id}/imagem` (armazenado no **Silo / `pgsty/silo`** pelo Back-End) e `POST /api/v1/patrimonio/bens/{id}/anexos` (fotos adicionais/documentos), com cache local autenticado para visualização offline.
  3. Integrar GPS na alocação/edição de `BemPatrimonial`, no georreferenciamento de `Local` (`PATCH /api/v1/catalogo/locais/{id}/coordenada`) e na `Transferencia` (origem/destino).
  4. Implementar componente de **Mapa Vetorial Nativo (`PlatformMapView`)** usando **MapLibre Native** (`maplibre-android` / `MapLibre` iOS, 100% gratuito) apontando para o **servidor de tiles vetoriais Martin de MT** configurável no `ServerConfigDialog` (URL do servidor de tiles + estilo MT com nomes de ruas/cidades), com fallback gratuito **OpenFreeMap** e cache offline de região/tiles para trabalho de campo:
     - **Seleção de ponto com confirmação explícita (UX Touch/Tablet):** combinar botão **"Capturar GPS Atual"** com ajuste fino via **pino central fixo (mira) / arrasto do mapa**; ao mover o mapa, exibir barra inferior com a nova `latitude`/`longitude` (6 casas decimais, SRID 4326) e botões **"Confirmar Localização"** (atribuindo ao `Local` via `PATCH /coordenada`, ao `Bem` ou à `Transferência`) e **"Cancelar / Restaurar"**.
     - Exibir ponto atual do bem/local, bens próximos, rota Origem → Destino das transferências e **camadas de polígonos `MultiPolygon` GeoJSON dos bens imóveis** com captura de vértices via caminhamento GPS em vistorias fundiárias.
- **Checkpoint:** Tablet captura coordenadas GPS reais, valida faixa `[-90,90]` / `[-180,180]`, georreferencia locais/bens/transferências e exibe tudo no mapa vetorial MapLibre conectado ao Martin de MT (inclusive com cache offline).

### Fase 5 — Evolução das Telas de Patrimônio, Transferências, Termos, Baixa e Depreciação
- **Ações:**
  1. **Patrimônio (`PatrimonioScreen` — Master-Detail em Tablet):**
     - Atualizar formulário com seletores em cascata (`Ente → UG → Secretaria → Setor → Local`, `Grupo → Subgrupo → Material`, `Marca → Modelo`, `Fornecedor`), campos públicos (`contaPcasp`, `tipoIncorporacao`, `dataAquisicao`, `numeroEmpenho`, `notaFiscal`, `estadoConservacao`, `classificacaoInservibilidade`, `depreciavel`), botão scanner, GPS e foto.
     - Ficha detalhada com abas: *Dados* (com foto do bem sincronizada via **Silo**), *Anexos* (fotos adicionais/documentos PDF), *Localização/Mapa*, *Transferências*, *Termos*, *Depreciação & Ajustes* (consulta de parâmetros, valor líquido, histórico e eventos de **Reavaliação / Impairment NBC TSP 07**) e *Baixa*.
     - Bloquear exclusão física de bens tombados e bloquear edição quando `statusBaixa == true`.
  5. **Vistoria de Bens Imóveis (Nova Tela / Modo Campo):**
     - Consultar imóveis cadastrados (matrícula, CAR, SIGEF, situação fundiária, área geodésica), visualizar o polígono `MultiPolygon` no **MapLibre Native** em campo (inclusive offline) com a posição GPS atual do vistoriador dentro/fora da gleba, registrar fotos georreferenciadas da vistoria como anexos (`FOTO_ADICIONAL` via **Silo**) e consultar alertas de sobreposição espacial.
  2. **Transferências (`TransferenciaScreen`):**
     - Adicionar campo `motivo`, captura de GPS destino, remoção de `usuarioId` manual e aba/filtro de **Transferências Pendentes (`EM_TRANSITO`)** com ações **Receber** e **Recusar** (`PATCH .../receber` e `/recusar`).
  3. **Termos de Responsabilidade (Nova Tela / Aba):**
     - Consultar termo vigente e histórico do bem, emitir novo termo vinculando servidor guardião e encerrar termo vigente.
  4. **Baixa Patrimonial (`BaixaScreen`):**
     - Adicionar seleção de `modalidade`, `processoAdministrativo`, `laudoAta`, `valorContabilBaixado` e confirmação reforçada antes de registrar.
- **Checkpoint:** Ciclo operacional completo do bem patrimonial executável online e offline no tablet com layout Master-Detail.

### Fase 6 — Módulo de Inventário Físico-Financeiro em Campo (Modo Coletor Tablet)
- **Ações:**
  1. Adicionar seção **Inventário** em `AppSection` e no menu adaptativo do `MainShell`.
  2. Implementar listagem/seleção de inventários por Unidade Gestora (`ABERTO`, `EM_ANDAMENTO`, `ENCERRADO`), iniciar/encerrar campanha (conforme permissão).
  3. Implementar **Modo Conferência Rápida em Campo:**
     - Leitura contínua via CameraX + ML Kit (ou leitor externo Bluetooth/USB) para bipar plaquetas em sequência.
     - Classificação ágil (`ENCONTRADO`, `NAO_LOCALIZADO`, `OUTRO_SETOR`, `SEM_TOMBAMENTO`), observação, captura opcional de GPS/foto e barra de progresso em tempo real.
     - Persistência imediata no SQLDelight (offline) + transmissão em lote para `POST /api/v1/patrimonio/inventarios/{id}/itens`.
- **Checkpoint:** Equipe de comissão consegue realizar inventário completo offline em um prédio/setor usando o tablet e transmitir todas as conferências ao retornar à rede.

### Fase 7 — Testes, Performance, Hardening e Empacotamento Release
- **Ações:**
  1. Escrever testes unitários em `commonTest` cobrindo: parsers HAL/ProblemDetail, lógica de refresh token, validadores (`CPF/CNPJ`, `SRID 4326`), motor de sincronização/outbox e ViewModels principais.
  2. Validar UI em emuladores/dispositivos **Tablet 10"+ (paisagem e retrato)** e **Smartphone**, em **Light Mode e Dark Mode**, verificando contraste WCAG AA nas cores do Governo de MT.
  3. Configurar assinatura de release, ProGuard/R8 (`isMinifyEnabled = true` com regras preservando kotlinx.serialization/Ktor/SQLDelight), `network_security_config.xml` permitindo HTTPS estrito em produção e cleartext apenas em debug.
  4. Confirmar **zero downgrades** em todo o `libs.versions.toml` e `build.gradle.kts`.

---

## 7. Checklist de Aceite por Tela / Feature (Autoavaliação do Agente)
Antes de considerar qualquer tela ou entrega concluída, o agente deve verificar:
- [ ] Utiliza exclusivamente os tokens de cor do **Governo do Estado de Mato Grosso** (`#1B3281`, `#008B47`, `#F2C200`, `#231F20`, contraste WCAG AA em Light e Dark Mode) sem resíduos do verde antigo da SMS Cuiabá?
- [ ] Adapta-se corretamente para **Tablet (paisagem e retrato)** com `NavigationRail`/`PermanentNavigationDrawer` e layout Master-Detail sem cortar elementos?
- [ ] Comunica-se exclusivamente com os endpoints `/api/v1/**` do Back-End (JWT + Refresh automático, HAL/HATEOAS e `ProblemDetail` RFC 9457), sem endpoints legados nem senha na URL/banco local?
- [ ] Funciona em modo **Offline-First** via SQLDelight com controle de `version` e fila de sincronização sem perda de dados locais?
- [ ] Respeita as permissões RBAC do usuário, mantém `Ente`, `Unidade Gestora`, `Secretaria`, `Setor`, `Fornecedor` e criação/edição cadastral de `Local` como **somente leitura** no tablet (permitindo apenas `PATCH /coordenada` em local existente), e não permite exclusão física (`DELETE`) de bem tombado?
- [ ] Para operações georreferenciadas (alocação, local, transferência, inventário), captura e valida coordenadas GPS `SRID 4326` e exibe mapa vetorial **MapLibre Native** integrado ao servidor **Martin de MT** (com suporte a cache offline / fallback gratuito OpenFreeMap, sem SDK pago)?
- [ ] Para **fotos de bens, avatares e anexos**, persiste arquivos comprimidos (≤ 2 MB) no armazenamento local do dispositivo (sem Base64 no SQLite) e sincroniza via `multipart/form-data` com o Back-End/**Silo (`pgsty/silo`)** com cache autenticado offline?
- [ ] Para **bens imóveis e ajustes contábeis (Fase 15)**, exibe histórico de reavaliação/impairment na ficha do bem e renderiza polígonos GeoJSON (`MultiPolygon`) no MapLibre Native com suporte a vistoria fundiária em campo?
- [ ] Mantém **Kotlin 2.1.x+ / KMP / Compose Multiplatform / AGP 8.13+ / SDK 35+** sem nenhum downgrade e compila com testes passando?
