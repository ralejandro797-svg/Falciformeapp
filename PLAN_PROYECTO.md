# Documento Maestro de Planificación: Alerta y Cuidado Falciforme

> **Estado del Proyecto:** Fases 1 a 4 Completadas — Versión 1.3 Construida y Compilada (Guía Offline + SOS GPS + Bitácora/PDFs/Recordatorios + Noticias/Clima Open-Meteo + Gráficas y Orientación Educativa de Laboratorios)  
> **Nombre Oficial:** Alerta y Cuidado Falciforme *(Título sugerido en Google Play: "Alerta y Cuidado Falciforme: Guía y SOS")*  
> **Package ID:** `org.alertaycuidado.falciforme`  
> **Ámbito:** México y América Latina (comunidad hispanohablante)  
> **Costo:** 100% gratuita, sin anuncios, sin suscripciones y sin fines de lucro  

---

## 1. Visión, Propósito e Identidad del Proyecto

### 1.1 Propósito
Crear una herramienta móvil Android gratuita, clara y confiable para pacientes, padres, cuidadores, familiares y docentes sobre la **Enfermedad de Células Falciformes (Drepanocitosis)**. Su objetivo es transformar información médica compleja y dispersa en **acciones rápidas de emergencia y prevención cotidiana**, explicando por qué situaciones normales para otras personas —como el frío, las infecciones respiratorias de temporada, la deshidratación, el ejercicio intenso, la altitud, la inmovilidad prolongada o viajar en avión— pueden poner en riesgo grave la vida de quien vive con esta condición.

### 1.2 Aviso Médico y Ético Rector (Cumplimiento Google Play Health Policy)
Este aviso será visible desde la primera apertura de la aplicación y en las pantallas clínicas:

