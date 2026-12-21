package org.alertaycuidado.falciforme.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.alertaycuidado.falciforme.model.EnvironmentalEvaluation
import org.alertaycuidado.falciforme.model.LatAmPresetCity
import org.alertaycuidado.falciforme.model.StagesClimateTravelCatalog
import org.alertaycuidado.falciforme.model.WeatherAltitudeSnapshot
import org.alertaycuidado.falciforme.ui.components.BulletListBlock
import org.alertaycuidado.falciforme.ui.components.ExpandableClinicalCard
import org.alertaycuidado.falciforme.ui.components.SectionHeader
import org.alertaycuidado.falciforme.ui.components.SectionMenuCard
import org.alertaycuidado.falciforme.ui.components.SubScreenBackBar
import org.alertaycuidado.falciforme.ui.theme.AppColors

private enum class PreventionSubTab(
    val icon: String,
    val label: String,
    val description: String
) {
    LIVE_RADAR(
        icon = "🌦️",
        label = "Radar de Clima y Altitud",
        description = "Consulta altitud (> 1,500 m), frío, calor extremo y alertas de tu ubicación o ciudad."
    ),
    STAGES(
        icon = "👶",
        label = "Etapas de Vida (0–3m a 18+)",
        description = "Cuidados, vacunas y chequeos clave según la edad desde los primeros meses."
    ),
    GENOTYPES(
        icon = "🧬",
        label = "Genotipos y Tamiz Neonatal",
        description = "Diferencias entre HbSS, HbSC, HbSβ⁰, HbSβ⁺ y el diagnóstico temprano."
    ),
    CLIMATE(
        icon = "☀️",
        label = "Clima, Calor y Albercas",
        description = "Cómo protegerse del frío, viento, deshidratación por calor y agua fría."
    ),
    ALTITUDE(
        icon = "🏔️",
        label = "Altitud en LatAm (> 1,500 m)",
        description = "Riesgos y precauciones al visitar o subir a ciudades de altura."
    ),
    TRAVEL(
        icon = "✈️",
        label = "Avión y Checklist de Viaje",
        description = "Preparación de cabina, botiquín de mano y prevención de coágulos en viajes."
    ),
    PUNNETT_SURGERY_SCHOOL(
        icon = "🏫",
        label = "Herencia, Cirugía y Escuela",
        description = "Cómo se hereda, cuidados antes de cirugías y pautas para escuela o guardería."
    )
}

