package org.alertaycuidado.falciforme.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.domain.ClinicalCalculators
import org.alertaycuidado.falciforme.model.EmergencyCountry
import org.alertaycuidado.falciforme.model.SosConfig
import org.alertaycuidado.falciforme.sos.SosAudioState
import org.alertaycuidado.falciforme.sos.SosGpsShareSection
import org.alertaycuidado.falciforme.ui.components.BulletListBlock
import org.alertaycuidado.falciforme.ui.components.dialPhoneNumber
import org.alertaycuidado.falciforme.ui.theme.AppColors

@Composable
fun SosActiveOverlay(
    sosConfig: SosConfig?,
    profile: PatientProfile,
    country: EmergencyCountry?,
    audioState: SosAudioState,
    onSilenceSound: () -> Unit,
    onReactivateAlarm: () -> Unit,
    onOpenDoctorScreen: () -> Unit,
    onCloseSos: () -> Unit
) {
    val context = LocalContext.current
    var showCloseConfirm by remember { mutableStateOf(false) }

    // Evita que un toque accidental en "Atrás" cierre la alerta en plena crisis.
    BackHandler { showCloseConfirm = true }

    if (showCloseConfirm) {
        AlertDialog(
            onDismissRequest = { showCloseConfirm = false },
            title = { Text("¿Cerrar la alerta SOS?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Ciérrala solo si la persona ya está recibiendo ayuda o fue una activación por error.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showCloseConfirm = false
                    onCloseSos()
                }) {
                    Text("Sí, cerrar alerta", color = AppColors.SosRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Button(
                    onClick = { showCloseConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidRedButton)
                ) {
                    Text("Seguir con la alerta", color = Color.White)
                }
            }
        )
    }

    DisposableEffect(Unit) {
        val activity = context.findActivity()
        val window = activity?.window
        val previousBrightness = window?.attributes?.screenBrightness ?: -1f
        if (window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val attrs = window.attributes
            attrs.screenBrightness = 1.0f
            window.attributes = attrs
        }
        onDispose {
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val attrs = window.attributes
                attrs.screenBrightness = previousBrightness
                window.attributes = attrs
            }
        }
    }

    val doList = sosConfig?.doList ?: listOf(
        "Abrigarme con chamarra o manta (el frío empeora la crisis).",
        "Darme agua natural a sorbos SOLO si estoy despierto y puedo tragar.",
        "Ayudarme a sentar o recostar cómodo, sin apretar la zona que duele.",
        "Llamar a mi familiar o al número de emergencias, o trasladarme a Urgencias.",
        "Mostrar la Pantalla para el Médico al llegar al hospital."
    )
    val dontList = sosConfig?.dontList ?: listOf(
        "NUNCA aplicar hielo, compresas frías ni agua fría en la zona de dolor.",
        "NO dar bebidas con cafeína o alcohol, ni líquidos si estoy somnoliento o vomitando.",
        "NO ignorar mi dolor aunque no vea sangre ni heridas externas.",
        "NO dar aspirina a niños o adolescentes."
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        // High-contrast top red banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.BrandTopBarRed)
                .padding(16.dp)
        ) {
            Button(
                onClick = if (audioState.isSilenced) onReactivateAlarm else onSilenceSound,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (audioState.isSilenced) Color(0xFF263238) else Color(0xFFFFD600),
                    contentColor = if (audioState.isSilenced) Color.White else Color.Black
                )
            ) {
                Text(
                    text = if (audioState.isSilenced) {
                        "🔊 Sonido silenciado · Tocar para activar alarma"
                    } else {
                        "🔇 YA ME ESTÁN AYUDANDO (SILENCIAR SONIDO)"
                    },
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (profile.nameOrInitials.isNotBlank() || profile.baselineHbGdl.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = AppColors.ClinicalBlueContainer,
                    contentColor = AppColors.OnClinicalBlueContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AppColors.ClinicalBlue)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "DATOS DEL PACIENTE",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = AppColors.ClinicalBlue
                        )
                        val infoParts = buildList {
                            if (profile.nameOrInitials.isNotBlank()) add("Paciente: ${profile.nameOrInitials}")
                            if (profile.birthDateIso.isNotBlank() || profile.ageYears.isNotBlank()) {
                                add("Edad: ${ClinicalCalculators.resolveAgeDisplay(profile.birthDateIso, profile.ageYears)}")
                            }
                            add("Genotipo: ${profile.genotype}")
                            if (profile.baselineHbGdl.isNotBlank()) add("Hb basal sana: ${profile.baselineHbGdl} g/dL")
                            if (profile.allergies.isNotBlank()) add("Alergias: ${profile.allergies}")
                        }
                        Text(
                            text = infoParts.joinToString(" · "),
                            color = AppColors.OnClinicalBlueContainer,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AppColors.SafeGreenContainer,
                contentColor = AppColors.OnSafeGreenContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, AppColors.SafeGreen)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    BulletListBlock(
                        heading = "✅ QUÉ HACER (SÍ)",
                        items = doList,
                        headingColor = AppColors.SafeGreen,
                        bulletPrefix = "✓",
                        textColor = AppColors.OnSafeGreenContainer
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AppColors.SosRedContainer,
                contentColor = AppColors.OnSosRedContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, AppColors.SosRed)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    BulletListBlock(
                        heading = "⛔ QUÉ NO HACER (NUNCA)",
                        items = dontList,
                        headingColor = AppColors.SosRed,
                        bulletPrefix = "✕",
                        textColor = AppColors.OnSosRedContainer
                    )
                }
            }

            val emergencyPhone = country?.primaryNumber ?: "911"
            val countryName = country?.name ?: "Local"

            val hasEmergencyPhone = profile.emergencyContactPhone.isNotBlank()
            val hasHematologistPhone = profile.hematologistPhone.isNotBlank()

            if (hasEmergencyPhone) {
                Button(
                    onClick = { dialPhoneNumber(context, profile.emergencyContactPhone) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidBlueButton)
                ) {
                    val contactLabel = buildString {
                        append("📞 Llamar a ")
                        append(profile.emergencyContactName.ifBlank { "Familiar" })
                        if (profile.emergencyContactRelation.isNotBlank()) {
                            append(" (${profile.emergencyContactRelation})")
                        }
                        append(": ${profile.emergencyContactPhone}")
                    }
                    Text(
                        text = contactLabel,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (hasHematologistPhone) {
                Button(
                    onClick = { dialPhoneNumber(context, profile.hematologistPhone) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidGreenButton)
                ) {
                    val hematologistLabel = "🩺 Llamar a " +
                        profile.hematologistName.ifBlank { "Hematólogo tratante" } +
                        ": ${profile.hematologistPhone}"
                    Text(
                        text = hematologistLabel,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (!hasEmergencyPhone || !hasHematologistPhone) {
                val missingText = when {
                    !hasEmergencyPhone && !hasHematologistPhone ->
                        "Tip: Agrega el teléfono de tu familiar de emergencia y de tu hematólogo tratante en 'Mi Ficha → Ficha Basal' para llamarlos en 1 toque desde aquí."
                    !hasEmergencyPhone ->
                        "Tip: Agrega el teléfono de tu familiar de emergencia en 'Mi Ficha → Ficha Basal' para llamarlo en 1 toque desde aquí."
                    else ->
                        "Tip: Agrega el teléfono de tu hematólogo tratante en 'Mi Ficha → Ficha Basal' para llamarlo en 1 toque desde aquí."
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = AppColors.AmberContainer,
                    contentColor = AppColors.OnAmberContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = missingText,
                        fontSize = 12.sp,
                        color = AppColors.OnAmberContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            SosGpsShareSection(profile = profile, compact = false)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { dialPhoneNumber(context, emergencyPhone) },
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidRedButton)
                ) {
                    Text(
                        text = "🚑 Llamar $emergencyPhone ($countryName)",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Button(
                onClick = onOpenDoctorScreen,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidTealButton)
            ) {
                Text(
                    text = "🩺 Abrir Pantalla para el Médico de Urgencias",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }

            OutlinedButton(
                onClick = { showCloseConfirm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Cerrar Tarjeta SOS y volver a la app",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
