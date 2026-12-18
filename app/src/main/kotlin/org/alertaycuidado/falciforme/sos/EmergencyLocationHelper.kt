package org.alertaycuidado.falciforme.sos

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.alertaycuidado.falciforme.data.local.PatientProfile
import org.alertaycuidado.falciforme.domain.Phase2ClinicalTools
import org.alertaycuidado.falciforme.domain.SosCoordinates
import org.alertaycuidado.falciforme.ui.theme.AppColors
import kotlin.coroutines.resume
import kotlin.math.roundToInt

private enum class ShareChannel {
    WHATSAPP,
    SMS
}

object EmergencyLocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchBestLocation(context: Context, timeoutMs: Long = 3500L): SosCoordinates? {
        if (!hasLocationPermission(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val now = System.currentTimeMillis()

        val providers = buildList {
            runCatching { addAll(lm.getProviders(true)) }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add("fused")
            add(LocationManager.PASSIVE_PROVIDER)
        }.distinct()

        val cachedBest = findBestLastKnownLocation(lm, providers)
        if (cachedBest != null && (now - cachedBest.time) in 0L..120_000L) {
            return cachedBest.toSosCoordinates(now)
        }

        val fresh = withTimeoutOrNull(timeoutMs) {
            requestSingleFreshLocation(lm, providers)
        }
        val chosen = fresh ?: findBestLastKnownLocation(lm, providers) ?: return null
        return chosen.toSosCoordinates(System.currentTimeMillis())
    }

    @SuppressLint("MissingPermission")
    private fun findBestLastKnownLocation(lm: LocationManager, providers: List<String>): Location? {
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
            val currentBest = best
            if (currentBest == null) {
                best = loc
            } else {
                val timeDiff = loc.time - currentBest.time
                val isMuchNewer = timeDiff > 120_000L
                val isSimilarTimeBetterAcc = timeDiff >= -60_000L && loc.accuracy < currentBest.accuracy
                if (isMuchNewer || isSimilarTimeBetterAcc) {
                    best = loc
                }
            }
        }
        return best
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFreshLocation(
        lm: LocationManager,
        providers: List<String>
    ): Location? = suspendCancellableCoroutine { cont ->
        val activeProviders = providers.filter {
            it != LocationManager.PASSIVE_PROVIDER && runCatching { lm.isProviderEnabled(it) }.getOrDefault(false)
        }
        if (activeProviders.isEmpty()) {
            cont.resume(null)
            return@suspendCancellableCoroutine
        }

        var resumed = false
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (!resumed && cont.isActive) {
                    resumed = true
                    runCatching { lm.removeUpdates(this) }
                    cont.resume(location)
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        cont.invokeOnCancellation {
            runCatching { lm.removeUpdates(listener) }
        }

        var registeredAny = false
        for (provider in activeProviders) {
            val registered = runCatching {
                lm.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
                true
            }.getOrDefault(false)
            if (registered) registeredAny = true
        }
        if (!registeredAny && !resumed && cont.isActive) {
            resumed = true
            cont.resume(null)
        }
    }

    private fun Location.toSosCoordinates(nowMillis: Long): SosCoordinates {
        val ageMin = ((nowMillis - time).coerceAtLeast(0L)) / 60_000L
        return SosCoordinates(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = if (hasAccuracy()) accuracy.roundToInt() else null,
            ageMinutes = ageMin
        )
    }

    fun sendSosViaSms(context: Context, rawPhone: String, message: String) {
        val cleanPhone = rawPhone.trim().filter { it.isDigit() || it == '+' }
        val smsUri = Uri.parse("smsto:$cleanPhone")
        val smsIntent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(smsIntent)
            true
        }.getOrDefault(false)
        if (!launched) {
            launchGenericShare(context, message, "Enviar ubicación SOS por mensaje")
        }
    }

    fun sendSosViaWhatsApp(
        context: Context,
        rawPhone: String,
        countryCode: String,
        message: String
    ) {
        val normalized = Phase2ClinicalTools.normalizeWhatsAppPhone(rawPhone, countryCode)
        val encodedText = Uri.encode(message)
        val waUrl = if (normalized.isNotEmpty()) {
            "https://wa.me/$normalized?text=$encodedText"
        } else {
            "https://wa.me/?text=$encodedText"
        }

        val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in packages) {
            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val ok = runCatching {
                context.startActivity(waIntent)
                true
            }.getOrDefault(false)
            if (ok) return
        }

        // Respaldo universal si WhatsApp no está instalado.
        launchGenericShare(context, message, "Enviar ubicación SOS")
    }

