package org.alertaycuidado.falciforme.model

import kotlinx.serialization.Serializable

@Serializable
data class InfoCardItem(
    val title: String,
    val bullets: List<String>,
    val source: String = ""
)

@Serializable
data class SosConfig(
    val voiceScriptTemplate: String,
    val doList: List<String>,
    val dontList: List<String>,
    val lockScreenTip: String
)

@Serializable
data class EmergencyCountry(
    val code: String,
    val name: String,
    val flag: String,
    val primaryNumber: String,
    val spokenNumber: String,
    val alternateInfo: String
)

@Serializable
data class TrafficLightAlert(
    val id: String,
    val number: Int,
    val title: String,
    val summary: String,
    val whyDangerous: String,
    val warningSigns: List<String>,
    val immediateActions: List<String>,
    val criticalDonts: List<String>,
    val source: String
)

@Serializable
data class PalpationStep(
    val stepNumber: Int,
    val title: String,
    val detail: String
)

@Serializable
data class ComparisonRow(
    val feature: String,
    val vasoOcclusion: String,
    val realThrombosis: String
)

@Serializable
data class ThrombosisComparisonGuide(
    val vasoOcclusionSummary: String,
    val realThrombosisSummary: String,
    val triggers: List<String>,
    val comparisonRows: List<ComparisonRow>,
    val preventionTips: List<String>,
    val ashAnticoagulationNote: String
)

@Serializable
data class DoctorGuidelineItem(
    val number: Int,
    val title: String,
    val bullets: List<String>
)

@Serializable
data class EmergencyCatalog(
    val disclaimer: String,
    val sosConfig: SosConfig,
    val countries: List<EmergencyCountry>,
    val redAlerts: List<TrafficLightAlert>,
    val yellowAlerts: List<TrafficLightAlert>,
    val spleenIntroRule: String,
    val spleenPalpationSteps: List<PalpationStep>,
    val thrombosisGuide: ThrombosisComparisonGuide,
    val doctorGuidelines: List<DoctorGuidelineItem>
)

@Serializable
data class MedicationEntry(
    val id: String,
    val categoryCode: String,
    val categoryTitle: String,
    val genericNameDci: String,
    val commercialNamesLatAm: String,
    val mechanismSimple: String,
    val indicativeAges: String,
    val monitoringAndPrecautions: List<String>,
    val criticalWarning: String? = null,
    val regulatoryStatus: String? = null,
    val source: String
)

@Serializable
data class RegulatoryAgency(
    val country: String,
    val agency: String,
    val website: String
)

@Serializable
data class MedicationsCatalog(
    val disclaimer: String,
    val medications: List<MedicationEntry>,
    val safeTransfusionPrinciples: List<InfoCardItem>,
    val regulatoryAgenciesLatAm: List<RegulatoryAgency>
)

@Serializable
data class NutrientGuide(
    val id: String,
    val name: String,
    val whyImportant: String,
    val evidenceSummary: String,
    val latAmFoodSources: List<String>,
    val cautionNote: String? = null
)

@Serializable
data class MealMenuRow(
    val mealTime: String,
    val highDensityOption: String,
    val balancedOption: String
)

@Serializable
data class DrinkItem(
    val name: String,
    val reason: String
)

@Serializable
data class HydrationGuide(
    val hyposthenuriaExplanation: String,
    val safetyRules: List<String>,
    val recommendedDrinks: List<DrinkItem>,
    val dehydratingDrinks: List<DrinkItem>
)

@Serializable
data class RemedyEntry(
    val id: String,
    val number: Int,
    val level: String,
    val name: String,
    val explanationAndWhy: String,
    val safeUseOrDanger: String
)

@Serializable
data class NutritionAndRemediesCatalog(
    val disclaimer: String,
    val metabolismCards: List<InfoCardItem>,
    val nutrientsAndFoods: List<NutrientGuide>,
    val foodSafetyRules: List<InfoCardItem>,
    val complicationDiets: List<InfoCardItem>,
    val sampleMenusLatAm: List<MealMenuRow>,
    val hydrationGuide: HydrationGuide,
    val remediesTrafficLight: List<RemedyEntry>
)

@Serializable
data class GenotypeProfile(
    val code: String,
    val meaning: String,
    val clinicalProfileAndRisks: String
)

@Serializable
data class LifeStageGuide(
    val id: String,
    val ageRangeLabel: String,
    val title: String,
    val highlights: List<InfoCardItem>
)

@Serializable
data class PunnettRow(
    val parents: String,
    val combinations: String,
    val probabilities: String
)

@Serializable
data class AltitudeCity(
    val cityAndCountry: String,
    val altitudeMeters: String,
    val relativeOxygenImpact: String
)

@Serializable
data class AltitudeGuide(
    val intro: String,
    val cities: List<AltitudeCity>,
    val residentVsTraveler: List<String>,
    val hypoxiaWarningSigns: List<String>,
    val emergencySteps: List<String>
)

@Serializable
data class ChecklistTemplateItem(
    val id: String,
    val category: String,
    val title: String,
    val detail: String
)

@Serializable
data class TravelGuide(
    val preTravelTwoWeekRule: String,
    val sections: List<InfoCardItem>,
    val carryOnChecklist: List<ChecklistTemplateItem>
)

@Serializable
data class StagesClimateTravelCatalog(
    val disclaimer: String,
    val genotypes: List<GenotypeProfile>,
    val neonatalScreeningLatAmNote: String,
    val lifeStages: List<LifeStageGuide>,
    val punnettSquares: List<PunnettRow>,
    val surgeryAndSchoolGuides: List<InfoCardItem>,
    val climateGuides: List<InfoCardItem>,
    val altitudeGuide: AltitudeGuide,
    val travelGuide: TravelGuide
)
