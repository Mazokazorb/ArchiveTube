package com.mazokazorb.archivetube.model

enum class AppThemeMode(val label: String) {
    DARK("Escuro (Padrão)"),
    OLED("OLED (Preto Puro)"),
    LIGHT("Claro")
}

enum class AccentColorOption(val label: String, val hex: Long) {
    BLUE("Azul Clássico", 0xFF3EA6FF),
    RED("Vermelho Carmim", 0xFFFF4E45),
    GREEN("Verde Esmeralda", 0xFF22C55E),
    PURPLE("Roxo Neon", 0xFFA855F7),
    AMBER("Laranja Âmbar", 0xFFF59E0B),
    PINK("Rosa Coral", 0xFFEC4899),
    CYAN("Ciano", 0xFF06B6D4)
}

enum class StartTabOption(val label: String) {
    HOME("Início"),
    SUBSCRIPTIONS("Seguidos"),
    SEARCH("Buscar"),
    PROFILES("Perfis"),
    LIBRARY("Biblioteca")
}

enum class BufferPreset(
    val label: String,
    val description: String,
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val bufferForPlaybackMs: Int,
    val bufferForPlaybackAfterRebufferMs: Int
) {
    BALANCED("Padrão", "Equilíbrio entre início rápido e estabilidade (15s–50s)", 15_000, 50_000, 2_500, 5_000),
    FAST_START("Início Rápido", "Começa a tocar mais rápido (5s–25s)", 5_000, 25_000, 1_000, 2_000),
    TV_HIGH("Estável / TV", "Buffer grande para evitar travamentos em conexões lentas (30s–90s)", 30_000, 90_000, 5_000, 10_000),
    LOW_MEMORY("Econômico", "Usa menos RAM em TV Box antigas (10s–25s)", 10_000, 25_000, 2_500, 5_000)
}

enum class CardSizeOption(val label: String, val minDp: Int) {
    COMPACT("Compacto", 185),
    NORMAL("Normal", 230),
    LARGE("Grande (TV)", 290)
}

enum class FavoriteMethod(val id: Int, val label: String, val description: String) {
    ALL(0, "Todos os 4 Métodos", "Combina e remove duplicados dos 4 métodos"),
    COLLECTION_SEARCH(1, "1. Coleção fav-", "Busca oficial na coleção fav-<usuario>"),
    RSS_FEED(2, "2. Feed RSS", "Lê o feed XML dinâmico da coleção de favoritos"),
    DISCOVER_FAV(3, "3. Descoberta", "Procura coleções fav-* ligadas ao nome/criador"),
    PAGE_SCRAPE(4, "4. Página Pública", "Extrai itens direto da página HTML do perfil")
}

enum class SortOption(val apiValue: String, val label: String) {
    POPULAR("downloads desc", "Mais populares"),
    RECENT("publicdate desc", "Mais recentes"),
    ADDED("addeddate desc", "Recém-adicionados"),
    RATING("avg_rating desc", "Melhor avaliados"),
    TITLE("titleSorter asc", "Título (A–Z)")
}

enum class CollectionOption(val apiValue: String?, val label: String) {
    ALL(null, "Todas"),
    FEATURE_FILMS("feature_films", "Filmes"),
    CLASSIC_TV("classic_tv", "TV Clássica"),
    ANIMATION("animationandcartoons", "Animações"),
    PRELINGER("prelinger", "Documentários"),
    OPENSOURCE("opensource_movies", "Comunidade"),
    MUSIC_VIDEOS("music_videos", "Clipes & Música")
}

enum class MediaTypeFilter(val apiQuery: String, val label: String) {
    MOVIES("mediatype:(movies)", "Vídeos"),
    MOVIES_AND_DATA("(mediatype:(movies) OR mediatype:(data))", "Vídeos + Data"),
    DATA_ONLY("mediatype:(data)", "Apenas Data"),
    ALL("(mediatype:(movies) OR mediatype:(data) OR mediatype:(audio))", "Tudo (Vídeo/Data/Áudio)")
}

enum class FormatFilter(val apiQuery: String?, val label: String) {
    ANY(null, "Qualquer formato"),
    MP4("format:(\"MPEG4\" OR \"h.264\" OR \"512Kb MPEG4\")", "MP4 / H.264"),
    MKV("format:(\"Matroska\")", "MKV"),
    WEBM("format:(\"WebM\")", "WebM"),
    AVI_MPG("format:(\"AVI\" OR \"MPEG2\" OR \"MPEG1\")", "AVI / MPEG")
}

