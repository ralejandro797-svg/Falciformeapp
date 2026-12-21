package org.alertaycuidado.falciforme.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.alertaycuidado.falciforme.domain.ClinicalCalculators
import org.alertaycuidado.falciforme.model.NutritionAndRemediesCatalog
import org.alertaycuidado.falciforme.model.RemedyEntry
import org.alertaycuidado.falciforme.ui.components.BulletListBlock
import org.alertaycuidado.falciforme.ui.components.ExpandableClinicalCard
import org.alertaycuidado.falciforme.ui.components.SectionHeader
import org.alertaycuidado.falciforme.ui.components.SectionMenuCard
import org.alertaycuidado.falciforme.ui.components.SubScreenBackBar
import org.alertaycuidado.falciforme.ui.theme.AppColors

private enum class NutritionSubTab(
    val icon: String,
    val label: String,
    val description: String
) {
    HYDRATION(
        icon = "💧",
        label = "Calculadora de Hidratación",
        description = "Calcula agua diaria recomendada por peso y aprende qué bebidas hidratan o deshidratan."
    ),
    REMEDIES(
        icon = "🚦",
        label = "Semáforo de Remedios",
        description = "30 remedios caseros y costumbres populares evaluados en Verde, Amarillo y Rojo."
    ),
    NUTRIENTS(
        icon = "🥗",
        label = "Nutrientes y Alimentos",
        description = "Metabolismo especial, vitaminas clave y dietas de apoyo según cada complicación."
    ),
    SAFETY_AND_MENUS(
        icon = "🍳",
        label = "Higiene y Menús LatAm",
        description = "Prevención contra Salmonella e ideas de comidas prácticas para el día a día."
    )
}

private enum class RemedyFilter(val label: String, val key: String?) {
    ALL("Todos (30)", null),
    GREEN("🟢 Verde", "VERDE"),
    YELLOW("🟡 Amarillo", "AMARILLO"),
    RED("🔴 Rojo", "ROJO")
}