* **Herramienta educativa y de registro personal:** Esta aplicación **no diagnostica, no sustituye la consulta médica ni prescribe dosis individualizadas de medicamentos**. No somos médicos ni pretendemos reemplazar al hematólogo o equipo de salud.
* **Cada paciente es distinto:** La anemia de células falciformes se manifiesta de forma muy diferente según el genotipo (`SS`, `SC`, `Sβ⁰`, `Sβ⁺`) y los factores propios de cada persona; lo que para alguien es leve, para otra persona (incluso un signo aparentemente pequeño como un dedo hinchado en un bebé) puede requerir hospitalización urgente.
* **Respaldo en fuentes oficiales:** Cada sección clínica mostrará la fuente de referencia y su fecha de última revisión (Guías UCSF Benioff Children's Hospital Oakland / CDPH 2024, OMS, CDC, ASH, FDA/COFEPRIS), complementada con revisión de especialistas y vivencias reales de pacientes y familias en Latinoamérica.

---

## 2. Principios de Arquitectura y Entorno Técnico

1. **Offline-First y Privacidad 100% Local:**
   * Toda la información crítica de consulta, el **Botón SOS** y los **registros clínicos personales** funcionan **sin conexión a internet** (indispensable en aviones, traslados, zonas rurales o salas de urgencias con poca señal).
   * Los datos ingresados (perfil basal, análisis de sangre, transfusiones) se guardan **exclusivamente dentro del teléfono del usuario**.
   * **Cero cuentas obligatorias, cero correos y cero costos de servidor**, garantizando que la app pueda mantenerse gratuita de forma indefinida y reduciendo riesgos legales de almacenamiento de datos médicos en la nube.
   * La conexión a internet se utiliza únicamente de forma opcional para actualizar la sección de **Noticias** (guardando copia en caché offline) y, en fases posteriores, para alertas de clima/altitud.
2. **Interfaz Unificada Universal (Sin dividir cuentas por rol):**
   * Un único catálogo completo y humano accesible para cualquier persona (padres, cuidadores, adolescentes, adultos o maestros), evitando ocultar información útil según quien abra la app.
   * La información evolutiva se organiza con pestañas abiertas por **etapas de edad**: `0–3 meses`, `3–12 meses`, `1–5 años`, `6–12 años`, `Adolescencia (13–17)` y `Adultez (18+)`.
3. **Regionalización para México y América Latina:**
   * Unidades métricas estándar: grados **Celsius (`°C`)** como principales, peso en **kilogramos (`kg`)** y altitud en **metros sobre el nivel del mar (`m`)**.
   * Medicamentos indexados siempre por su **Nombre Genérico Internacional (DCI)** como título principal, acompañados de una ficha de **nombres comerciales frecuentes por país/región**.
   * Selector de país para ajustar el número de emergencias local (`911` por defecto en México y gran parte de LatAm).
4. **Stack Técnico Android Propuesto:**
   * **Lenguaje y UI:** Kotlin + Jetpack Compose (Material 3, tipografía legible, alto contraste pensado para momentos de estrés o baja visión).
   * **Base de datos local:** Room (SQLite estructurado para perfil basal, laboratorios, transfusiones y futuras bitácoras).
   * **Catálogo de conocimiento:** Archivos JSON locales versionados y estructurados, fáciles de auditar, corregir y ampliar junto con médicos hematólogos y asociaciones de pacientes.
   * **Funciones nativas offline:** `TextToSpeech` (voz automática en español) + reproducción de alarma sonora de alta prioridad en el SOS; `PdfDocument` nativo para generación de reportes en Fase 2.
5. **Entorno de Desarrollo Oficial — Camino A (Modo Ligero):**
   * Se trabajará sin necesidad de instalar Android Studio completo, usando **OpenJDK 21/17** + **`android` CLI** oficial + **Android SDK** + **Gradle**.
   * La inspección visual de interfaces y pruebas en dispositivo físico o emulador se realiza directamente desde Antigravity mediante **Compose Preview** y **Android Device Hub**.
   * El proyecto sigue 100% la estructura estándar oficial de Android/Gradle, por lo que **es totalmente compatible con abrirse en Android Studio en cualquier momento futuro** (por ejemplo, al preparar la firma y publicación en Google Play).

---

## 3. Especificación Funcional de los Módulos

### Módulo 1 — Emergencia y Reacción Rápida (SOS + Semáforo + Urgencias)
* **Botón SOS de Crisis (Atención Inmediata):**
  * **Activación rápida anti-accidentes:** Mecanismo de *"Mantener presionado 2 segundos"* o *"Deslizar para activar SOS"* para poder usarlo con una sola mano durante una crisis sin activaciones accidentales en el bolsillo o mochila.
  * **Alarma sonora + Voz automática offline:** Dispara un sonido de alerta para atraer la atención inmediata de quienes estén alrededor (escuela, transporte público, calle) y reproduce un mensaje de voz claro en español: *"Emergencia médica. Tengo anemia de células falciformes. Necesito ayuda urgente, por favor lea la pantalla"*.
  * **Control rápido de silencio:** Botón grande y visible de **"Ya me están ayudando (Silenciar sonido)"** para cortar la alarma en cuanto alguien asiste, evitando que el ruido agudo incremente el estrés y empeore la crisis de dolor.
  * **Tarjeta de Auxilio a pantalla completa (brillo al máximo):**
    * *"TENGO ANEMIA DE CÉLULAS FALCIFORMES (NO ES CONTAGIOSO)."*
    * *"QUÉ HACER: Abrigarme, darme agua si estoy consciente, llamar a mi familiar o llevarme a Urgencias."*
    * *"QUÉ NO HACER: NUNCA aplicar hielo ni agua fría en la zona de dolor."*
    * Botones directos de llamada al **Contacto de Emergencia** y al **Servicio de Urgencias local (`911`)**.
* **Semáforo de Señales de Alarma:**
  * **Rojo — Ir a Urgencias de inmediato:** Fiebre `≥ 38.3 °C` (emergencia infecciosa), gripe o tos con dificultad para respirar o dolor en el pecho (riesgo mortal de neumonía / **Síndrome Torácico Agudo**), **dedo, mano o pie hinchado y doloroso** en bebés y niños pequeños (*dactilitis*), signos de **derrame cerebral / ACV** (debilidad súbita, asimetría facial, dificultad para hablar, convulsiones), dolor o inflamación abdominal súbita con palidez extrema (*secuestro esplénico*), signos de **coágulo/trombosis venosa o embolia pulmonar** (hinchazón/dolor unilateral en pierna, falta de aire súbita), y *priapismo* `> 2 horas`.
  * **Amarillo — Llamar al médico hoy:** Temperatura `≥ 37.8 °C` persistente, aumento notorio de ictericia (ojos o piel más amarillos), vómito o diarrea repetida, rechazo a líquidos o medicamentos, dolor leve que no cede en casa.
* **Pantalla para el Médico de Urgencias:**
  * Resume en una sola vista los datos del paciente (genotipo, **hemoglobina basal en estado sano**, alergias, tratamiento actual, últimas transfusiones) y muestra un recordatorio respetuoso de pautas clínicas internacionales (evaluación prioritaria, hidratación, antibioterapia y control analgésico temprano `< 30 min`).

### Módulo 2 — Escudo Preventivo Cotidiano, Nutrición y Semáforo de Remedios (LatAm)
* **Ruta por Edad desde el Nacimiento y los 3 Meses:**
  * Explica por qué los primeros 2–3 meses el bebé suele verse sano gracias a la **Hemoglobina Fetal (HbF)** y por qué a partir de los **3 meses** inicia la vulnerabilidad del bazo.
  * Línea de tiempo de cuidados preventivos: profilaxis con penicilina desde los 2–3 meses, conversación sobre hidroxiurea desde los 9 meses, esquema de vacunación reforzado (Neumococo, Meningococo, *Haemophilus influenzae* tipo b, Influenza anual, COVID-19) e inmunizaciones preventivas poco conocidas pero vitales como **Beyfortus (nirsevimab)** contra el Virus Sincitial Respiratorio (VSR).
  * Calendario de chequeos preventivos por edad: **Doppler Transcraneal (DTC)** anual de los 2 a 16 años, oftalmología anual desde los 10 años, vigilancia renal, ecocardiograma, densidad ósea / Vitamina D y transición a medicina de adultos.
* **Clima, Invierno, Ejercicio, Altitud en LatAm y Viajes en Avión:**
  * Cuidados frente a frío, viento, albercas frías y temporadas invernales de gripe/neumonía.
  * Reglas para actividad física y deportes seguros (descanso a demanda, hidratación continua, ropa térmica adecuada).
  * **Consideración especial de ciudades de gran altitud en México y América Latina (`> 1,500 m`):** Diferencia entre residentes aclimatados y viajeros desde nivel del mar hacia ciudades como CDMX (`2,240 m`), Puebla (`2,135 m`), Toluca (`2,660 m`), Bogotá (`2,640 m`), Quito (`2,850 m`) o La Paz (`3,640 m`), señales de hipoxia por altura y medidas preventivas.
  * **Checklist de Viaje en Avión:** Solo cabinas presurizadas, hidratación intensa, ejercicios de movilidad en el asiento para prevenir coágulos/trombosis, medicamentos esenciales en equipaje de mano, datos de hospital de destino.
  * **Calculadora rápida de hidratación por peso (`kg`)** para días normales vs. días de calor, fiebre, viaje o dolor.
* **Nutrición Funcional y Alimentos Protectores:**
  * Enfoque amplio sin limitar opciones: alimentos y nutrientes con respaldo científico para sostener la médula ósea y reducir estrés oxidativo e inflamación: **folatos naturales** (frijoles, lentejas, espinaca, quelites, aguacate, brócoli), **Vitamina D3 y Calcio** (protección ósea), **Zinc** (crecimiento, inmunidad y cicatrización de úlceras), **Omega-3** (pescados grasos, chía, linaza, nuez), **Magnesio** y **antioxidantes en alimentos frescos** (advirtiendo sobre megadosis de suplementos de Vitamina C si existe sobrecarga de hierro).
  * Hidratación inteligente frente a la *hipostenuria* renal vs. bebidas que deshidratan.
* **Semáforo de Remedios Populares y Mitos en LatAm (3 Niveles):**
  * 🟢 **Verde (Apoyo seguro en casa):** Calor tibio local, baños tibios, masaje suave, respiración/relajación, caldos e hidratación natural.
  * 🟡 **Amarillo (Precaución / Consultar primero al hematólogo):** Suplementos comerciales de L-glutamina, multivitamínicos estrictamente **sin hierro**, infusiones suaves no diuréticas, concentrados de cúrcuma/jengibre/omega-3 en dosis altas, fitomedicamentos en estudio (*Niprisan*, *Ciklavit*), ayunos religiosos.
  * 🔴 **Rojo (Contraindicado / Peligroso):** **Agua de jamaica concentrada abundante y tés diuréticos** (deshidratación silenciosa por hipostenuria), **suplementos o jarabes con hierro sin receta** (riesgo grave de intoxicación/sobrecarga férrica), **compresas de hielo o agua fría** (vasoconstricción y crisis), **aspirina** en cuadros virales infantiles (Síndrome de Reye), hierba de San Juan / extractos que interfieren con fármacos, y "curas milagro" que sustituyan el tratamiento médico.

### Módulo 3 — Guía Médica de Complicaciones, Farmacología Ampliada y Terapias Emergentes
* **Diferenciación clara entre Vaso-oclusión y Coágulos Reales:**
  1. *Vaso-oclusión falciforme:* Glóbulos rojos rígidos en forma de hoz que obstruyen microvasos (episodios de dolor, dactilitis, Síndrome Torácico Agudo, ACV, secuestro esplénico, priapismo).
  2. *Trombosis / Hipercoagulabilidad:* Mayor riesgo de **coágulos venosos reales** (trombosis venosa profunda y embolia pulmonar), detonados por viajes largos en avión, estar sentado inmóvil mucho tiempo, hospitalizaciones, cirugías o anticonceptivos con estrógenos.
* **Mapa de Complicaciones Agudas y Crónicas:**
  * Infecciones graves y meningitis, Síndrome Torácico Agudo y apnea del sueño, secuestro esplénico (**incluyendo guía ilustrada paso a paso para aprender a palpar el bazo**), anemia aguda/crisis aplásica, cálculos biliares e ictericia, riñones y enuresis nocturna, retinopatía, úlceras en piernas/tobillos, necrosis avascular de cadera/hombro e infartos cerebrales silenciosos.
* **Fichas de Medicamentos Ampliadas y Alertas de Seguridad Vigentes:**
  * Penicilina V, Ácido fólico, Hidroxiurea, L-Glutamina, Crizanlizumab, Quelantes de hierro (*Deferasirox*, *Deferoxamina*, *Deferiprona*), analgesia escalonada y manejo intrahospitalario.
  * **Terapias curativas y fármacos emergentes de última generación:** Trasplante de médula ósea/células madre, terapias génicas aprobadas (**Casgevy** CRISPR/BCL11A y **Lyfgenia**), activadores orales de piruvato quinasa en Fase 3 (**Mitapivat** — *RISE UP* — y **Etavopivat** — *HIBISCUS*) e inhibidores anti-P-selectina (**Inclacumab** — *THRIVE*).
  * **Alertas regulatorias actualizadas:** Explicación clara de medicamentos retirados del mercado (por ejemplo, **Voxelotor / Oxbryta**, retirado a nivel mundial en septiembre de 2024 por balance riesgo-beneficio desfavorable) para evitar que familias busquen o consigan información desactualizada.

### Módulo 4 — Ficha Clínica Basal, Exámenes Médicos y Transfusiones (Local)
* **Perfil Basal en Estado Sano:** Tipo de enfermedad (`SS`, `SC`, `Sβ⁰`, `Sβ⁺`, otro), hemoglobina basal habitual (`g/dL`), grupo sanguíneo y fenotipo eritrocitario extendido, peso actual, alergias, medicamentos diarios y teléfonos de contacto.
* **Registro de Principales Resultados de Laboratorio:** Fecha y valores de Hemoglobina, Hematocrito, Reticulocitos, Leucocitos/Neutrófilos, Plaquetas, Bilirrubina, Ferritina sérica, creatinina/función renal y resultados de Doppler Transcraneal.
* **Historial de Transfusiones de Sangre:** Fecha, tipo (simple o recambio/aféresis), hemoglobina pre/post si se conoce, reacciones y conteo acumulado (clave para vigilar sobrecarga de hierro y aloinmunización).

### Módulo 5 — Noticias, Avances y Esperanza (Caché Offline)
* Información verificada y redactada en lenguaje comprensible sobre terapias curativas, avances en vacunas/inmunizaciones, nuevos medicamentos y ensayos clínicos reales (con filtro contra "curas milagro").
* Se sincroniza automáticamente o bajo demanda cuando el dispositivo recupera conexión a internet y queda almacenada localmente para lectura offline.

---

## 4. Hoja de Ruta Completa Actualizada (4 Fases)

### Fase 1 — Versión 1.0: Los 3 Intocables (100% Offline)
Objetivo: Publicar una primera versión sólida, segura, completamente funcional sin internet y lista para salvar tiempo crítico en una urgencia.
1. **Pilar SOS y Urgencias:** Botón SOS (alarma + voz TTS + botón silenciador + Tarjeta de Auxilio), Semáforo de Peligro y Pantalla para Médico de Urgencias.
2. **Pilar Escudo Preventivo, Nutrición y Semáforo de Remedios LatAm:** Ruta por edad/vacunas/**Beyfortus** desde los 0–3 meses, guías de invierno/gripes/neumonías, clima/altitud en LatAm/avión/deporte, calculadora de hidratación por `kg`, alimentos protectores y semáforo ampliado de remedios caseros.
3. **Pilar Guía Clínica + Mi Historial Básico:** Diferencia entre vaso-oclusión y coágulos/trombosis, mapa de complicaciones (incluyendo palpación del bazo), fichas de medicamentos regionalizados con terapias emergentes y alertas vigentes, **Ficha Clínica Basal + Registro local de exámenes clave y transfusiones**, y maqueta de la pestaña **Noticias** lista para contenido inicial offline.

### Fase 2 — Acompañamiento Avanzado, GPS y Exportación PDF
* Envío rápido de ubicación GPS por SMS/WhatsApp al contacto de emergencia desde la pantalla SOS.
* Bitácora de episodios de dolor (escala visual de caritas `0–10`, zona del cuerpo, duración, posible desencadenante y alivio logrado).
* Generador de documentos **PDF** nativos listos para imprimir o compartir por WhatsApp:
  * Resumen Clínico (Laboratorios + Transfusiones + Datos Basales) para consulta médica.
  * Carta Médica de Viaje / Avión (plantilla rellenable para validar con el médico).
  * Guía Rápida / Carta de Necesidades para Escuelas y Guarderías.
* Recordatorios locales de medicación diaria (penicilina, hidroxiurea, quelantes) y citas anuales (Doppler Transcraneal, oftalmólogo).

### Fase 3 — Conectividad Inteligente (Noticias Vivas y Clima/Altitud)
* Conexión ligera de solo lectura a un archivo JSON remoto gratuito (alojado en repositorio público) para actualizar la sección de **Noticias y Avances Médicos** sin depender de actualizar toda la app en la tienda.
* Integración opcional con API meteorológica y de elevación gratuita (*Open-Meteo*, sin costo ni tarjeta) para emitir alertas preventivas locales ante descensos bruscos de temperatura, olas de calor o llegada a ciudades de gran altitud (`> 1,500 m`).

### Fase 4 — Orientación Educativa sobre Resultados de Exámenes Médicos (Futuro)
* Gráficas visuales de tendencia en el teléfono comparando los laboratorios registrados frente al **valor basal sano** de la persona.
* Motor de orientación educativa basado en reglas clínicas validadas por hematólogos (siempre acompañado del aviso destacado de que no sustituye criterio médico):
  * Alerta informativa ante descensos relevantes de hemoglobina respecto al basal habitual del paciente.
  * Recordatorio informativo ante ferritina persistentemente elevada tras múltiples transfusiones para preguntar al hematólogo sobre quelación de hierro.
  * Guía visual sobre cambios esperados o valores de alerta de leucocitos/neutrófilos en seguimiento de hidroxiurea.

---

## 5. Metodología para Integrar Conocimiento de Especialistas y Pacientes

Para nutrir la aplicación de forma ordenada con el conocimiento de los hematólogos y pacientes con quienes tienes contacto, cada nuevo aporte se documentará en 4 campos antes de pasarlo al catálogo de la app:

1. **Tema / Situación cotidiana:** (Ej. *Consumo de agua de jamaica*, *Cuidados en vuelo largo*, *Nombre comercial en Colombia/México*).
2. **Clasificación:** `[Mito Peligroso / Rojo]` | `[Precaución / Amarillo]` | `[Apoyo Seguro / Verde]` | `[Señal de Alarma]` | `[Medicamento Regional]`.
3. **Explicación en lenguaje sencillo + el "Por qué" fisiológico breve.**
4. **Fuente o validación:** Nombre/especialidad de quien lo valida o guía clínica de respaldo.

---

## 6. Política de Orquestación y Optimización de Tokens

Para aprovechar al máximo la capacidad de razonamiento sin desperdiciar cuota ni tokens:
* **Máximo razonamiento (`Gemini 4 Carbon` / nivel `pro`):** Reservado exclusivamente para investigación médica, farmacológica, nutricional, evaluación de remedios caseros, arquitectura de datos clínicos y auditoría de seguridad/cumplimiento Google Play.
* **Ejecución ágil (`Hydrogen` / modelos ligeros):** Reservado para edición estructural de archivos, instalación de herramientas por consola, generación de código Kotlin/Compose rutinario, formateo de JSON y verificación de compilación/pruebas.
