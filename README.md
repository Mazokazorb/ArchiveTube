# ArchiveTube

> Um cliente **leve (~2,2 MB)**, rápido e **open-source** para explorar e assistir vídeos do **Internet Archive** em **Android TV, TV Box, Tablets e Celulares** (Android 5.0+).

O **ArchiveTube** nasceu para transformar o acervo audiovisual gigante do [Internet Archive](https://archive.org) — filmes em domínio público, TV clássica, animações, documentários, clipes e arquivos da comunidade — em uma experiência fluida de streaming feita sob medida tanto para o **controle remoto (D-Pad)** da TV quanto para o toque no celular.

---

## Por que o ArchiveTube?

- **Feito para TV e Mobile:** alterna automaticamente entre barra lateral (`NavigationRail`) em telas grandes/TV e barra inferior (`NavigationBar`) no celular, com destaque visual claro de foco D-Pad em cards, filtros, menus e controles do player.
- **Ultraleve e compatível:** APK Release otimizado com R8 de apenas **~2,2 MB**, compatível a partir do **Android 5.0 (API 21)** até o **Android 15**, com assinatura dupla V1+V2, `largeHeap` para TV Boxes modestas e suporte a dispositivos sem touchscreen ou Wi-Fi (Ethernet).
- **Zero rastreamento, 100% local:** seus favoritos, histórico, canais seguidos e pastas personalizadas ficam salvos no aparelho — com exportação/importação completa em JSON para migrar entre TV e celular.

---

## Principais Recursos

### Player Avançado (Media3 ExoPlayer)
- **Múltiplas faixas de áudio e legendas embutidas:** troque o idioma do áudio ou ative/desative legendas (SRT, ASS/SSA, VTT) diretamente em arquivos `.mkv`.
- **Navegação por capítulos:** leitura leve de capítulos Matroska (`.mkv` via EBML/HTTP Range) e ID3 diretamente no player, com botões de **Capítulo Anterior / Próximo** e lista completa com timestamps.
- **Controles de TV e conforto:**
  - Avanço/retrocesso configurável (`5s` a `30s`), botão de reiniciar vídeo e reprodução contínua com contagem regressiva.
  - Ajuste de velocidade (`0.25x` a `2.5x`), modo de tela (`Ajustar`, `Zoom`, `Esticar`), Loop e trava de controles.
  - **Brilho Noturno** (dimmer em camadas de 30% a 100%), **Temporizador de Sono** (`15m` a `60m`) e **Controle de Buffer** (`Padrão`, `Início Rápido`, `Estável / TV`, `Econômico`).

### Descoberta, Busca e Perfis
- **Busca avançada:** pesquise por título, criador, `@usuário` ou palavra-chave com filtros combináveis de **Ordenação**, **Coleção**, **Tipo de Mídia** (incluindo `mediatype: data`), **Formato** (`MP4`, `MKV`, `WebM`, `AVI/MPEG`), **Ano** e **Idioma**.
- **Perfis unificados:** digite `@usuário` ou criador uma única vez na barra superior e navegue direto entre **Uploads**, **Favoritos** (com 4 métodos combinados: coleção `fav-`, RSS, descoberta e página pública) e **Coleções**.
- **Detalhes do item organizados:** arquivos agrupados e separados por extensão (incluindo separação entre `.mp4` e `.ia.mp4`), com suporte à preferência de qualidade **Econômica (SD / 512kb)**.

### Biblioteca, Listas e Backup
- **4 abas na Biblioteca:** **Favoritos**, **Histórico** (com barra de progresso e retomada automática), **Perfis Seguidos** e **Listas / Pastas personalizadas** (criar, renomear, excluir e adicionar direto da tela do vídeo).
- **Backup em JSON:** exporte e importe favoritos, canais seguidos e listas personalizadas via arquivo `.json` ou copiando/colando o código.
- **Personalização completa:** temas **Escuro**, **OLED (Preto Puro)** e **Claro**, 7 cores de destaque, tamanho dos cards, modo Grade/Lista e escolha da aba inicial.

---

## Stack Técnica

- **Linguagem:** Kotlin
- **Interface:** Jetpack Compose + Material 3 (design responsivo TV/Tablet/Mobile)
- **Player:** AndroidX Media3 ExoPlayer `1.4.1`
- **Rede & Parsing:** OkHttp `4.12.0`, parser XML (RSS) e parser EBML próprio (`MkvChapterParser`) para capítulos Matroska sob demanda via `Range` HTTP
- **Persistência:** `SharedPreferences` com serialização JSON (`PreferencesStore`)

---

## Como Compilar

Requisitos: JDK 17 e Android SDK (Compile SDK 35, `minSdk 21`).

```bash
# Gerar APK Release otimizado (~2,2 MB)
gradle assembleRelease

# Ou gerar APK Debug
gradle assembleDebug
```

O APK compilado será gerado em:
`app/build/outputs/apk/release/app-release.apk`

---

## Licença

Distribuído sob a licença **MIT**. Veja o arquivo [LICENSE](LICENSE) para mais detalhes.