@Composable
fun NutritionAndRemediesScreen(
    catalog: NutritionAndRemediesCatalog,
    initialWeightKg: String,
    isUnderSixMonthsDefault: Boolean = false,
    menuResetNonce: Int = 0
) {
    var selectedTab by rememberSaveable { mutableStateOf<NutritionSubTab?>(null) }
    var remedyFilter by rememberSaveable { mutableStateOf(RemedyFilter.ALL) }
    var remedyQuery by rememberSaveable { mutableStateOf("") }
    var weightInput by rememberSaveable(initialWeightKg) { mutableStateOf(initialWeightKg.ifBlank { "20" }) }
    var isUnderSixMonths by rememberSaveable(isUnderSixMonthsDefault) { mutableStateOf(isUnderSixMonthsDefault) }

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
                    title = "Nutrición, Hidratación y Remedios",
                    subtitle = "Elige la herramienta o guía que deseas consultar:"
                )
            }
            items(NutritionSubTab.entries) { tab ->
                val accent = when (tab) {
                    NutritionSubTab.HYDRATION -> AppColors.ClinicalBlue
                    NutritionSubTab.REMEDIES -> AppColors.AmberAlert
                    NutritionSubTab.NUTRIENTS -> AppColors.SafeGreen
                    NutritionSubTab.SAFETY_AND_MENUS -> AppColors.TealSupport
                }
                SectionMenuCard(
                    icon = tab.icon,
                    title = tab.label,
                    description = tab.description,
                    accentColor = accent,
                    badgeText = if (tab == NutritionSubTab.REMEDIES) "${catalog.remediesTrafficLight.size}" else null,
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
                menuTitle = "Nutrición",
                currentScreenTitle = "${activeTab.icon} ${activeTab.label}",
                accentColor = AppColors.ClinicalBlue,
                onBackToMenu = { selectedTab = null }
            )
        }

        when (activeTab) {
            NutritionSubTab.HYDRATION -> {
                item {
                    HydrationCalculatorCard(
                        weightInput = weightInput,
                        onWeightChange = { weightInput = it },
                        isUnderSixMonths = isUnderSixMonths,
                        onUnderSixMonthsChange = { isUnderSixMonths = it }
                    )
                }
                item {
                    ExpandableClinicalCard(
                        title = "¿Por qué engaña el riñón? (Hipostenuria y reglas de oro)",
                        badgeText = "HIDRATACIÓN SEGURA",
                        badgeColor = AppColors.ClinicalBlue,
                        initiallyExpanded = true
                    ) {
                        Text(
                            text = catalog.hydrationGuide.hyposthenuriaExplanation,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BulletListBlock(
                            heading = "Reglas de oro de seguridad hídrica",
                            items = catalog.hydrationGuide.safetyRules,
                            headingColor = AppColors.ClinicalBlue
                        )
                    }
                }
                item {
                    ExpandableClinicalCard(
                        title = "✅ Bebidas que hidratan vs. ❌ Bebidas que deshidratan",
                        initiallyExpanded = true
                    ) {
                        BulletListBlock(
                            heading = "✅ Recomendadas",
                            items = catalog.hydrationGuide.recommendedDrinks.map { "${it.name}: ${it.reason}" },
                            headingColor = AppColors.SafeGreen,
                            bulletPrefix = "✓"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BulletListBlock(
                            heading = "❌ Deshidratan o dañan",
                            items = catalog.hydrationGuide.dehydratingDrinks.map { "${it.name}: ${it.reason}" },
                            headingColor = AppColors.SosRed,
                            bulletPrefix = "✕"
                        )
                    }
                }
            }

            NutritionSubTab.REMEDIES -> {
                item {
                    OutlinedTextField(
                        value = remedyQuery,
                        onValueChange = { remedyQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Buscar remedio (ej. jamaica, hierro, hielo, árnica, caldos)") }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(RemedyFilter.ALL, RemedyFilter.GREEN).forEach { filter ->
                                FilterChip(
                                    selected = remedyFilter == filter,
                                    onClick = { remedyFilter = filter },
                                    modifier = Modifier.weight(1f),
                                    label = {
                                        Text(
                                            text = filter.label,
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
                            listOf(RemedyFilter.YELLOW, RemedyFilter.RED).forEach { filter ->
                                FilterChip(
                                    selected = remedyFilter == filter,
                                    onClick = { remedyFilter = filter },
                                    modifier = Modifier.weight(1f),
                                    label = {
                                        Text(
                                            text = filter.label,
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
                val filteredRemedies = catalog.remediesTrafficLight.filter { item ->
                    val matchesLevel = remedyFilter.key == null || item.level == remedyFilter.key
                    val q = remedyQuery.trim().lowercase()
                    val matchesText = q.isEmpty() ||
                        item.name.lowercase().contains(q) ||
                        item.explanationAndWhy.lowercase().contains(q) ||
                        item.safeUseOrDanger.lowercase().contains(q)
                    matchesLevel && matchesText
                }
                items(filteredRemedies, key = { it.id }) { remedy ->
                    RemedyTrafficCard(remedy = remedy)
                }
            }

            NutritionSubTab.NUTRIENTS -> {
                items(catalog.metabolismCards) { card ->
                    ExpandableClinicalCard(
                        title = card.title,
                        badgeText = "METABOLISMO",
                        badgeColor = AppColors.TealSupport
                    ) {
                        BulletListBlock(items = card.bullets)
                    }
                }
                items(catalog.nutrientsAndFoods, key = { it.id }) { nutrient ->
                    ExpandableClinicalCard(
                        title = nutrient.name,
                        badgeText = "NUTRIENTE Y ALIMENTOS",
                        badgeColor = AppColors.SafeGreen,
                        subtitle = nutrient.whyImportant,
                        accentBorderColor = if (!nutrient.cautionNote.isNullOrBlank()) {
                            AppColors.AmberAlert.copy(alpha = 0.4f)
                        } else null
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = nutrient.evidenceSummary,
                                style = MaterialTheme.typography.bodySmall
                            )
                            BulletListBlock(
                                heading = "Fuentes prácticas en México y LatAm",
                                items = nutrient.latAmFoodSources,
                                headingColor = AppColors.SafeGreen,
                                bulletPrefix = "✓"
                            )
                            if (!nutrient.cautionNote.isNullOrBlank()) {
                                Surface(
                                    color = AppColors.SosRedContainer,
                                    contentColor = AppColors.OnSosRedContainer,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "⚠️ ${nutrient.cautionNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AppColors.OnSosRedContainer,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            NutritionSubTab.SAFETY_AND_MENUS -> {
                item {
                    SectionHeader(
                        title = "Seguridad Alimentaria contra Salmonella",
                        subtitle = "Previene sepsis, osteomielitis y deshidratación por gastroenteritis."
                    )
                }
                items(catalog.foodSafetyRules) { rule ->
                    ExpandableClinicalCard(
                        title = rule.title,
                        badgeText = "HIGIENE CRÍTICA",
                        badgeColor = AppColors.SosRed,
                        initiallyExpanded = true
                    ) {
                        BulletListBlock(items = rule.bullets)
                    }
                }
                items(catalog.complicationDiets) { diet ->
                    ExpandableClinicalCard(
                        title = diet.title,
                        badgeText = "AJUSTE POR COMPLICACIÓN",
                        badgeColor = AppColors.AmberAlert
                    ) {
                        BulletListBlock(items = diet.bullets)
                    }
                }
                item {
                    SectionHeader(
                        title = "Ideas de Menús Seguros (Cocina LatAm)",
                        subtitle = "Sin huevo crudo, con lácteos pasteurizados y alimentos accesibles."
                    )
                }
                items(catalog.sampleMenusLatAm) { row ->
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
                                text = row.mealTime,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.ClinicalBlue
                            )
                            Text(
                                text = "• Alta densidad (bajo peso / recuperación): ${row.highDensityOption}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "• Equilibrio metabólico (adolescencia / adultez): ${row.balancedOption}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HydrationCalculatorCard(
    weightInput: String,
    onWeightChange: (String) -> Unit,
    isUnderSixMonths: Boolean,
    onUnderSixMonthsChange: (Boolean) -> Unit
) {
    val parsedWeight = weightInput.replace(",", ".").trim().toDoubleOrNull()
    val isWeightBlank = weightInput.isBlank()
    val isWeightValid = parsedWeight != null && parsedWeight in 6.0..150.0
    val result = when {
        isUnderSixMonths -> ClinicalCalculators.calculateHydration(0.0, isUnderSixMonths = true)
        isWeightValid -> ClinicalCalculators.calculateHydration(parsedWeight, isUnderSixMonths = false)
        else -> null
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.ClinicalBlueContainer,
            contentColor = AppColors.OnClinicalBlueContainer
        ),
        border = BorderStroke(1.dp, AppColors.ClinicalBlue.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "💧 Calculadora Rápida de Hidratación por Peso",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = AppColors.ClinicalBlue
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "¿Bebé menor de 6 meses?",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.OnClinicalBlueContainer
                )
                Switch(
                    checked = isUnderSixMonths,
                    onCheckedChange = onUnderSixMonthsChange
                )
            }

            if (!isUnderSixMonths) {
                OutlinedTextField(
                    value = weightInput,
                    onValueChange = onWeightChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    label = { Text("Peso corporal actual (kg)") },
                    isError = !isWeightBlank && !isWeightValid,
                    supportingText = {
                        when {
                            isWeightBlank -> Text("Escribe el peso en kilogramos para ver el cálculo.")
                            parsedWeight == null -> Text("Escribe un peso válido, solo números (ej. 18 o 18.5).")
                            parsedWeight < 6.0 -> Text("Peso menor a 6 kg: el cálculo debe indicarlo el pediatra.")
                            parsedWeight > 150.0 -> Text("Revisa el peso escrito (máximo 150 kg).")
                        }
                    }
                )
            }

            if (result != null) Surface(
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (result.isInfantMilkOnly) {
                        Text(
                            text = result.normalGlassesLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.ClinicalBlue
                        )
                        Text(
                            text = "Día especial / fiebre: ${result.specialGlassesLabel}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Text(
                            text = "Día Normal (${result.weightKg} kg):",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.SafeGreen
                        )
                        Text(
                            text = "${result.normalMinMl} – ${result.normalMaxMl} mL/día (${result.normalGlassesLabel})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Día Especial (calor, deporte, viaje o fiebre leve):",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.AmberAlert
                        )
                        Text(
                            text = "${result.specialMinMl} – ${result.specialMaxMl} mL/día (${result.specialGlassesLabel})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = result.safetyNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RemedyTrafficCard(remedy: RemedyEntry) {
    val (badge, accent) = when (remedy.level) {
        "VERDE" -> "🟢 VERDE · APOYO SEGURO" to AppColors.SafeGreen
        "AMARILLO" -> "🟡 AMARILLO · PRECAUCIÓN" to AppColors.AmberAlert
        else -> "🔴 ROJO · PELIGROSO / EVITAR" to AppColors.SosRed
    }
    ExpandableClinicalCard(
        title = "${remedy.number}. ${remedy.name}",
        badgeText = badge,
        badgeColor = accent,
        accentBorderColor = accent.copy(alpha = 0.45f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = remedy.explanationAndWhy,
                style = MaterialTheme.typography.bodySmall
            )
            Surface(
                color = accent.copy(alpha = 0.1f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = remedy.safeUseOrDanger,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}
