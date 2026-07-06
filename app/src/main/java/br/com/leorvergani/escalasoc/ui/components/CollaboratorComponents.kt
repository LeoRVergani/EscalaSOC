package br.com.leorvergani.escalasoc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.SocOnPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated

@Composable
fun SelectedCollaboratorBadge(
    collaborator: String?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val name = collaborator.orEmpty().ifBlank { "Perfil" }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        CollaboratorAvatar(initials = name.initials(), modifier = Modifier.size(28.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            color = SocOnSurface,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (onClick != null) {
            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = SocOnSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun CollaboratorSelectorCard(
    collaborators: List<String>,
    selectedCollaborator: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    SocCard(modifier = modifier, borderColor = SocPrimary.copy(alpha = 0.30f)) {
        Text("Trocar analista", style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
        Row(verticalAlignment = Alignment.CenterVertically) {
            CollaboratorAvatar(initials = selectedCollaborator.initials(), modifier = Modifier.size(40.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(selectedCollaborator.orEmpty().ifBlank { "Nenhum analista selecionado" }, style = MaterialTheme.typography.titleMedium, color = SocOnSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("A seleção vale para Hoje, Escala, Alertas, Importar e Perfil.", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
            }
        }
        collaborators.chunked(3).forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { collaborator ->
                    CollaboratorChip(
                        text = collaborator,
                        selected = collaborator == selectedCollaborator,
                        onClick = { onSelect(collaborator) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun CollaboratorPickerDialog(
    collaborators: List<String>,
    selectedCollaborator: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SocSurface,
        titleContentColor = SocOnSurface,
        textContentColor = SocOnSurfaceVariant,
        title = { Text("Selecionar analista", style = MaterialTheme.typography.titleLarge, color = SocOnSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SocSurfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, SocPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        CollaboratorAvatar(initials = selectedCollaborator.initials(), modifier = Modifier.size(44.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Atual", style = MaterialTheme.typography.labelSmall, color = SocOnSurfaceVariant)
                            Text(selectedCollaborator.orEmpty().ifBlank { "Nenhum selecionado" }, style = MaterialTheme.typography.titleMedium, color = SocOnSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                collaborators.chunked(2).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { collaborator ->
                            CollaboratorChip(
                                text = collaborator,
                                selected = collaborator == selectedCollaborator,
                                onClick = { onSelect(collaborator) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar", color = SocPrimary) }
        }
    )
}

@Composable
fun CollaboratorChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (selected) SocPrimary else SocOnSurfaceVariant
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(PremiumShapes.chip)
            .background(if (selected) SocPrimary.copy(alpha = 0.18f) else SocSurfaceElevated.copy(alpha = 0.62f))
            .border(1.dp, if (selected) SocPrimary.copy(alpha = 0.55f) else SocOutline.copy(alpha = 0.38f), PremiumShapes.chip)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(text, color = color, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun CollaboratorAvatar(initials: String, modifier: Modifier = Modifier.size(26.dp)) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        SocPrimary.copy(alpha = 0.78f),
                        Color(0xFF1D4ED8).copy(alpha = 0.72f),
                        Color(0xFF6D28D9).copy(alpha = 0.56f)
                    )
                )
            )
            .border(1.dp, SocPrimary.copy(alpha = 0.24f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(initials.ifBlank { "AS" }, color = SocOnPrimary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}

private fun String?.initials(): String {
    val clean = this?.trim().orEmpty()
    if (clean.isBlank()) return "AS"
    val parts = clean.split('.', '_', '-', ' ').filter { it.isNotBlank() }
    return if (parts.size >= 2) {
        parts.take(2).joinToString("") { it.first().uppercaseChar().toString() }
    } else {
        clean.take(2).uppercase()
    }
}