@Composable
fun PreventionAndStagesScreen(
    catalog: StagesClimateTravelCatalog,
    checkedChecklistIds: Set<String>,
    onToggleChecklist: (String, Boolean) -> Unit,
    weatherSnapshot: WeatherAltitudeSnapshot? = null,
    weatherEvaluation: EnvironmentalEvaluation? = null,
    isWeatherLoading: Boolean = false,
    weatherStatusMessage: String? = null,
    citySearchResults: List<LatAmPresetCity> = emptyList(),
    homeAltitudeMeters: Double? = null,
    onSetHomeAltitude: () -> Unit = {},
    onClearHomeAltitude: () -> Unit = {},
    onFetchWeatherByCoordinates: (Double, Double, String) -> Unit = { _, _, _ -> },
    onSelectWeatherCity: (LatAmPresetCity) -> Unit = {},
    onSearchWeatherCity: (String) -> Unit = {},
    recommendedStageId: String? = null,
    menuResetNonce: Int = 0
) {
    var selectedTab by rememberSaveable { mutableStateOf<PreventionSubTab?>(null) }

    LaunchedEffect(menuResetNonce) {
        if (menuResetNonce > 0) selectedTab = null
    }

    val activeTab = selectedTab
    if (activeTab == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SectionHeader(
                    title = "Escudo Preventivo Cotidiano",
                    subtitle = "Elige un tema para consultar las guías de cuidado para todas las edades:"
                )
            }
            items(PreventionSubTab.entries) { tab ->
                val accent = when (tab) {
                    PreventionSubTab.LIVE_RADAR -> AppColors.ClinicalBlue
                    PreventionSubTab.STAGES -> AppColors.SafeGreen
                    PreventionSubTab.GENOTYPES -> AppColors.TealSupport
                    PreventionSubTab.CLIMATE -> AppColors.AmberAlert
                    PreventionSubTab.ALTITUDE -> AppColors.SosRed
                    PreventionSubTab.TRAVEL -> AppColors.ClinicalBlue
                    PreventionSubTab.PUNNETT_SURGERY_SCHOOL -> AppColors.TealSupport
                }
                SectionMenuCard(
                    icon = tab.icon,
                    title = tab.label,
                    description = tab.description,
                    accentColor = accent,
                    onClick = { selectedTab = tab }
                )
            }
        }
        return
    }

    BackHandler { selectedTab = null }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SubScreenBackBar(
                menuTitle = "Escudo",
                currentScreenTitle = "${activeTab.icon} ${activeTab.label}",
                accentColor = AppColors.ClinicalBlue,
                onBackToMenu = { selectedTab = null }
            )
        }

        when (activeTab) {
            PreventionSubTab.LIVE_RADAR -> {
                item {
                    LiveWeatherAltitudeRadarPanel(
                        snapshot = weatherSnapshot,
                        evaluation = weatherEvaluation,
                        isLoading = isWeatherLoading,
                        statusMessage = weatherStatusMessage,
                        citySearchResults = citySearchResults,
                        homeAltitudeMeters = homeAltitudeMeters,
                        onSetHomeAltitude = onSetHomeAltitude,
                        onClearHomeAltitude = onClearHomeAltitude,
                        onFetchByCoordinates = onFetchWeatherByCoordinates,
                        onSelectCity = onSelectWeatherCity,
                        onSearchCity = onSearchWeatherCity
                    )
                }
            }

            PreventionSubTab.STAGES -> {
                items(catalog.lifeStages, key = { it.id }) { stage ->
                    val isCurrentStage = stage.id == recommendedStageId
                    ExpandableClinicalCard(
                        title = "${stage.ageRangeLabel} — ${stage.title}",
                        badgeText = if (isCurrentStage) "⭐ TU ETAPA ACTUAL · ${stage.ageRangeLabel}" else stage.ageRangeLabel,
                        badgeColor = if (isCurrentStage) AppColors.SafeGreen else AppColors.ClinicalBlue,
                        initiallyExpanded = isCurrentStage || (recommendedStageId == null && stage.id == "0_3_meses"),
                        accentBorderColor = if (isCurrentStage) AppColors.SafeGreen else null
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            stage.highlights.forEach { card ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        BulletListBlock(
                                            heading = card.title,
                                            items = card.bullets,
                                            headingColor = AppColors.ClinicalBlue
                                        )
                                        if (card.source.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Fuente: ${card.source}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            PreventionSubTab.GENOTYPES -> {
                items(catalog.genotypes, key = { it.code }) { genotype ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, AppColors.ClinicalBlue.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = genotype.code,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = AppColors.ClinicalBlue
                            )
                            Text(
                                text = genotype.meaning,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = genotype.clinicalProfileAndRisks,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                item {
                    Surface(
                        color = AppColors.AmberContainer,
                        contentColor = AppColors.OnAmberContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AppColors.AmberAlert.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "🌎 Tamiz Neonatal en México y América Latina",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.OnAmberContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = catalog.neonatalScreeningLatAmNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = AppColors.OnAmberContainer
                            )
                        }
                    }
                }
            }

            PreventionSubTab.CLIMATE -> {
                items(catalog.climateGuides) { guide ->
                    ExpandableClinicalCard(
                        title = guide.title,
                        badgeText = "CLIMA Y TEMPERATURA",
                        badgeColor = AppColors.TealSupport,
                        initiallyExpanded = true
                    ) {
                        BulletListBlock(items = guide.bullets)
                    }
                }
            }

            PreventionSubTab.ALTITUDE -> {
                val alt = catalog.altitudeGuide
                item {
                    Surface(
                        color = AppColors.AmberContainer,
                        contentColor = AppColors.OnAmberContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "🏔️ ${alt.intro}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = AppColors.OnAmberContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                items(alt.cities) { city ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = city.cityAndCountry,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = city.relativeOxygenImpact,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = AppColors.ClinicalBlueContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = city.altitudeMeters,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.ClinicalBlue,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
                item {
                    ExpandableClinicalCard(
                        title = "Residente aclimatado vs. Viajero desde baja altitud",
                        initiallyExpanded = true
                    ) {
                        BulletListBlock(items = alt.residentVsTraveler)
                    }
                }
                item {
                    ExpandableClinicalCard(
                        title = "Signos de alerta por hipoxia y qué hacer si empeora",
                        badgeText = "ALERTA ALTURA",
                        badgeColor = AppColors.SosRed,
                        initiallyExpanded = true
                    ) {
                        BulletListBlock(
                            heading = "Signos de alerta",
                            items = alt.hypoxiaWarningSigns,
                            headingColor = AppColors.SosRed
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BulletListBlock(
                            heading = "Qué hacer de inmediato",
                            items = alt.emergencySteps,
                            headingColor = AppColors.SafeGreen,
                            bulletPrefix = "✓"
                        )
                    }
                }
            }

            PreventionSubTab.TRAVEL -> {
                val travel = catalog.travelGuide
                item {
                    Surface(
                        color = AppColors.SosRedContainer,
                        contentColor = AppColors.OnSosRedContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AppColors.SosRed.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "⚠️ ${travel.preTravelTwoWeekRule}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.OnSosRedContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                items(travel.sections) { section ->
                    ExpandableClinicalCard(
                        title = section.title,
                        badgeText = "VIAJE SEGURO",
                        badgeColor = AppColors.ClinicalBlue
                    ) {
                        BulletListBlock(items = section.bullets)
                    }
                }
                item {
                    val doneCount = travel.carryOnChecklist.count { checkedChecklistIds.contains(it.id) }
                    SectionHeader(
                        title = "Checklist de Equipaje de Mano ($doneCount/${travel.carryOnChecklist.size})",
                        subtitle = "NUNCA guardar medicamentos ni carta médica en maleta documentada."
                    )
                }
                items(travel.carryOnChecklist, key = { it.id }) { checkItem ->
                    val isChecked = checkedChecklistIds.contains(checkItem.id)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleChecklist(checkItem.id, !isChecked) },
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isChecked) AppColors.SafeGreenContainer else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { onToggleChecklist(checkItem.id, it) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${checkItem.category}: ${checkItem.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = checkItem.detail,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            PreventionSubTab.PUNNETT_SURGERY_SCHOOL -> {
                item {
                    SectionHeader(
                        title = "Herencia Genética (Cuadros de Punnett)",
                        subtitle = "Probabilidad en cada embarazo cuando planean tener hijos."
                    )
                }
                items(catalog.punnettSquares) { row ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Pareja: ${row.parents}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.ClinicalBlue
                            )
                            Text(
                                text = "Combinaciones: ${row.combinations}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = row.probabilities,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                items(catalog.surgeryAndSchoolGuides) { item ->
                    ExpandableClinicalCard(
                        title = item.title,
                        badgeText = "CIRUGÍA / ESCUELA / TRABAJO",
                        badgeColor = AppColors.TealSupport,
                        initiallyExpanded = true
                    ) {
                        BulletListBlock(items = item.bullets)
                    }
                }
            }
        }
    }
}