enum class YearFilter(val label: String, val from: Int?, val to: Int?) {
    ANY("Qualquer ano", null, null),
    RECENT_2020("2020+", 2020, null),
    Y2010_2019("2010–2019", 2010, 2019),
    Y2000_2009("2000–2009", 2000, 2009),
    Y1990_1999("1990–1999", 1990, 1999),
    CLASSICS("< 1990", null, 1989)
}

enum class LanguageFilter(val apiValue: String?, val label: String) {
    ANY(null, "Qualquer idioma"),
    PT("Portuguese OR por", "Português"),
    EN("English OR eng", "Inglês"),
    ES("Spanish OR spa", "Espanhol"),
    FR("French OR fre", "Francês"),
    JA("Japanese OR jpn", "Japonês")
}

enum class PreferredQuality(val label: String) {
    BEST("Melhor disponível"),
    DATA_SAVER("Econômica (SD / 512kb)")
}

enum class ResizeModeOption(val label: String) {
    FIT("Ajustar (Padrão)"),
    ZOOM("Preencher (Zoom)"),
    FILL("Esticar (Tela cheia)")
}

enum class RotationOption(val label: String) {
    SENSOR("Livre (Sensor)"),
    LANDSCAPE("Paisagem automática"),
    PORTRAIT("Retrato")
}

data class SearchFilters(
    val query: String = "",
    val sort: SortOption = SortOption.POPULAR,
    val collection: CollectionOption = CollectionOption.ALL,
    val mediaType: MediaTypeFilter = MediaTypeFilter.MOVIES_AND_DATA,
    val formatFilter: FormatFilter = FormatFilter.ANY,
    val yearFilter: YearFilter = YearFilter.ANY,
    val language: LanguageFilter = LanguageFilter.ANY
)

data class ArchiveItem(
    val identifier: String,
    val title: String,
    val creator: String,
    val uploader: String = "",
    val year: String = "",
    val downloads: Long = 0L,
    val mediatype: String = "movies",
    val description: String = "",
    val collections: List<String> = emptyList(),
    val thumbnailUrl: String = "https://archive.org/services/img/$identifier"
)

data class VideoFile(
    val name: String,
    val extension: String,
    val label: String,
    val format: String,
    val sizeBytes: Long,
    val url: String
)

data class ItemMetadata(
    val identifier: String,
    val title: String,
    val creator: String,
    val uploader: String,
    val year: String,
    val description: String,
    val collections: List<String>,
    val files: List<VideoFile>
)

data class FollowedProfile(
    val key: String,
    val displayName: String,
    val creator: String,
    val uploader: String,
    val collections: List<String> = emptyList()
)

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val accentColor: AccentColorOption = AccentColorOption.BLUE,
    val startTab: StartTabOption = StartTabOption.HOME,
    val cardSize: CardSizeOption = CardSizeOption.NORMAL,
    val useListView: Boolean = false,
    val showCardBadges: Boolean = true,
    val tvFocusZoom: Boolean = true,
    val itemsPerPage: Int = 24,
    val hideSecondaryExtensions: Boolean = false,
    val includeDataInHome: Boolean = true,
    val skipSeconds: Int = 10,
    val skipIntroSeconds: Int = 0,
    val defaultSpeed: Float = 1.0f,
    val preferredQuality: PreferredQuality = PreferredQuality.BEST,
    val autoResume: Boolean = true,
    val showClockInPlayer: Boolean = true,
    val autoPlayNext: Boolean = true,
    val nextCountdownSeconds: Int = 3,
    val confirmOnPlayerExit: Boolean = false,
    val resizeMode: ResizeModeOption = ResizeModeOption.FIT,
    val keepScreenOn: Boolean = true,
    val hudTimeoutSeconds: Int = 4,
    val loopSingleVideo: Boolean = false,
    val screenRotation: RotationOption = RotationOption.SENSOR,
    val bufferPreset: BufferPreset = BufferPreset.BALANCED,
    val playerBrightness: Float = 1.0f
)

data class WatchHistoryEntry(
    val identifier: String,
    val title: String,
    val creator: String,
    val year: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long
)

data class CustomList(
    val id: String,
    val name: String,
    val items: List<ArchiveItem> = emptyList()
)
