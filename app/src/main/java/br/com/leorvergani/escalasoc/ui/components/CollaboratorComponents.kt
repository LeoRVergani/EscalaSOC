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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.ui.theme.SocOnPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary

@Composable
fun SelectedCollaboratorBadge(
    collaborator: String?,
    modifier: Modifier = Modifier
) {
    val name = collaborator?.takeIf { it.isNotBlank() }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(SocPrimary.copy(alpha = 0.14f))
            .border(1.dp, SocPrimary.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarCircle(initials = name.initials())
        if (name != null) {
            Spacer(Modifier.width(7.dp))
            Text(name, style = MaterialTheme.typography.labelMedium, color = SocPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    SocCard(modifier = modifier, borderColor = SocPrimary.copy(alpha = 0.35f)) {
        Text("Técnico/analista selecionado", style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
        Row(verticalAlignment = Alignment.CenterVertically) {
            AvatarCircle(initials = selectedCollaborator.initials(), modifier = Modifier.size(42.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(selectedCollaborator.orEmpty().ifBlank { "Nenhum técnico selecionado" }, style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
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
fun CollaboratorChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (selected) SocPrimary else SocOnSurfaceVariant
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = if (selected) 0.18f else 0.08f))
            .border(1.dp, color.copy(alpha = 0.38f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(text, color = color, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AvatarCircle(initials: String, modifier: Modifier = Modifier.size(26.dp)) {
    Box(modifier = modifier.clip(CircleShape).background(SocPrimary), contentAlignment = Alignment.Center) {
        Text(initials.ifBlank { "AS" }, color = SocOnPrimary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}

private fun String?.initials(): String {
    val clean = this?.trim().orEmpty()
    if (clean.isBlank()) return "AS"
    return clean.take(2).uppercase()
}
