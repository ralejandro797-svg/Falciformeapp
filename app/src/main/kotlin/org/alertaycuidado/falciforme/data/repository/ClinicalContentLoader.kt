package org.alertaycuidado.falciforme.data.repository

import android.content.Context
import kotlinx.serialization.json.Json
import org.alertaycuidado.falciforme.model.EmergencyCatalog
import org.alertaycuidado.falciforme.model.MedicationsCatalog
import org.alertaycuidado.falciforme.model.NutritionAndRemediesCatalog
import org.alertaycuidado.falciforme.model.StagesClimateTravelCatalog

data class AllClinicalContent(
    val emergency: EmergencyCatalog,
    val medications: MedicationsCatalog,
    val nutritionAndRemedies: NutritionAndRemediesCatalog,
    val stagesClimateTravel: StagesClimateTravelCatalog
)

class ClinicalContentLoader(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun loadAll(): AllClinicalContent {
        return AllClinicalContent(
            emergency = decodeAsset("clinical/emergencias_y_semaforo.json"),
            medications = decodeAsset("clinical/medicamentos_y_vacunas.json"),
            nutritionAndRemedies = decodeAsset("clinical/nutricion_y_remedios.json"),
            stagesClimateTravel = decodeAsset("clinical/etapas_clima_y_viajes.json")
        )
    }

    private inline fun <reified T> decodeAsset(assetPath: String): T {
        val text = context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
        return json.decodeFromString(text)
    }
}
