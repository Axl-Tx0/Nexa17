package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.NexaTextStyleCatalog
import com.example.domain.model.SubtitleFont
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.TextBackdropStyle
import com.example.domain.model.TextFillStyle
import com.example.domain.model.TextStyleCategory
import com.example.domain.model.TextStyleTemplate
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaElectricBlue
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaPureWhite
import com.example.ui.theme.NexaSurfaceBorder
import com.example.ui.theme.NexaSurfaceElevated
import com.example.ui.theme.NexaVoidBlack

/**
 * High-performance searchable browser & full-screen virtualized gallery for NEXA17's
 * 1,050+ distinct studio text styles. Loads font families lazily per visible card so scrolling
 * remains silky smooth.
 */
private enum class SpecialCatalogFilter {
    NONE, FAVORITES, RECENTS
}

@Composable
fun TextStyleCatalogBrowser(
    currentStyle: SubtitleStyle,
    onSelectTemplate: (TextStyleTemplate) -> Unit,
    favoriteStyleIds: List<String> = emptyList(),
    recentStyleIds: List<String> = emptyList(),
    onToggleFavorite: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf<TextStyleCategory?>(null) }
    var specialFilter by remember { mutableStateOf(SpecialCatalogFilter.NONE) }
    var searchQuery by remember { mutableStateOf("") }
    var activeTemplateId by remember { mutableStateOf<String?>(null) }
    var showFullGallery by remember { mutableStateOf(false) }

    val favoriteSet = remember(favoriteStyleIds) { favoriteStyleIds.toSet() }
    val stylesById = remember { NexaTextStyleCatalog.allStyles.associateBy { it.id } }

    val filteredStyles = remember(selectedCategory, specialFilter, searchQuery, favoriteStyleIds, recentStyleIds) {
        val basePool = when (specialFilter) {
            SpecialCatalogFilter.FAVORITES -> favoriteStyleIds.mapNotNull { stylesById[it] }
            SpecialCatalogFilter.RECENTS -> recentStyleIds.mapNotNull { stylesById[it] }
            SpecialCatalogFilter.NONE -> NexaTextStyleCatalog.search("", selectedCategory)
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            basePool
        } else {
            basePool.filter { tpl ->
                tpl.name.lowercase().contains(q) ||
                    tpl.category.label.lowercase().contains(q) ||
                    tpl.style.font.label.lowercase().contains(q) ||
                    tpl.style.animation.label.lowercase().contains(q) ||
                    tpl.style.textFillStyle.label.lowercase().contains(q) ||
                    tpl.style.backdropStyle.label.lowercase().contains(q)
            }
        }
    }

    val fontFamilyCache = remember { mutableMapOf<SubtitleFont, FontFamily>() }
    val resolveFontFamily: (SubtitleFont) -> FontFamily = remember {
        { font -> fontFamilyCache.getOrPut(font) { FontFamily(Font(font.fontRes)) } }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("text_style_catalog_browser")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Catálogo Pro (${NexaTextStyleCatalog.allStyles.size} estilos)",
                    style = MaterialTheme.typography.titleSmall,
                    color = NexaPureWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${filteredStyles.size} visibles · 67 fuentes · 36 efectos",
                    style = MaterialTheme.typography.labelSmall,
                    color = NexaBrightCyan
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = {
                        val pool = filteredStyles.ifEmpty { NexaTextStyleCatalog.allStyles }
                        val randomTpl = pool.random()
                        activeTemplateId = randomTpl.id
                        onSelectTemplate(randomTpl)
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("catalog_random_style_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Estilo aleatorio",
                        tint = NexaBrightCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Azar", color = NexaBrightCyan, fontSize = 12.sp)
                }
                TextButton(
                    onClick = { showFullGallery = true },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("catalog_open_gallery_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = "Abrir galería completa",
                        tint = NexaPureWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Galería", color = NexaPureWhite, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        CatalogSearchAndCategoryBar(
            searchQuery = searchQuery,
            onSearchChange = { searchQuery = it },
            selectedCategory = selectedCategory,
            specialFilter = specialFilter,
            favoritesCount = favoriteStyleIds.size,
            recentsCount = recentStyleIds.size,
            onSelectAll = {
                specialFilter = SpecialCatalogFilter.NONE
                selectedCategory = null
            },
            onSelectSpecial = { filter ->
                if (specialFilter == filter) {
                    specialFilter = SpecialCatalogFilter.NONE
                } else {
                    specialFilter = filter
                    selectedCategory = null
                }
            },
            onSelectCategory = { cat ->
                specialFilter = SpecialCatalogFilter.NONE
                selectedCategory = cat
            }
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredStyles.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NexaSurfaceElevated)
                    .border(1.dp, NexaSurfaceBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp)
            ) {
                val emptyText = when {
                    searchQuery.isNotBlank() -> "Sin resultados para \"$searchQuery\""
                    specialFilter == SpecialCatalogFilter.FAVORITES -> "Toca ★ en cualquier estilo para guardarlo en Favoritos"
                    specialFilter == SpecialCatalogFilter.RECENTS -> "Aún no has aplicado estilos recientes"
                    else -> "Sin estilos en esta categoría"
                }
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = NexaIceGray
                )
            }
        } else {
            LazyHorizontalGrid(
                rows = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(228.dp)
                    .testTag("catalog_styles_grid")
            ) {
                items(filteredStyles, key = { it.id }) { template ->
                    val isSelected = activeTemplateId == template.id || (
                        activeTemplateId == null &&
                            currentStyle.font == template.style.font &&
                            currentStyle.animation == template.style.animation &&
                            currentStyle.primaryColorArgb == template.style.primaryColorArgb &&
                            currentStyle.highlightColorArgb == template.style.highlightColorArgb &&
                            currentStyle.textFillStyle == template.style.textFillStyle
                        )

                    CatalogStyleMiniCard(
                        template = template,
                        fontFamily = resolveFontFamily(template.style.font),
                        selected = isSelected,
                        isFavorite = template.id in favoriteSet,
                        onToggleFavorite = { onToggleFavorite(template.id) },
                        onClick = {
                            activeTemplateId = template.id
                            onSelectTemplate(template)
                        },
                        modifier = Modifier.width(136.dp)
                    )
                }
            }
        }
    }

    // Full-screen virtualized 3-column gallery dialog for effortless browsing of all 1,050+ styles
    if (showFullGallery) {
        Dialog(
            onDismissRequest = { showFullGallery = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = NexaVoidBlack,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("catalog_full_gallery_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Galería NEXA17 (${filteredStyles.size} / ${NexaTextStyleCatalog.allStyles.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = NexaPureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Toca cualquier estilo para aplicarlo en vivo",
                                style = MaterialTheme.typography.bodySmall,
                                color = NexaIceGray
                            )
                        }
                        IconButton(
                            onClick = { showFullGallery = false },
                            modifier = Modifier.testTag("catalog_close_gallery_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cerrar galería",
                                tint = NexaPureWhite
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    CatalogSearchAndCategoryBar(
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        selectedCategory = selectedCategory,
                        specialFilter = specialFilter,
                        favoritesCount = favoriteStyleIds.size,
                        recentsCount = recentStyleIds.size,
                        onSelectAll = {
                            specialFilter = SpecialCatalogFilter.NONE
                            selectedCategory = null
                        },
                        onSelectSpecial = { filter ->
                            if (specialFilter == filter) {
                                specialFilter = SpecialCatalogFilter.NONE
                            } else {
                                specialFilter = filter
                                selectedCategory = null
                            }
                        },
                        onSelectCategory = { cat ->
                            specialFilter = SpecialCatalogFilter.NONE
                            selectedCategory = cat
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredStyles, key = { "dlg_${it.id}" }) { template ->
                            CatalogStyleMiniCard(
                                template = template,
                                fontFamily = resolveFontFamily(template.style.font),
                                selected = activeTemplateId == template.id,
                                isFavorite = template.id in favoriteSet,
                                onToggleFavorite = { onToggleFavorite(template.id) },
                                onClick = {
                                    activeTemplateId = template.id
                                    onSelectTemplate(template)
                                    showFullGallery = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(114.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogSearchAndCategoryBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedCategory: TextStyleCategory?,
    specialFilter: SpecialCatalogFilter,
    favoritesCount: Int,
    recentsCount: Int,
    onSelectAll: () -> Unit,
    onSelectSpecial: (SpecialCatalogFilter) -> Unit,
    onSelectCategory: (TextStyleCategory?) -> Unit
) {
    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchChange,
        singleLine = true,
        placeholder = {
            Text(
                text = "Buscar entre ${NexaTextStyleCatalog.allStyles.size} estilos (fuego, oro, glitch, galaxia, terror...)",
                color = NexaIceGray.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 12.sp
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Buscar estilos",
                tint = NexaBrightCyan,
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = if (searchQuery.isNotEmpty()) {
            {
                IconButton(onClick = { onSearchChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Limpiar búsqueda",
                        tint = NexaIceGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            null
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NexaBrightCyan,
            unfocusedBorderColor = NexaSurfaceBorder,
            focusedTextColor = NexaPureWhite,
            unfocusedTextColor = NexaPureWhite,
            cursorColor = NexaBrightCyan,
            focusedContainerColor = Color(0xFF070C18),
            unfocusedContainerColor = Color(0xFF070C18)
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("catalog_search_input")
    )

    Spacer(modifier = Modifier.height(8.dp))

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            FilterChip(
                selected = specialFilter == SpecialCatalogFilter.NONE && selectedCategory == null,
                onClick = onSelectAll,
                label = { Text("Todos (${NexaTextStyleCatalog.allStyles.size})", fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NexaElectricBlue,
                    selectedLabelColor = NexaPureWhite
                ),
                modifier = Modifier.testTag("catalog_cat_ALL")
            )
        }
        item {
            FilterChip(
                selected = specialFilter == SpecialCatalogFilter.FAVORITES,
                onClick = { onSelectSpecial(SpecialCatalogFilter.FAVORITES) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFFACC15),
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = { Text("Favoritos ($favoritesCount)", fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NexaElectricBlue,
                    selectedLabelColor = NexaPureWhite
                ),
                modifier = Modifier.testTag("catalog_cat_FAVORITES")
            )
        }
        item {
            FilterChip(
                selected = specialFilter == SpecialCatalogFilter.RECENTS,
                onClick = { onSelectSpecial(SpecialCatalogFilter.RECENTS) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = { Text("Recientes ($recentsCount)", fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NexaElectricBlue,
                    selectedLabelColor = NexaPureWhite,
                    selectedLeadingIconColor = NexaPureWhite
                ),
                modifier = Modifier.testTag("catalog_cat_RECENTS")
            )
        }
        items(TextStyleCategory.entries) { cat ->
            val count = remember(cat) { NexaTextStyleCatalog.byCategory(cat).size }
            FilterChip(
                selected = specialFilter == SpecialCatalogFilter.NONE && selectedCategory == cat,
                onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                label = { Text("${cat.label} ($count)", fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NexaElectricBlue,
                    selectedLabelColor = NexaPureWhite
                ),
                modifier = Modifier.testTag("catalog_cat_${cat.name}")
            )
        }
    }
}

@Composable
private fun CatalogStyleMiniCard(
    template: TextStyleTemplate,
    fontFamily: FontFamily,
    selected: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = Color(template.previewAccentArgb)
    val secondaryAccent = Color(template.style.accentColorArgb)
    val primaryColor = Color(template.style.primaryColorArgb)
    val sampleText = if (template.style.uppercase) "NEXA" else "Nexa"
    val previewSizeSp = when (template.style.font) {
        SubtitleFont.PRESS_START_2P -> 11.sp
        SubtitleFont.SILKSCREEN, SubtitleFont.RUBIK_MONO_ONE, SubtitleFont.ROCK_SALT, SubtitleFont.SYNCOPATE -> 13.sp
        SubtitleFont.GREAT_VIBES, SubtitleFont.SACRAMENTO, SubtitleFont.DANCING_SCRIPT, SubtitleFont.PACIFICO -> 21.sp
        else -> 18.sp
    }

    val textBrush = when (template.style.textFillStyle) {
        TextFillStyle.VERTICAL_GRADIENT, TextFillStyle.TRIPLE_GRADIENT, TextFillStyle.METALLIC_BEVEL ->
            Brush.verticalGradient(listOf(primaryColor, accentColor, secondaryAccent))
        TextFillStyle.HORIZONTAL_GRADIENT, TextFillStyle.DIAGONAL_GRADIENT ->
            Brush.linearGradient(listOf(primaryColor, accentColor, secondaryAccent))
        else -> null
    }

    val isHollow = template.style.textFillStyle == TextFillStyle.HOLLOW_STROKE
    val hasPillBackdrop = template.style.backdropStyle != TextBackdropStyle.NONE

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        accentColor.copy(alpha = if (selected) 0.30f else 0.15f),
                        Color(0xFF070C18)
                    )
                )
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) NexaBrightCyan else accentColor.copy(alpha = 0.42f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .testTag("catalog_style_${template.id}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 7.dp)
        ) {
            if (template.style.isInvertedBoldActive) {
                InvertedBoldAnimatedThumbnail(
                    selected = selected,
                    onClick = onClick,
                    compact = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .then(
                            if (hasPillBackdrop) {
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(accentColor.copy(alpha = 0.14f))
                                    .border(0.8.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Text(
                        text = sampleText,
                        style = if (textBrush != null && !isHollow) {
                            TextStyle(
                                fontFamily = fontFamily,
                                fontSize = previewSizeSp,
                                brush = textBrush,
                                letterSpacing = (template.style.letterSpacingEm * 10f).sp,
                                shadow = Shadow(
                                    color = accentColor,
                                    offset = if (template.style.extrude3dDepthDp > 1f) Offset(2f, 2f) else Offset.Zero,
                                    blurRadius = 12f
                                )
                            )
                        } else {
                            TextStyle(
                                fontFamily = fontFamily,
                                fontSize = previewSizeSp,
                                color = if (isHollow) accentColor else primaryColor,
                                letterSpacing = (template.style.letterSpacingEm * 10f).sp,
                                shadow = Shadow(
                                    color = accentColor,
                                    offset = if (template.style.extrude3dDepthDp > 1f) Offset(2.5f, 2.5f) else Offset.Zero,
                                    blurRadius = if (isHollow) 16f else 12f
                                )
                            )
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.graphicsLayer {
                            rotationZ = template.style.skewX * 22f
                        }
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = template.name,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = NexaPureWhite,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = template.style.animation.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = accentColor.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Top-right favorite star toggle button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(3.dp)
                .size(24.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(onClick = onToggleFavorite)
                .testTag("catalog_fav_${template.id}")
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                contentDescription = if (isFavorite) "Quitar de favoritos" else "Guardar en favoritos",
                tint = if (isFavorite) Color(0xFFFACC15) else NexaIceGray.copy(alpha = 0.78f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
