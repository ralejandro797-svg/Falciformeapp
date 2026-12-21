package org.alertaycuidado.falciforme.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.data.local.TransfusionRecord
import org.alertaycuidado.falciforme.domain.ClinicalCalculators
import org.alertaycuidado.falciforme.domain.TransfusionRiskWindow
import org.alertaycuidado.falciforme.model.DoctorGuidelineItem
import org.alertaycuidado.falciforme.ui.components.BulletListBlock
import org.alertaycuidado.falciforme.ui.components.dialPhoneNumber
import org.alertaycuidado.falciforme.ui.theme.AppColors

@Composable
fun DoctorEmergencyOverlay(
    profile: PatientProfile,
    lastTransfusion: TransfusionRecord?,
    transfusionRiskWindow: TransfusionRiskWindow?,
    guidelines: List<DoctorGuidelineItem>,
    onClose: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = AppColors.SolidBlueButton
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🩺 Pantalla para el Médico de Urgencias",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "Resumen clínico basal y pautas ASH / OMS / PECARN / UCSF",
                        color = Color(0xFFBBDEFB),
                        fontSize = 12.sp
                    )
                }
                OutlinedButton(
                    onClick = onClose,
                    border = BorderStroke(1.dp, Color.White)
                ) {
                    Text("Cerrar", color = Color.White)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (transfusionRiskWindow?.isWithin21Days == true) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = AppColors.SosRedContainer,
                    contentColor = AppColors.OnSosRedContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(2.dp, AppColors.SosRed)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "⚠️ ALERTA DHTR / HIPERHEMÓLISIS (ÚLTIMOS 21 DÍAS)",
                            color = AppColors.SosRed,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Última transfusión registrada hace ${transfusionRiskWindow.daysSinceTransfusion} días (${transfusionRiskWindow.lastDateFormatted}). Si acude con dolor, fiebre, orina oscura o caída de Hb por debajo de su nivel pre-transfusional, sospechar Reacción Hemolítica Transfusional Tardía / Síndrome de Hiperhemólisis antes de volver a transfundir (ASH 2020).",
                            color = AppColors.OnSosRedContainer,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, AppColors.ClinicalBlue.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "BLOQUE A — FICHA CLÍNICA BASAL (DATO LOCAL)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = AppColors.ClinicalBlue
                    )
                    ClinicalDataRow("Paciente", profile.nameOrInitials.ifBlank { "No registrado" })
                    ClinicalDataRow(
                        "Edad / Peso",
                        "${ClinicalCalculators.resolveAgeDisplay(profile.birthDateIso, profile.ageYears)} · ${profile.weightKg.ifBlank { "--" }} kg"
                    )
                    ClinicalDataRow("Genotipo", profile.genotype.ifBlank { "No especificado" })
                    Surface(
                        color = AppColors.AmberContainer,
                        contentColor = AppColors.OnAmberContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "★ HEMOGLOBINA BASAL EN ESTADO SANO: ${profile.baselineHbGdl.ifBlank { "No registrada" }} g/dL" +
                                if (profile.baselineHbDate.isNotBlank()) " (${profile.baselineHbDate})" else "",
                            fontWeight = FontWeight.Bold,
                            color = AppColors.OnAmberContainer,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    ClinicalDataRow(
                        "Grupo / Fenotipo Extendido",
                        profile.bloodTypeAndPhenotype.ifBlank { "Sin registro — solicitar Rh (C/c, E/e) y Kell (K) si aplica" }
                    )
                    ClinicalDataRow(
                        "Aloanticuerpos conocidos",
                        profile.alloantibodies.ifBlank { "Ninguno registrado" }
                    )
                    ClinicalDataRow(
                        "Medicamentos diarios",
                        profile.dailyMedications.ifBlank { "Sin registro" }
                    )
                    ClinicalDataRow(
                        "Plan analgésico basal",
                        profile.homePainPlan.ifBlank { "Sin plan individualizado cargado" }
                    )
                    ClinicalDataRow(
                        "Alergias",
                        profile.allergies.ifBlank { "Ninguna registrada" }
                    )
                    ClinicalDataRow(
                        "Última transfusión",
                        lastTransfusion?.let { "${it.transfusionDate} (${it.transfusionType})" }
                            ?: "Ninguna registrada"
                    )
                    ClinicalDataRow(
                        "Antecedentes de riesgo",
                        profile.riskHistory.ifBlank { "Sin registro" }
                    )
                    ClinicalDataRow(
                        "Hematólogo / Centro",
                        buildString {
                            append(profile.hematologistName.ifBlank { "Sin registro" })
                            if (profile.hematologistPhone.isNotBlank()) append(" · ${profile.hematologistPhone}")
                        }
                    )

                    if (profile.hematologistPhone.isNotBlank()) {
                        Button(
                            onClick = { dialPhoneNumber(context, profile.hematologistPhone) },
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidTealButton),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("📞 Llamar a Hematólogo Tratante", color = Color.White)
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Estimado equipo médico y de enfermería: Esta persona vive con Enfermedad de Células Falciformes (Drepanocitosis). Con todo respeto, compartimos los puntos prioritarios de las guías internacionales (ASH, OMS, PECARN y UCSF/CDPH) para su atención segura:",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(12.dp)
                )
            }

            guidelines.forEach { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "${item.number}. ${item.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.ClinicalBlue
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        BulletListBlock(items = item.bullets)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ClinicalDataRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