    private fun launchGenericShare(context: Context, message: String, chooserTitle: String) {
        runCatching {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }
}

@Composable
fun SosGpsShareSection(
    profile: PatientProfile,
    compact: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isFetching by remember { mutableStateOf(false) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var pendingChannel by remember { mutableStateOf<ShareChannel?>(null) }

    fun triggerLocationAndSend(channel: ShareChannel) {
        if (isFetching) return
        scope.launch {
            isFetching = true
            statusNote = "📡 Obteniendo ubicación GPS (máx. 3.5 s)..."
            val coords = runCatching {
                EmergencyLocationHelper.fetchBestLocation(context, timeoutMs = 3500L)
            }.getOrNull()
            val message = Phase2ClinicalTools.buildSosEmergencyMessage(profile, coords)
            statusNote = if (coords != null) {
                "📍 Ubicación lista · Abriendo ${if (channel == ShareChannel.WHATSAPP) "WhatsApp" else "SMS"}..."
            } else {
                "⚠️ Sin señal GPS · Enviando tarjeta clínica por ${if (channel == ShareChannel.WHATSAPP) "WhatsApp" else "SMS"}..."
            }
            isFetching = false
            when (channel) {
                ShareChannel.WHATSAPP -> EmergencyLocationHelper.sendSosViaWhatsApp(
                    context = context,
                    rawPhone = profile.emergencyContactPhone,
                    countryCode = profile.countryCode,
                    message = message
                )
                ShareChannel.SMS -> EmergencyLocationHelper.sendSosViaSms(
                    context = context,
                    rawPhone = profile.emergencyContactPhone,
                    message = message
                )
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val channel = pendingChannel
        pendingChannel = null
        if (channel != null) {
            triggerLocationAndSend(channel)
        }
    }

    fun onChannelClick(channel: ShareChannel) {
        if (EmergencyLocationHelper.hasLocationPermission(context)) {
            triggerLocationAndSend(channel)
        } else {
            pendingChannel = channel
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val cardBg = if (compact) MaterialTheme.colorScheme.surface else AppColors.ClinicalBlueContainer
    val cardFg = if (compact) MaterialTheme.colorScheme.onSurface else AppColors.OnClinicalBlueContainer
    val mutedFg = if (compact) MaterialTheme.colorScheme.onSurfaceVariant else AppColors.OnClinicalBlueContainer.copy(alpha = 0.82f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = cardBg,
        contentColor = cardFg,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(if (compact) 10.dp else 12.dp)) {
            Text(
                text = if (compact) {
                    "📍 Enviar mi ubicación GPS en silencio (sin sirena):"
                } else {
                    "📍 Enviar Ubicación GPS y Datos al Contacto de Emergencia:"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = cardFg
            )
            if (!compact) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Funciona incluso sin internet vía SMS. Si el GPS no responde en 3.5 s, envía la alerta clínica de inmediato.",
                    fontSize = 11.sp,
                    color = mutedFg
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onChannelClick(ShareChannel.WHATSAPP) },
                    enabled = !isFetching,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.SolidGreenButton)
                ) {
                    Text(
                        text = if (isFetching) "Buscando..." else "💬 WhatsApp + GPS",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                OutlinedButton(
                    onClick = { onChannelClick(ShareChannel.SMS) },
                    enabled = !isFetching,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (isFetching) "Buscando..." else "✉️ SMS + GPS",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = AppColors.ClinicalBlue,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            statusNote?.let { note ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = note,
                    fontSize = 11.sp,
                    color = cardFg,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
