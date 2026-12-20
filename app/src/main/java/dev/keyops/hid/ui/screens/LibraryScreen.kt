package dev.keyops.hid.ui.screens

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
import androidx.compose.foundation.layout.height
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
import dev.keyops.hid.ui.components.TerminalTag
import dev.keyops.hid.ui.theme.LocalTerminalPalette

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
                item.description.lowercase().contains(q) ||
                item.category.code.lowercase().contains(q)
            matchesCat && matchesFav && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Search + New payload row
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
                    text = "grep>",
                    color = p.accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Spacer(Modifier.width(6.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "oobe, wifi, dism, linux, bios...",
                            color = p.textMuted.copy(alpha = 0.7f),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = p.textPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        ),
                        cursorBrush = SolidColor(p.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Text(
                        text = "[X]",
                        color = p.warning,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        modifier = Modifier.clickable { onSearchChange("") }
                    )
                }
            }

            TerminalActionButton(
                text = if (favoritesOnly) "★ FAV" else "☆ FAV",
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

        // Category filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            TerminalActionButton(
                text = "ALL(${scripts.size})",
                filled = selectedCategory == null,
                onClick = { onCategorySelect(null) }
            )
            ScriptCategory.entries.forEach { cat ->
                val count = scripts.count { it.category == cat }
                if (count > 0 || cat == ScriptCategory.CUSTOM) {
                    TerminalActionButton(
                        text = "${cat.code}($count)",
                        filled = selectedCategory == cat,
                        onClick = { onCategorySelect(cat) }
                    )
                }
            }
        }

        // Scripts list
        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, p.border, RoundedCornerShape(4.dp))
                    .background(p.panelBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "> 0 coincidencias en la biblioteca.\nPulsa [+ NUEVO] para crear un comando.",
                    color = p.textMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { it.id }) { script ->
                    val isSelected = script.id == selectedScriptId
                    ScriptCard(
                        script = script,
                        isSelected = isSelected,
                        compact = isCompactLandscape,
                        onSelect = { onSelectScript(script) },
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
}

@Composable
private fun ScriptCard(
    script: ScriptEntry,
    isSelected: Boolean,
    compact: Boolean,
    onSelect: () -> Unit,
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
            .background(if (isSelected) p.surfaceElevated else p.panelBg)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) p.accent else p.border,
                shape = RoundedCornerShape(4.dp)
            )
            .clickable(onClick = onSelect)
            .padding(if (compact) 8.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = if (script.favorite) "★" else "☆",
                    color = if (script.favorite) p.warning else p.textMuted,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clickable(onClick = onToggleFavorite)
                        .padding(end = 6.dp)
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
            Spacer(Modifier.width(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TerminalTag(text = script.targetOs.badge, color = p.accent)
                TerminalTag(text = script.mode.code, color = p.accentDim)
                if (script.requiresAdminHint) {
                    TerminalTag(text = "ADMIN", color = p.warning)
                }
            }
        }

        // Code block preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(3.dp))
                .background(p.voidBlack)
                .border(0.75.dp, p.border, RoundedCornerShape(3.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Text(
                text = script.payload,
                color = p.accent,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                maxLines = if (isSelected && !compact) 6 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if ((isSelected || !compact) && script.description.isNotBlank()) {
            Text(
                text = script.description,
                color = p.textMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                maxLines = if (isSelected) 3 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TerminalActionButton(
                text = "▶ INYECTAR",
                filled = true,
                onClick = onInject
            )
            TerminalActionButton(
                text = "TEST SIM",
                color = p.accentDim,
                onClick = onDryRun
            )
            TerminalActionButton(
                text = "EDITAR",
                color = p.textPrimary,
                onClick = onEdit
            )
            TerminalActionButton(
                text = "COPIAR",
                color = p.textMuted,
                onClick = onDuplicate
            )
            if (!script.isBuiltIn) {
                TerminalActionButton(
                    text = "DEL",
                    color = p.danger,
                    onClick = onDelete
                )
            }
        }
    }
}
