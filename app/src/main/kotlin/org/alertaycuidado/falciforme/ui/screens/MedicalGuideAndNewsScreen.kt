package org.alertaycuidado.falciforme.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.alertaycuidado.falciforme.model.MedicationEntry
import org.alertaycuidado.falciforme.model.MedicationsCatalog
import org.alertaycuidado.falciforme.model.NewsFeedCatalog
import org.alertaycuidado.falciforme.ui.components.BulletListBlock
import org.alertaycuidado.falciforme.ui.components.ClinicalDisclaimerBanner
import org.alertaycuidado.falciforme.ui.components.ExpandableClinicalCard
import org.alertaycuidado.falciforme.ui.components.SectionHeader
import org.alertaycuidado.falciforme.ui.theme.AppColors

private enum class GuideMainSection(val label: String) {
    MEDICATIONS("💊 Fármacos y Vacunas"),
    NEWS("📰 Noticias y Esperanza")
}

private enum class MedCategoryFilter(val label: String, val code: String?) {
    ALL("Todos", null),
    ALERTS("🚨 Alertas Retiros", "ALERTA_RETIRADOS"),
    NEWS("📰 Noticias / Curativas", "EMERGENTES_CURATIVAS"),
    VACCINES("💉 Vacunas y Beyfortus", "VACUNAS"),
    TRAVEL_VACCINES("✈️ Vacunas Viaje", "VACUNAS_VIAJE"),
    MODIFIERS("💊 Hidroxiurea / Modif.", "MODIFICADORES"),
    PROPHYLAXIS("🛡️ Penicilina / Folato", "PROFILAXIS"),
    CHELATORS("🧲 Quelantes y Sangre", "QUELANTES"),
    PAIN("🩹 Analgesia", "ANALGESIA"),
    ORGANS("🫀 Órganos Blanco", "ORGANOS_BLANCO")
}

@Composable
fun MedicalGuideAndNewsScreen(
    catalog: MedicationsCatalog,
    newsCatalog: NewsFeedCatalog? = null,
    lastNewsSyncLabel: String = "Base verificada incluida offline",
    isNewsSyncing: Boolean = false,
    newsSyncMessage: String? = null,
    onSyncNewsNow: () -> Unit = {}
) {
    var mainSection by rememberSaveable { mutableStateOf(GuideMainSection.MEDICATIONS) }
    var selectedFilter by rememberSaveable { mutableStateOf(MedCategoryFilter.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ClinicalDisclaimerBanner(text = catalog.disclaimer)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GuideMainSection.entries.forEach { sec ->
                    FilterChip(
                        selected = mainSection == sec,
                        onClick = { mainSection = sec },
                        label = { Text(sec.label) }
                    )
                }
            }
        }

        if (mainSection == GuideMainSection.NEWS) {
            verifiedNewsSectionItems(
                newsCatalog = newsCatalog,
                lastNewsSyncLabel = lastNewsSyncLabel,
                isNewsSyncing = isNewsSyncing,
                newsSyncMessage = newsSyncMessage,
                onSyncNewsNow = onSyncNewsNow
            )
            return@LazyColumn
        }

        item {
            SectionHeader(
                title = "Guía de Medicamentos, Vacunas y Avances",
                subtitle = "Busca por nombre genérico (DCI) o marca comercial en México y América Latina."
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Buscar (ej. Beyfortus, Hydrea, Tempra, Oxbryta, Casgevy)") }
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MedCategoryFilter.entries) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) }
                    )
                }
            }
        }

        val q = searchQuery.trim().lowercase()
        val filteredMeds = catalog.medications.filter { med ->
            val matchesCat = selectedFilter.code == null || med.categoryCode == selectedFilter.code
            val matchesQuery = q.isEmpty() ||
                med.genericNameDci.lowercase().contains(q) ||
                med.commercialNamesLatAm.lowercase().contains(q) ||
                med.categoryTitle.lowercase().contains(q) ||
                med.mechanismSimple.lowercase().contains(q)
            matchesCat && matchesQuery
        }

        items(filteredMeds, key = { it.id }) { med ->
            MedicationDetailCard(med = med)
        }

        if (selectedFilter == MedCategoryFilter.ALL || selectedFilter == MedCategoryFilter.CHELATORS) {
            item {
                SectionHeader(
                    title = "Principios de Transfusión Segura (ASH)",
                    subtitle = "Fenotipado eritrocitario extendido y eritrocitaféresis."
                )
            }
            items(catalog.safeTransfusionPrinciples) { info ->
                ExpandableClinicalCard(
                    title = info.title,
                    badgeText = "TRANSFUSIONES ASH",
                    badgeColor = AppColors.ClinicalBlue
                ) {
                    BulletListBlock(items = info.bullets)
                    if (info.source.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Fuente: ${info.source}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (selectedFilter == MedCategoryFilter.ALL || selectedFilter == MedCategoryFilter.ALERTS) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Agencias Sanitarias Oficiales en América Latina",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        catalog.regulatoryAgenciesLatAm.forEach { agency ->
                            Text(
                                text = "• ${agency.country}: ${agency.agency} (${agency.website})",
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
private fun MedicationDetailCard(med: MedicationEntry) {
    val accent = when (med.categoryCode) {
        "ALERTA_RETIRADOS" -> AppColors.SosRed
        "EMERGENTES_CURATIVAS" -> AppColors.TealSupport
        "VACUNAS", "VACUNAS_VIAJE" -> AppColors.SafeGreen
        "ANALGESIA" -> AppColors.AmberAlert
        else -> AppColors.ClinicalBlue
    }
    ExpandableClinicalCard(
        title = med.genericNameDci,
        badgeText = med.categoryTitle.uppercase(),
        badgeColor = accent,
        subtitle = "Marcas LatAm: ${med.commercialNamesLatAm}",
        initiallyExpanded = med.categoryCode == "ALERTA_RETIRADOS",
        accentBorderColor = if (med.categoryCode == "ALERTA_RETIRADOS") AppColors.SosRed else null
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = med.mechanismSimple,
                style = MaterialTheme.typography.bodySmall
            )
            if (med.indicativeAges.isNotBlank()) {
                Text(
                    text = "Edades orientativas: ${med.indicativeAges}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.ClinicalBlue
                )
            }
            if (!med.regulatoryStatus.isNullOrBlank()) {
                Surface(
                    color = AppColors.ClinicalBlueContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Estatus regulatorio: ${med.regulatoryStatus}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF0D2E5C),
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
            BulletListBlock(
                heading = "Monitoreo y precauciones clave",
                items = med.monitoringAndPrecautions,
                headingColor = accent
            )
            if (!med.criticalWarning.isNullOrBlank()) {
                Surface(
                    color = AppColors.SosRedContainer,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, AppColors.SosRed.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "⚠️ ${med.criticalWarning}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF410002),
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
            Text(
                text = "Fuente: ${med.source}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
