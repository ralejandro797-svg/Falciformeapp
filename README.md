# Alerta y Cuidado Falciforme

Aplicación móvil Android gratuita, sin anuncios ni fines de lucro, diseñada con enfoque **offline-first** para acompañar a familias, cuidadores y pacientes con **Enfermedad de Células Falciformes (Drepanocitosis)** en **México y América Latina**.

> **Aviso Médico y Ético Rector:** Esta aplicación es exclusivamente educativa y de registro personal local. **No diagnostica, no receta dosis ni sustituye al hematólogo o a los servicios de Urgencias.** Todo ajuste de tratamiento debe validarse siempre con un médico especialista.

---

## Módulos Principales (Versión 1.3 · Fases 1 a 4)

1. **🚨 SOS y Urgencias (100% offline + GPS):**
   - Activación rápida anti-accidentes (*Mantener 2 segundos* o *Deslizar*).
   - Alarma sonora por canal de alarmas, vibración continua, mensaje de voz en español (`TextToSpeech`), pantalla brillante al 100% y **Pantalla para el Médico de Urgencias**.
   - Envío en 1 toque de **ubicación GPS por WhatsApp o SMS** al contacto de emergencia (con envío inmediato sin bloqueo si no hay señal).
   - **Semáforo clínico:** 14 Alertas Rojas, 7 Alertas Amarillas, palpación del bazo en 9 pasos y diferenciación entre **vaso-oclusión falciforme** y **trombosis venosa real (TVP / embolia pulmonar)**.

2. **🛡️ Escudo Preventivo, Etapas y Radar de Clima/Altitud:**
   - Genotipos (`HbSS`, `HbSβ⁰`, `HbSC`, `HbSβ⁺`, `HbAS`), tamiz neonatal, ruta por etapas desde `0–3 meses` hasta `Adultez 18+` (incluida guía OMS junio 2025 de embarazo/posparto), herencia genética, cirugía/escuela y checklist interactivo de viaje en avión.
   - **Radar preventivo Open-Meteo (sin API key ni tarjeta):** detecta altitud (`> 1,500 m`), frío, cambios bruscos de temperatura y calor extremo, con soporte de **aclimatación por residencia (`Vivo aquí`)** y consulta de cualquier ciudad destino.

3. **💧 Nutrición Funcional, Hidratación y Semáforo de Remedios:**
   - Calculadora rápida de hidratación por peso corporal (`kg`) con regla de lactancia exclusiva en menores de 6 meses.
   - Hipermetabolismo, prevención anti-*Salmonella*, alerta roja contra megadosis de vitamina C en sobrecarga férrica y **Semáforo de 30 Remedios Populares y Mitos en LatAm** (verde, amarillo y rojo).

4. **💊 Guía de Fármacos, Vacunas y Noticias Verificadas:**
   - 42 fichas indexadas por Denominación Común Internacional (DCI) y nombres comerciales en LatAm: profilaxis, vacunas reforzadas (incluido *Beyfortus* / nirsevimab contra VSR), *Hidroxiurea*, quelantes de hierro, analgesia segura, terapias curativas (*Casgevy*, *Lyfgenia*, *Mitapivat*, *Etavopivat*, *Pociredir*, *Inclacumab*, *BEAM-101*) y alertas regulatorias (*Voxelotor / Oxbryta* retirado en sept. 2024).
   - Sección **Noticias, Avances y Esperanza** con caché offline y sincronización segura exclusiva desde este repositorio oficial (`remote_feed_template/noticias_falciforme.json`).

5. **📋 Mi Ficha Clínica Local (SQLite 100% privado en el teléfono):**
   - **Ficha Basal**, **Bitácora de Dolor** (`0–10` con alertas por zona crítica), **Recordatorios locales** (`AlarmManager` con reprogramación tras reinicio o cambio horario), **Exportación nativa de 3 PDFs** (Resumen Clínico, Carta de Viaje/Avión y Carta para Escuela/Guardería), **Historial de Transfusiones** (con detector automático de ventana de 21 días por DHTR/hiperhemólisis) y **Gráficas de Tendencia + Orientación Educativa de Laboratorio**.

---

## Estructura del Repositorio

* `app/`: Código fuente Android (Kotlin + Jetpack Compose Material 3), catálogos clínicos JSON offline (`app/src/main/assets/clinical/`) y pruebas unitarias (`ClinicalCatalogAndLogicTest.kt`).
* `docs_clinicos/`: Base documental clínica en Markdown respaldada con guías UCSF/CDPH 2024, ASH, OMS, CDC y PECARN/NIH.
* `remote_feed_template/`: Plantilla JSON oficial (`noticias_falciforme.json`) leída por la app para actualizar la sección de Noticias sin publicar una nueva APK.
* `PLAN_PROYECTO.md`: Documento maestro de planificación y arquitectura.

---

## Compilación y Pruebas

Requisitos estándar: **OpenJDK 21** + **Android SDK (API 36)** (no requiere Android Studio, aunque es 100% compatible con él).

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```
