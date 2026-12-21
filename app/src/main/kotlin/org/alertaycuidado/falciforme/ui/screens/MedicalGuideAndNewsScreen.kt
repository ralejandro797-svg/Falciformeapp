package org.alertaycuidado.falciforme.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.alertaycuidado.falciforme.model.GeneralNewsItem
import org.alertaycuidado.falciforme.model.MedicationEntry
import org.alertaycuidado.falciforme.model.MedicationsCatalog
import org.alertaycuidado.falciforme.model.NewsFeedCatalog
import org.alertaycuidado.falciforme.ui.components.BulletListBlock
import org.alertaycuidado.falciforme.ui.components.ExpandableClinicalCard
import org.alertaycuidado.falciforme.ui.components.SectionHeader
import org.alertaycuidado.falciforme.ui.theme.AppColors

private enum class GuideMainSection(val label: String) {
    MEDICATIONS("💊 Fármacos y Vacunas"),
    NEWS("📰 Noticias y Esperanza")
}

private enum class NewsFeedSubTab(val label: String) {
    VERIFIED("✅ Verificadas"),
    GENERAL("🌐 Generales")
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
    lastNewsSyncLabel: String = "Catálogo verificado incluido",
    isNewsSyncing: Boolean = false,
    newsSyncMessage: String? = null,
    onSyncNewsNow: () -> Unit = {},
    generalNews: List<GeneralNewsItem> = emptyList(),
    lastGeneralNewsSyncLabel: String = "Toca actualizar con internet",
    isGeneralNewsLoading: Boolean = false,
    generalNewsStatusMessage: String? = null,
    onSyncGeneralNewsNow: () -> Unit = {}
) {
    var mainSection by rememberSaveable { mutableStateOf(GuideMainSection.MEDICATIONS) }
    var newsSubTab by rememberSaveable { mutableStateOf(NewsFeedSubTab.VERIFIED) }
    var selectedFilter by rememberSaveable { mutableStateOf(MedCategoryFilter.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GuideMainSection.entries.forEach { sec ->
                    FilterChip(
                        selected = mainSection == sec,
                        onClick = { mainSection = sec },
                        modifier = Modifier.weight(1f),
                        label = {
                            Text(
                                text = sec.label,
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

        if (mainSection == GuideMainSection.NEWS) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NewsFeedSubTab.entries.forEach { tab ->
                        FilterChip(
                            selected = newsSubTab == tab,
                            onClick = { newsSubTab = tab },
                            modifier = Modifier.weight(1f),
                            label = {
                                Text(
                                    text = tab.label,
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
            if (newsSubTab == NewsFeedSubTab.VERIFIED) {
                verifiedNewsSectionItems(
                    newsCatalog = newsCatalog,
                    lastNewsSyncLabel = lastNewsSyncLabel,
                    isNewsSyncing = isNewsSyncing,
                    newsSyncMessage = newsSyncMessage,
                    onSyncNewsNow = onSyncNewsNow
                )
            } else {
                generalNewsSectionItems(
                    items = generalNews,
                    lastSyncLabel = lastGeneralNewsSyncLabel,
                    isLoading = isGeneralNewsLoading,
                    statusMessage = generalNewsStatusMessage,
                    onSyncNow = onSyncGeneralNewsNow
                )
            }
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
            MedCategoryDropdown(
                selectedFilter = selectedFilter,
                onSelectFilter = { selectedFilter = it }
            )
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
private fun MedCategoryDropdown(
    selectedFilter: MedCategoryFilter,
    onSelectFilter: (MedCategoryFilter) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = true },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, AppColors.ClinicalBlue.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Categoría:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = selectedFilter.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Cambiar ▼",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.ClinicalBlue,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .heightIn(max = 340.dp)
        ) {
            MedCategoryFilter.entries.forEach { filter ->
                val isSelected = filter == selectedFilter
                DropdownMenuItem(
                    text = {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (isSelected) AppColors.ClinicalBlue else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Start
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelectFilter(filter)
                    }
                )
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
                    contentColor = AppColors.OnClinicalBlueContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Estatus regulatorio: ${med.regulatoryStatus}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.OnClinicalBlueContainer,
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
                    contentColor = AppColors.OnSosRedContainer,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, AppColors.SosRed.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "⚠️ ${med.criticalWarning}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.OnSosRedContainer,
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
