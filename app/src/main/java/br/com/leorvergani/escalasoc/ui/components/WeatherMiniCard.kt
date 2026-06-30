package br.com.leorvergani.escalasoc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.weather.WeatherForecastResult
import br.com.leorvergani.escalasoc.data.weather.WeatherRepository
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun WeatherMiniCard(
    date: LocalDate,
    repository: WeatherRepository,
    modifier: Modifier = Modifier
) {
    var result by remember(date) { mutableStateOf<WeatherForecastResult?>(null) }

    LaunchedEffect(date, repository) {
        result = withContext(Dispatchers.IO) { repository.forecastFor(date) }
    }

    val current = result
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(PremiumShapes.cardMedium)
            .background(SocSurfaceElevated.copy(alpha = 0.78f))
            .border(1.dp, SocPrimary.copy(alpha = 0.22f), PremiumShapes.cardMedium)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.size(34.dp).clip(CircleShape).background(SocPrimary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = (current as? WeatherForecastResult.Available)?.forecast?.icon ?: "--",
                style = MaterialTheme.typography.titleMedium,
                color = SocPrimary,
                fontWeight = FontWeight.Bold
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text("Curitiba, PR", style = MaterialTheme.typography.labelSmall, color = SocOnSurfaceVariant)
            Text(
                text = when (current) {
                    null -> "Carregando previsão..."
                    is WeatherForecastResult.Available -> current.forecast.summary
                    WeatherForecastResult.Unavailable -> "Previsão indisponível offline"
                },
                style = MaterialTheme.typography.bodySmall,
                color = SocOnSurface
            )
        }
    }
}
