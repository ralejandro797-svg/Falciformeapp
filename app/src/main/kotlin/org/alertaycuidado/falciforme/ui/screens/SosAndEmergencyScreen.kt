package org.alertaycuidado.falciforme.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.data.local.SosTriggerMode
import org.alertaycuidado.falciforme.model.EmergencyCatalog
import org.alertaycuidado.falciforme.model.EmergencyCountry
import org.alertaycuidado.falciforme.model.TrafficLightAlert
import org.alertaycuidado.falciforme.sos.SosGpsShareSection
import org.alertaycuidado.falciforme.ui.components.BulletListBlock
import org.alertaycuidado.falciforme.ui.components.ExpandableClinicalCard
import org.alertaycuidado.falciforme.ui.components.SectionHeader
import org.alertaycuidado.falciforme.ui.theme.AppColors
import kotlin.math.roundToInt

private enum class EmergencySubSection(val label: String) {
    RED("🔴 Rojo (14)"),
    YELLOW("🟡 Amarillo (7)"),
    THROMBOSIS("🩸 Coágulos vs Crisis"),
    SPLEEN("🤲 Palpar Bazo (9)")
}

@Composable
fun SosAndEmergencyScreen(
    catalog: EmergencyCatalog,
    profile: PatientProfile,
    selectedCountry: EmergencyCountry?,
    onSelectCountry: (String) -> Unit,
    onSosHaptic: () -> Unit,
    onActivateSos: () -> Unit,
    onOpenDoctorScreen: () -> Unit
) {
    var subSection by rememberSaveable { mutableStateOf(EmergencySubSection.RED) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SosControlCard(
                profile = profile,
                mode = profile.sosMode,
                countries = catalog.countries,
                selectedCountry = selectedCountry,
                onSelectCountry = onSelectCountry,
                onSosHaptic = onSosHaptic,
                onActivateSos = onActivateSos,
                onOpenDoctorScreen = onOpenDoctorScreen
            )
        }

        item {
            SectionHeader(
                title = "Semáforo de Señales de Alarma y Coágulos",
                subtitle = "Regla de oro: un solo signo en Rojo es suficiente para ir de inmediato a Urgencias."
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(EmergencySubSection.RED, EmergencySubSection.YELLOW).forEach { item ->
                        FilterChip(
                            selected = subSection == item,
                            onClick = { subSection = item },
                            modifier = Modifier.weight(1f),
                            label = {
                                Text(
                                    text = item.label,
                                    maxLines = 1,
                                    softWrap = false,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(EmergencySubSection.THROMBOSIS, EmergencySubSection.SPLEEN).forEach { item ->
                        FilterChip(
                            selected = subSection == item,
                            onClick = { subSection = item },
                            modifier = Modifier.weight(1f),
                            label = {
                                Text(
                                    text = item.label,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        )
                    }
                }
            }
        }

        if (subSection == EmergencySubSection.RED || subSection == EmergencySubSection.YELLOW) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Buscar señal (ej. fiebre, dedito, bazo, coágulo, hifema)") }
                )
            }
        }

        when (subSection) {
            EmergencySubSection.RED -> {
                val filtered = catalog.redAlerts.filterMatches(searchQuery)
                items(filtered, key = { it.id }) { alert ->
                    AlertDetailCard(
                        alert = alert,
                        badge = "🔴 ROJO · URGENCIAS YA",
                        accent = AppColors.SosRed
                    )
                }
            }

            EmergencySubSection.YELLOW -> {
                val filtered = catalog.yellowAlerts.filterMatches(searchQuery)
                items(filtered, key = { it.id }) { alert ->
                    AlertDetailCard(
                        alert = alert,
                        badge = "🟡 AMARILLO · LLAMAR HOY",
                        accent = AppColors.AmberAlert
                    )
                }
            }

            EmergencySubSection.THROMBOSIS -> {
                item {
                    ThrombosisGuideContent(catalog = catalog)
                }
            }

            EmergencySubSection.SPLEEN -> {
                item {
                    Surface(
                        color = AppColors.AmberContainer,
                        contentColor = AppColors.OnAmberContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AppColors.AmberAlert.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "🩺 ${catalog.spleenIntroRule}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = AppColors.OnAmberContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                items(catalog.spleenPalpationSteps, key = { it.stepNumber }) { step ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Paso ${step.stepNumber}: ${step.title}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.ClinicalBlue
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = step.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SosControlCard(
    profile: PatientProfile,
    mode: SosTriggerMode,
    countries: List<EmergencyCountry>,
    selectedCountry: EmergencyCountry?,
    onSelectCountry: (String) -> Unit,
    onSosHaptic: () -> Unit,
    onActivateSos: () -> Unit,
    onOpenDoctorScreen: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.SosRedContainer,
            contentColor = AppColors.OnSosRedContainer
        ),
        border = BorderStroke(1.5.dp, AppColors.SosRed.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "BOTÓN SOS DE CRISIS",
                fontWeight = FontWeight.ExtraBold,
                color = AppColors.SosRed,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Emite una alarma sonora fuerte para atraer atención de inmediato y muestra la Tarjeta de Auxilio.",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.OnSosRedContainer,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (mode == SosTriggerMode.HOLD_2S) {
                HoldToActivateSosButton(
                    onConfirmed = {
                        onSosHaptic()
                        onActivateSos()
                    }
                )
            } else {
                SlideToActivateSosControl(
                    onConfirmed = {
                        onSosHaptic()
                        onActivateSos()
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "País y teléfono de emergencias:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = AppColors.OnSosRedContainer,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            EmergencyCountryDropdown(
                countries = countries,
                selectedCountry = selectedCountry,
                onSelectCountry = onSelectCountry
            )

            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onOpenDoctorScreen,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidBlueButton),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "🩺 Pantalla para el Médico de Urgencias",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            SosGpsShareSection(profile = profile, compact = true)
        }
    }
}

@Composable
private fun EmergencyCountryDropdown(
    countries: List<EmergencyCountry>,
    selectedCountry: EmergencyCountry?,
    onSelectCountry: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val activeCountry = selectedCountry ?: countries.firstOrNull()

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = true },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, AppColors.SosRed.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (activeCountry != null) {
                            "${activeCountry.flag} ${activeCountry.name}"
                        } else {
                            "Seleccionar país"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Start
                    )
                    if (activeCountry != null && activeCountry.alternateInfo.isNotBlank()) {
                        Text(
                            text = activeCountry.alternateInfo,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Start
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = AppColors.SosRedContainer,
                    contentColor = AppColors.OnSosRedContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "📞 ${activeCountry?.primaryNumber ?: "911"}  ▼",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = AppColors.SosRed,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .heightIn(max = 340.dp)
        ) {
            countries.forEach { country ->
                val isSelected = country.code == activeCountry?.code
                DropdownMenuItem(
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${country.flag} ${country.name} — 📞 ${country.primaryNumber}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isSelected) AppColors.SosRed else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Start
                            )
                            if (country.alternateInfo.isNotBlank()) {
                                Text(
                                    text = country.alternateInfo,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Start
                                )
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelectCountry(country.code)
                    }
                )
            }
        }
    }
}

@Composable
private fun HoldToActivateSosButton(onConfirmed: () -> Unit) {
    val scope = rememberCoroutineScope()
    var progress by remember { mutableFloatStateOf(0f) }
    var isHolding by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(152.dp)
            .clip(CircleShape)
            .background(if (isHolding) AppColors.BrandSosRedPressed else AppColors.BrandTopBarRed)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isHolding = true
                        progress = 0f
                        val job = scope.launch {
                            val totalMs = 2000L
                            val stepMs = 40L
                            var elapsed = 0L
                            while (elapsed < totalMs) {
                                delay(stepMs)
                                elapsed += stepMs
                                progress = (elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                            }
                            isHolding = false
                            progress = 0f
                            onConfirmed()
                        }
                        tryAwaitRelease()
                        if (job.isActive) {
                            job.cancel()
                        }
                        isHolding = false
                        progress = 0f
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (progress > 0f) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(144.dp),
                color = Color(0xFFFFD600),
                strokeWidth = 6.dp
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "SOS",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = if (isHolding) "Mantén..." else "Mantén 2 seg",
                color = Color(0xFFFFEBEE),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SlideToActivateSosControl(onConfirmed: () -> Unit) {
    val density = LocalDensity.current
    val thumbSizeDp = 54.dp
    val thumbPx = with(density) { thumbSizeDp.toPx() }
    var trackWidthPx by remember { mutableFloatStateOf(600f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    val maxOffset = (trackWidthPx - thumbPx - 16f).coerceAtLeast(100f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .clip(RoundedCornerShape(31.dp))
            .background(AppColors.BrandTopBarRed)
            .onSizeChanged { trackWidthPx = it.width.toFloat() }
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = "Desliza a la derecha para SOS  >>>",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 48.dp)
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), 0) }
                .size(thumbSizeDp)
                .clip(CircleShape)
                .background(Color(0xFFFFD600))
                .pointerInput(maxOffset) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, dragAmount ->
                            offsetX = (offsetX + dragAmount).coerceIn(0f, maxOffset)
                        },
                        onDragEnd = {
                            if (offsetX >= maxOffset * 0.82f) {
                                offsetX = 0f
                                onConfirmed()
                            } else {
                                offsetX = 0f
                            }
                        },
                        onDragCancel = { offsetX = 0f }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "SOS",
                color = Color.Black,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun AlertDetailCard(
    alert: TrafficLightAlert,
    badge: String,
    accent: Color
) {
    ExpandableClinicalCard(
        title = "${alert.number}. ${alert.title}",
        badgeText = badge,
        badgeColor = accent,
        subtitle = alert.summary,
        accentBorderColor = accent.copy(alpha = 0.45f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (alert.whyDangerous.isNotBlank()) {
                Text(
                    text = alert.whyDangerous,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            BulletListBlock(
                heading = "Señales de alerta",
                items = alert.warningSigns,
                headingColor = accent
            )
            BulletListBlock(
                heading = "Qué hacer de inmediato",
                items = alert.immediateActions,
                headingColor = AppColors.SafeGreen,
                bulletPrefix = "✓"
            )
            BulletListBlock(
                heading = "Errores que evitar",
                items = alert.criticalDonts,
                headingColor = AppColors.SosRed,
                bulletPrefix = "⛔"
            )
            if (alert.source.isNotBlank()) {
                Text(
                    text = "Fuente: ${alert.source}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ThrombosisGuideContent(catalog: EmergencyCatalog) {
    val guide = catalog.thrombosisGuide
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Dos mecanismos distintos de obstrucción",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.ClinicalBlue
                )
                Text(
                    text = "• Vaso-oclusión falciforme: ${guide.vasoOcclusionSummary}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "• Trombosis real (hipercoagulabilidad): ${guide.realThrombosisSummary}",
                    style = MaterialTheme.typography.bodySmall
                )
                BulletListBlock(
                    heading = "Detonantes principales de coágulos reales (TVP / EP)",
                    items = guide.triggers,
                    headingColor = AppColors.SosRed
                )
            }
        }

        guide.comparisonRows.forEach { row ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = row.feature,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.ClinicalBlue
                    )
                    Text(
                        text = "Vaso-oclusión: ${row.vasoOcclusion}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Trombosis / Embolia: ${row.realThrombosis}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = AppColors.SafeGreenContainer,
                contentColor = AppColors.OnSafeGreenContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BulletListBlock(
                    heading = "Prevención práctica y seguimiento",
                    items = guide.preventionTips,
                    headingColor = AppColors.SafeGreen,
                    bulletPrefix = "✓",
                    textColor = AppColors.OnSafeGreenContainer
                )
                Text(
                    text = guide.ashAnticoagulationNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.OnSafeGreenContainer
                )
            }
        }
    }
}

private fun List<TrafficLightAlert>.filterMatches(query: String): List<TrafficLightAlert> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return this
    return filter { a ->
        a.title.lowercase().contains(q) ||
            a.summary.lowercase().contains(q) ||
            a.whyDangerous.lowercase().contains(q) ||
            a.warningSigns.any { it.lowercase().contains(q) }
    }
}
