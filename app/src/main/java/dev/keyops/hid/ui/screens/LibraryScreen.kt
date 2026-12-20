package dev.keyops.hid.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keyops.hid.model.ScriptCategory
import dev.keyops.hid.model.ScriptEntry
import dev.keyops.hid.ui.components.TerminalActionButton
import dev.keyops.hid.ui.theme.LocalTerminalPalette

/**
 * Clean, uncluttered white-on-black command library.
 * Shows only title, command preview, and a 1-tap inject button; tap a row to expand actions.
 */
@Composable
fun LibraryScreen(
    scripts: List<ScriptEntry>,
    selectedScriptId: String?,
    searchQuery: String,
    selectedCategory: ScriptCategory?,
    favoritesOnly: Boolean,
    isCompactLandscape: Boolean,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (ScriptCategory?) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onSelectScript: (ScriptEntry) -> Unit,
    onInjectScript: (ScriptEntry) -> Unit,
    onDryRunScript: (ScriptEntry) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onNewScript: () -> Unit,
    onEditScript: (ScriptEntry) -> Unit,
    onDuplicateScript: (ScriptEntry) -> Unit,
    onDeleteScript: (ScriptEntry) -> Unit
) {
    val p = LocalTerminalPalette.current

    val filtered = remember(scripts, searchQuery, selectedCategory, favoritesOnly) {
        val q = searchQuery.trim().lowercase()
        scripts.filter { item ->
            val matchesCat = selectedCategory == null || item.category == selectedCategory
            val matchesFav = !favoritesOnly || item.favorite
            val matchesQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.payload.lowercase().contains(q) ||
                item.category.code.lowercase().contains(q)
            matchesCat && matchesFav && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.voidBlack)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(3.dp))
                    .background(p.panelBg)
                    .border(1.dp, p.border, RoundedCornerShape(3.dp))
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "/",
                    color = p.accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Spacer(Modifier.width(6.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "buscar comando...",
                            color = p.textMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = p.textPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        ),
                        cursorBrush = SolidColor(p.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Text(
                        text = "X",
                        color = p.textPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        modifier = Modifier.clickable { onSearchChange("") }
                    )
                }
            }

            TerminalActionButton(
                text = if (favoritesOnly) "★" else "☆",
                filled = favoritesOnly,
                color = p.warning,
                onClick = onToggleFavoritesOnly
            )

            TerminalActionButton(
                text = "+ NUEVO",
                filled = true,
                onClick = onNewScript
            )
        }

        // Category pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            TerminalActionButton(
                text = "ALL",
                filled = selectedCategory == null,
                onClick = { onCategorySelect(null) }
            )
            ScriptCategory.entries.forEach { cat ->
                if (scripts.any { it.category == cat } || cat == ScriptCategory.CUSTOM) {
                    TerminalActionButton(
                        text = cat.code,
                        filled = selectedCategory == cat,
                        onClick = { onCategorySelect(cat) }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            items(filtered, key = { it.id }) { script ->
                val expanded = script.id == selectedScriptId
                MinimalScriptRow(
                    script = script,
                    expanded = expanded,
                    compact = isCompactLandscape,
                    onToggleExpand = { onSelectScript(script) },
                    onInject = { onInjectScript(script) },
                    onDryRun = { onDryRunScript(script) },
                    onToggleFavorite = { onToggleFavorite(script.id) },
                    onEdit = { onEditScript(script) },
                    onDuplicate = { onDuplicateScript(script) },
                    onDelete = { onDeleteScript(script) }
                )
            }
        }
    }
}

@Composable
private fun MinimalScriptRow(
    script: ScriptEntry,
    expanded: Boolean,
    compact: Boolean,
    onToggleExpand: () -> Unit,
    onInject: () -> Unit,
    onDryRun: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val p = LocalTerminalPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(if (expanded) p.surfaceElevated else p.panelBg)
            .border(1.dp, if (expanded) p.accent else p.border, RoundedCornerShape(4.dp))
            .clickable(onClick = onToggleExpand)
            .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (script.favorite) "★ " else "",
                    color = p.warning,
                    fontSize = 12.sp
                )
                Text(
                    text = script.name,
                    color = p.textPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(8.dp))
            Text(
                text = "[${script.targetOs.badge}]",
                color = p.textMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(p.accent)
                    .clickable(onClick = onInject)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "▶",
                    color = p.voidBlack,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }

        // Single clean monospace command line (full when tapped)
        Text(
            text = script.payload,
            color = p.textPrimary.copy(alpha = 0.9f),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            maxLines = if (expanded) 8 else 1,
            overflow = TextOverflow.Ellipsis
        )

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (script.description.isNotBlank()) {
                    Text(
                        text = script.description,
                        color = p.textMuted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TerminalActionButton(text = "TEST SIM", color = p.textPrimary, onClick = onDryRun)
                    TerminalActionButton(
                        text = if (script.favorite) "★ QUITAR" else "☆ FAV",
                        color = p.warning,
                        onClick = onToggleFavorite
                    )
                    TerminalActionButton(text = "EDITAR", color = p.textPrimary, onClick = onEdit)
                    TerminalActionButton(text = "COPIAR", color = p.textMuted, onClick = onDuplicate)
                    if (!script.isBuiltIn) {
                        TerminalActionButton(text = "DEL", color = p.danger, onClick = onDelete)
                    }
                }
            }
        }
    }
}
