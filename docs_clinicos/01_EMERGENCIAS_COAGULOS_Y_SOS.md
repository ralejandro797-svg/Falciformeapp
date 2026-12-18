# 01. Emergencias Médicas, Coágulos (Trombosis) y Especificación del Botón SOS

> **Documento base clínico — Módulo 1 (Emergencia y Reacción Rápida) y Módulo 3 (Vaso-oclusión vs. Trombosis)**  
> **Aplicación:** *Alerta y Cuidado Falciforme* (México y América Latina)  
> **Última revisión documental:** Diciembre 2026  
> **Fuentes clínicas rectoras:** CDPH / UCSF Benioff Children's Hospital Oakland (*Sickle Cell Disease Caregiver Standards*, 2024), American Society of Hematology (ASH — Guías de Dolor Agudo, Enfermedad Cerebrovascular, Soporte Transfusional, Complicaciones Cardiopulmonares y Tromboembolismo Venoso), Organización Mundial de la Salud (OMS / OPS), Centros para el Control y la Prevención de Enfermedades (CDC), NHS (Reino Unido), PECARN / NIH y agencias regulatorias (FDA / COFEPRIS).

---

## ⚠️ Aviso Médico y Ético Rector

Esta guía clínica tiene un propósito **estrictamente educativo, informativo y de orientación rápida** para pacientes, padres, cuidadores, familiares y personal escolar.

1. **No diagnostica ni prescribe:** La aplicación *Alerta y Cuidado Falciforme* **no realiza diagnósticos médicos, no sustituye la valoración presencial en Urgencias ni receta dosis individualizadas de medicamentos**.
2. **Validación obligatoria con el equipo de salud:** Cada persona con Enfermedad de Células Falciformes (Drepanocitosis) tiene características únicas según su genotipo (`HbSS`, `HbSC`, `HbSβ⁰`, `HbSβ⁺`), su hemoglobina basal sana y sus órganos comprometidos. Todo plan de manejo, umbral de temperatura especial en lactantes pequeños y ajuste de medicamentos debe validarse siempre con el **hematólogo tratante o equipo médico**.
3. **Prioridad vital:** Ante cualquier signo de alerta roja descrito en este documento, **no espere a que pase solo ni intente resolverlo únicamente con remedios caseros**; acuda de inmediato al servicio de Urgencias más cercano o llame al número de emergencias local (`911` en México y gran parte de América Latina; ver directorio regional en Sección 1.5).
4. **Unidades métricas estándar:** Toda la información clínica de esta guía utiliza **grados Celsius (`°C`)**, **kilogramos (`kg`)** y **metros sobre el nivel del mar (`m`)**.

---

## 1. Especificación Funcional, Textos y Locución Offline del **Botón SOS de Crisis**

Durante una crisis vaso-oclusiva severa, un evento neurológico o una dificultad respiratoria aguda en la calle, transporte público, escuela o trabajo, el paciente puede sufrir dolor incapacitante o quedar desorientado. El **Botón SOS** está diseñado para operar **100% sin conexión a internet (*offline-first*)**, con interfaz de alto contraste y operación con una sola mano.

### 1.1 Activación Anti-Accidentes y Acceso Rápido
Para evitar disparos involuntarios en el bolsillo o mochila sin dificultar su uso bajo dolor intenso:
* **Opción principal (por defecto):** **Mantener presionado durante 2 segundos** el botón rojo central `"SOS — EMERGENCIA"` (con anillo de progreso visual circular y vibración háptica progresiva de confirmación).
* **Opción alternativa configurable (accesibilidad motriz):** **Deslizar el control de izquierda a derecha** (`"Deslizar para activar SOS"`), ideal si el usuario tiene temblor o dificultad para sostener presión continua.
* **Recomendación de acceso en pantalla bloqueada:** Invitar al usuario durante la configuración inicial de la app a registrar también su diagnóstico, genotipo, hemoglobina basal y contacto de emergencia en la **Ficha Médica / Datos de Emergencia del sistema operativo** (iOS *Health Medical ID* / Android *Información de emergencia*), para que los paramédicos puedan leerlos incluso si el teléfono permanece bloqueado.

### 1.2 Secuencia Automática al Activarse (Audio + Voz + Pantalla)
1. **Brillo y Orientación:** La pantalla sube automáticamente al **100% de brillo** y bloquea el apagado automático mientras la Tarjeta de Auxilio esté activa.
2. **Alarma Sonora Inicial (Prioridad Máxima):** Emite un tono de alerta intermitente claro y audible durante 4–6 segundos (respetando el canal de alarma/multimedia para garantizar audibilidad en espacios públicos) con el único fin de atraer la atención inmediata de quien esté cerca.
3. **Locución de Voz Automática Offline (`TextToSpeech` en español):** Inmediatamente después de la alerta sonora inicial, el sintetizador de voz offline del dispositivo (idioma `es-MX` con respaldo `es-US` / `es-419` / `es-ES`, velocidad `0.92x` para máxima claridad) reproduce en bucle pausado (pausa de 4 segundos entre repeticiones, máximo 3 repeticiones automáticas tras la alerta o hasta presionar silencio) el siguiente guión limpio sin abreviaturas confusas:

> **Guión oficial de voz TTS offline (Modo Crisis General):**  
> *"Emergencia médica. Tengo anemia de células falciformes. No es una enfermedad contagiosa. Estoy sufriendo una crisis grave y necesito ayuda urgente. Por favor, lea la tarjeta en mi pantalla, abrígueme y llame a mi contacto de emergencia o al nueve uno uno. Nunca me ponga hielo ni agua fría."*

*(Nota de implementación UI/TTS: Se recomienda ofrecer un botón secundario `"Repetir mensaje de voz"` por si llega nuevo personal de auxilio o paramédicos después de haber silenciado la alarma, y adaptar el número verbalizado al país configurado por el usuario).*

### 1.3 Control Crítico de Alivio Auditivo
* **Botón prioritario en parte superior de la pantalla SOS (mínimo `56 dp` de altura, contraste alto):**  
  **`🔇 Ya me están ayudando (Silenciar sonido)`**
* **Por qué es indispensable médicamente:** En una crisis vaso-oclusiva, el dolor dispara ansiedad y liberación de adrenalina/catecolaminas que contraen aún más los vasos sanguíneos. Si una alarma estridente sigue sonando cuando ya hay una persona asistiendo al paciente, **aumenta el estrés auditivo y empeora el dolor**. Al tocar este botón:
  * Se detienen al instante la alarma sonora y la locución automática.
  * **Permanece intacta** la Tarjeta de Auxilio visual en pantalla completa con brillo al máximo y los botones de llamada.
  * El botón cambia a un discreto indicador `"Sonido silenciado · Tocar si necesita volver a alertar"`.

### 1.4 Tarjeta de Auxilio a Pantalla Completa (Alto Contraste)

Diseñada con fondo de alto contraste (ej. encabezado rojo emergencia `#B71C1C` con texto blanco `#FFFFFF`, cuerpo blanco puro `#FFFFFF` o gris muy oscuro `#121212` con tipografía grande legible a un brazo de distancia por cualquier transeúnte):

| Bloque en Pantalla | Texto Exacto Propuesto para la App |
| :--- | :--- |
| **Encabezado Principal** | **EMERGENCIA MÉDICA: TENGO ANEMIA DE CÉLULAS FALCIFORMES (NO ES CONTAGIOSO)** |
| **Subtítulo humano breve** | *Mis glóbulos rojos obstruyen la circulación y causan dolor extremo o riesgo vital. Cada minuto cuenta.* |
| **✅ QUÉ HACER (SÍ)** | • **Abrigarme** con chamarra o manta (el frío empeora la crisis).<br>• **Darme agua natural a sorbos** SOLO si estoy completamente despierto, consciente y puedo tragar.<br>• **Ayudarme a sentar o recostar cómodo**, sin apretar la zona que duele.<br>• **Llamar a mi familiar o al número de emergencias**, o trasladarme de inmediato a Urgencias.<br>• **Mostrar la "Pantalla para el Médico"** al llegar al hospital. |
| **⛔ QUÉ NO HACER (NUNCA)** | • **NUNCA aplicar hielo, compresas frías ni agua fría** en la zona de dolor (el frío contrae los vasos sanguíneos y agrava gravemente el taponamiento).<br>• **NO dar bebidas con cafeína o alcohol**, ni líquidos por la boca si estoy somnoliento, confundido o vomitando.<br>• **NO ignorar mi dolor** aunque no vea sangre ni heridas externas.<br>• **NO dar aspirina** a niños o adolescentes. |
| **Acciones Directas (Botones grandes)** | 📞 **Llamar a Contacto de Emergencia:** `[Nombre · Parentesco · Teléfono guardado localmente]`<br>🚑 **Llamar a Emergencias Locales:** `[911 / Número local configurable]`<br>🩺 **Abrir Pantalla para el Médico de Urgencias** *(un toque, sin salir del flujo de auxilio)* |

*(En Fase 2 se integrará debajo un botón adicional para enviar coordenadas GPS por SMS/WhatsApp al contacto de emergencia).*

### 1.5 Directorio de Números de Emergencia Médica en México y América Latina *(Configurable Offline)*

| País | Número de Emergencias Médicas / Ambulancia | Número Único / Alterno |
| :--- | :--- | :--- |
| **México** | **`911`** | Cruz Roja: `065` / `911` |
| **Colombia** | **`123`** *(Línea Única de Emergencias)* | Cruz Roja: `132` |
| **Chile** | **`131`** *(SAMU — Ambulancias)* | Bomberos: `132` · Carabineros: `133` |
| **Argentina** | **`107`** *(SAME — Emergencias Médicas)* | Emergencias generales: `911` |
| **Perú** | **`106`** *(SAMU — Atención Médica Móvil)* | Bomberos / Ambulancia: `116` |
| **Brasil** | **`192`** *(SAMU — Urgencias Médicas)* | Bomberos: `193` |
| **Costa Rica, Ecuador, El Salvador, Honduras, Panamá, Rep. Dominicana, Uruguay, Paraguay** | **`911`** | Verificar servicio local de ambulancia en zonas rurales |
| **Guatemala** | **`122`** *(Bomberos Voluntarios)* / **`123`** *(Municipales)* | Cruz Roja: `125` |
| **Bolivia** | **`165`** *(Ambulancias / Emergencias médicas)* | Policía / Emergencias: `110` / `911` |

---

## 2. Semáforo Clínico Completo de Señales de Alarma

> **Regla de oro para familias:** No espere a que aparezcan varios síntomas juntos. **Un solo signo en Semáforo ROJO** es motivo suficiente para ir de inmediato a Urgencias.

### 🔴 SEMÁFORO ROJO — Urgencias Inmediatas (Ir de inmediato o llamar a Emergencias)

#### 1. Fiebre `≥ 38.3 °C` (Emergencia Infecciosa Fulminante)
* **Por qué es tan peligroso:** En la mayoría de los bebés y niños con drepanocitosis (especialmente genotipos `HbSS` y `HbSβ⁰`), los glóbulos en hoz dañan y cicatrizan el bazo desde los primeros meses de vida (**asplenia funcional**). El bazo es el filtro principal contra bacterias peligrosas encapsuladas como el **neumococo (*Streptococcus pneumoniae*)**, *Haemophilus influenzae* y meningococo. Sin un bazo que funcione bien, una infección que para otro niño sería leve puede avanzar en pocas horas hacia **sepsis fulminante o meningitis**.
* **Qué hacer:** Medir la temperatura con termómetro confiable en axila/frente/oído según la edad (evitar termómetro rectal salvo indicación médica). Si marca **`38.3 °C` o más** (o `≥ 38.0 °C` si el hematólogo fijó un umbral más estricto para bebés muy pequeños), **ir de inmediato a Urgencias**.
* **Errores mortales que evitar:** **Nunca** dar paracetamol o ibuprofeno para "ver si se le baja en casa" antes de llevarlo; bajar la fiebre no elimina la bacteria de la sangre. **Nunca** confiarse porque el paciente toma penicilina diaria o tiene sus vacunas al día: la profilaxis reduce el riesgo, pero no lo elimina por completo.

#### 2. Gripe, tos o infección respiratoria con dificultad para respirar o dolor en el pecho — **Síndrome Torácico Agudo (STA)**
* **Qué es:** Es la **principal causa de muerte y hospitalización en terapia intensiva** en personas con drepanocitosis. Una gripe común de invierno, bronquiolitis por VSR, influenza o neumonía hace que los glóbulos rojos se deformen en los vasos de los pulmones, bloqueando la entrada de oxígeno en un círculo vicioso rápido. Puede iniciar como una gripe normal o aparecer durante una crisis de dolor en casa/hospital.
* **Señales Rojas de Alerta:**
  * Dolor en el pecho, costillas o espalda alta (en niños pequeños, queja continua, irritabilidad al cargarlos o dolor abdominal alto).
  * Respiración rápida, agitada o superficial.
  * Hundimiento de piel entre o debajo de las costillas, o aleteo de las fosas nasales al respirar.
  * Tos persistente, silbidos en el pecho o fiebre acompañada de decaimiento respiratorio.
  * Labios, lengua, uñas o piel alrededor de la boca de color morado, azulado o grisáceo.
  * En quienes tienen oxímetro en casa: lectura **`< 95%`** o una caída de **`3` puntos porcentuales o más** respecto a su valor habitual sano.

#### 3. Dactilitis ("Dedito, mano o pie hinchado y doloroso" en bebés y niños pequeños)
* **Qué es:** También llamado *síndrome mano-pie*. Ocurre cuando glóbulos en hoz taponan los diminutos vasos de los huesos pequeños de los dedos, el dorso de la mano o del pie. Suele ser la **primera crisis dolorosa visible de la vida**, apareciendo con frecuencia entre los **6 meses y los 2–3 años** (cuando baja la Hemoglobina Fetal protectora).
* **Señales Rojas de Alerta:** Hinchazón repentina, enrojecimiento, calor local o sensibilidad intensa en uno o varios dedos, una mano o un pie; el bebé llora al moverlo, no quiere gatear, caminar ni que le pongan el zapato o calcetín.
* **Por qué ir a Urgencias:** Puede acompañarse de fiebre y requiere evaluación médica pronta para hidratación cuidada, control del dolor seguro para su edad y descartar infección ósea grave (osteomielitis) o una crisis mayor en curso. **Nunca aplicar hielo** para desinflamarlo.

#### 4. Secuestro Esplénico (Atrapamiento súbito de sangre en el bazo)
* **Qué es:** Emergencia de altísima gravedad, más común en bebés y niños pequeños (`< 5 años`, aunque puede ocurrir en mayores con `HbSC` o `HbSβ⁺` que aún conservan bazo). Grandes cantidades de sangre quedan atrapadas de golpe dentro del bazo, haciéndolo crecer rápidamente mientras el resto del cuerpo se queda sin glóbulos rojos ni presión arterial (**choque hipovolémico**). Puede poner en riesgo la vida en cuestión de horas.
* **Señales Rojas de Alerta:**
  * **Palidez extrema y súbita** (revisar labios, lengua, encías, palmas de manos, plantas de pies y parte interna del párpado inferior: se ven pálidos, blancos o grisáceos).
  * **Debilidad extrema, flacidez, sueño inusual o dificultad para despertar**, o irritabilidad inconsolable.
  * **Abdomen súbitamente abultado, duro o doloroso**, especialmente en la parte superior izquierda (debajo de las costillas izquierdas).
  * Corazón muy acelerado (taquicardia) y respiración rápida incluso en reposo.
* **Acción inmediata:** Ir de inmediato a Urgencias o llamar al número de emergencias avisando: *"Tiene anemia falciforme y sospecha de secuestro esplénico"*.

##### 🩺 Guía Detallada en 9 Pasos para Aprender a Palpar el Bazo en Casa *(Basada en enseñanza pediátrica UCSF / CDPH)*
> **Regla previa indispensable:** Antes de hacerlo por su cuenta, pida a su **hematólogo o enfermera pediátrica** que le muestre físicamente en consulta cómo se siente el abdomen sano de su hijo y cuál es el **"tamaño basal normal"** de su bazo. Practique **una vez al día** cuando el niño esté sano para entrenar sus manos, y repítalo si nota palidez, cansancio o dolor abdominal.

1. **Elija un momento de calma y lávese las manos (tibia las manos antes):** Si sus manos están heladas, el niño tensará el abdomen y puede desencadenar molestia. Hágalo cuando el niño esté tranquilo, relajado y de preferencia sin acabarse de llenar de comida.
2. **Acueste al niño boca arriba sobre una superficie plana:** Colóquelo en una cama o tapete cómodo, con la cabeza apoyada en una almohada baja y las rodillas ligeramente flexionadas si eso le ayuda a aflojar la panza (distráigalo con un cuento o juguete si es bebé).
3. **Ubíquese siempre al lado derecho del niño:** Párese o siéntese junto al costado derecho del paciente mirando hacia su cara para observar cualquier gesto de dolor.
4. **Identifique los puntos de referencia:** Ubique el ombligo del niño y siga con la vista hasta el **borde inferior de las costillas del lado izquierdo** (el bazo se esconde normalmente debajo de las costillas izquierdas).
5. **Coloque su mano derecha plana y use las yemas suaves de los dedos:** Nunca clave las puntas de los dedos ni las uñas verticalmente. Apoye toda la palma y las yemas planas de sus dedos apuntando suavemente hacia las costillas izquierdas.
6. **Comience desde abajo (cerca de la parte baja del abdomen/ombligo) y suba poco a poco:** Empiece por debajo del nivel del ombligo hacia la izquierda y vaya desplazándose hacia arriba rumbo al borde costal izquierdo. Así evitará pasar por alto un bazo tan agrandado que ya llegue muy abajo.
7. **Presione con suma suavidad ("deje que el bazo toque sus dedos"):** Haga una presión ligera, suave y progresiva, sin hundir con fuerza ni "escarbar". **Un bazo agrandado e hinchado es frágil; apretarlo con fuerza puede lastimarlo o romperlo.**
8. **Sincronice con la respiración:** Si el niño tiene edad suficiente, pídale que tome aire hondo por la nariz/boca y lo suelte despacio. Al inhalar, el diafragma empuja ligeramente hacia abajo el borde del bazo, permitiendo sentir si hay un borde firme o masa que baja contra sus dedos.
9. **Compare contra su basal normal y actúe de inmediato si cambia:** En muchos niños no se siente nada en absoluto debajo de las costillas, o solo una puntita blanda ya conocida por su médico. **Si siente un bulto nuevo, firme o duro, si nota que el bazo creció más abajo de lo habitual, o si el niño muestra dolor, palidez o decaimiento, detenga la palpación y vaya DE INMEDIATO a Urgencias.**

#### 5. Crisis Aplásica (Infección por Parvovirus B19)
* **Qué es:** Infección causada con frecuencia por el virus **Parvovirus B19** (el mismo que en otros niños causa el "eritema infeccioso", mejillas rojas o quinta enfermedad, a veces con fiebre leve o sin sarpullido visible en piel oscura). Este virus apaga temporalmente la fábrica de glóbulos rojos en la médula ósea durante unos **7 a 10 días**. Como los glóbulos falciformes viven muy pocos días (10–20 días frente a 120 de un glóbulo normal), la hemoglobina cae en picada sin que el cuerpo pueda reponerlos.
* **Señales Rojas de Alerta:** Palidez extrema progresiva, cansancio aplastante (el niño no quiere levantarse, jugar ni comer), latidos muy rápidos, mareo, falta de aire al mínimo esfuerzo.
* **Por qué es urgente:** Puede requerir transfusión sanguínea controlada y aislamiento hospitalario temporal (también es contagiosa para otros pacientes falciformes o mujeres embarazadas que no hayan tenido el virus).

#### 6. Derrame Cerebral (ACV) e Infartos Cerebrales Silenciosos
* **Derrame Cerebral Agudo (ACV):** Ocurre cuando glóbulos en hoz o estrechamiento progresivo de las arterias cerebrales bloquean el flujo de sangre al cerebro. Puede presentarse tanto en niños (pico clásico entre los **2 y 16 años**) como en adultos.
* **Señales Rojas de Alerta (Actuar en minutos — código ACV / Código Cerebro):**
  * **Cara caída o asimétrica** de un solo lado al intentar sonreír.
  * **Debilidad, pesadez o adormecimiento súbito** en un brazo, una pierna o un lado completo del cuerpo (deja caer objetos, cojea de golpe o no puede levantar un brazo).
  * **Dificultad súbita para hablar**, arrastrar palabras, decir cosas sin sentido o no entender lo que le dicen.
  * Pérdida repentina de visión en uno o ambos ojos, o visión doble.
  * Pérdida brusca de equilibrio, tropiezos repentinos o mareo intenso.
  * Dolor de cabeza súbito, explosivo y diferente al habitual.
  * **Convulsiones** (sacudidas, mirada fija con desconexión, pérdida del conocimiento).
* **Qué son los Infartos Cerebrales Silenciosos (y por qué importan):** Son pequeñas áreas de lesión isquémica en el cerebro visibles en una resonancia magnética que ocurren **sin causar parálisis repentina evidente**. Afectan hasta a un 30–40% de niños y adultos con drepanocitosis si no se vigilan; provocan deterioro gradual en la atención, memoria, velocidad de procesamiento y rendimiento escolar, y multiplican el riesgo de sufrir un ACV mayor. Por eso las guías ASH y CDPH/UCSF recomiendan **Doppler Transcraneal (DTC) anual de los 2 a los 16 años** (en `HbSS` y `HbSβ⁰`) y evaluación neuropsicológica/escolar si hay dificultades de aprendizaje.

#### 7. Priapismo (`> 2 horas` y diferencia con episodios breves / "tartamudos")
* **Qué es:** Erección involuntaria, dolorosa y persistente del pene causada por el atrapamiento de glóbulos en hoz que impide la salida de sangre venosa de los cuerpos cavernosos. No tiene relación con deseo sexual y **puede ocurrir desde niños pequeños hasta adultos**, muchas veces de madrugada o tras deshidratación.
* **Dos escenarios críticos:**
  * **Episodios breves o "tartamudos" (*stuttering priapism*):** Episodios repetitivos que duran desde minutos hasta **menos de 2 horas** y ceden solos. Medidas orientativas tempranas en casa mientras se comunica al hematólogo: orinar (vaciar la vejiga), tomar agua abundante, caminar suavemente, ducha o compresa **tibia** (🔴 **NUNCA hielo ni agua fría**). Aunque cedan solos, **deben reportarse al hematólogo** porque avisan riesgo de un episodio mayor y existen tratamientos preventivos.
  * **🔴 URGENCIA ROJA (`> 2 horas`):** Si una erección dolorosa dura **más de 2 horas continuas**, acuda **de inmediato a Urgencias** (sin esperar a cumplir 4 horas). Actuar entre las 2 y 4 horas permite a Urgencias y Urología/Hematología intervenir a tiempo antes de que la falta de oxígeno cause cicatrización irreversible y disfunción eréctil permanente.

#### 8. Hematuria (Sangre en Orina) e Ictericia Aguda Intensa
* **Hematuria (orina roja, rosada o color té/refresco de cola):** La parte interna del riñón (médula renal) tiene poco oxígeno y mucha concentración de sales, por lo que los glóbulos rojos falciformes se deforman fácilmente allí. La presencia visible de sangre en la orina puede deberse a daño en las papilas renales (necrosis papilar), infección urinaria, cálculos o hemólisis masiva, y siempre amerita valoración médica urgente (y evaluación urológica/renal si persiste).
* **Ictericia aguda marcada y emergencias del hígado y vesícula:** Aunque un tono amarillento leve y estable en la parte blanca de los ojos es común por la destrucción continua de glóbulos rojos (bilirrubina), un **amarillo intenso y súbito**, acompañado de orina muy oscura, heces pálidas, fiebre, vómito o dolor agudo en la parte superior derecha del abdomen es alerta roja de:
  * **Secuestro hepático agudo:** Atrapamiento de sangre en el hígado con crecimiento rápido doloroso y caída súbita de hemoglobina.
  * **Colestasis Intrahepática Falciforme (SCIC):** Complicación grave y rara con ictericia extrema, bilirrubina directa muy elevada, alteración de la coagulación y falla hepática aguda que requiere manejo intensivo y frecuentemente exanguinotransfusión urgente.
  * **Colecistitis aguda / obstrucción por cálculos biliares pigmentarios:** Muy frecuentes desde la adolescencia debido a la bilirrubina crónica.

#### 9. Sospecha de Coágulo Venoso (TVP) o Embolia Pulmonar (EP)
* Hinchazón, dolor, calor o cambio de color en **una sola pierna o brazo**, o falta de aire súbita / dolor agudo al respirar profundo / desmayo *(ver desarrollo completo en Sección 3)*.

#### 10. Reacción Hemolítica Transfusional Tardía (DHTR) y Síndrome de Hiperhemólisis *(4 a 21 días tras una transfusión)*
* **Qué es:** Complicación inmunológica grave y potencialmente mortal que aparece entre **4 y 21 días después de recibir una transfusión de sangre** (más frecuentemente alrededor de los **7 a 10 días**). El organismo destruye de golpe tanto los glóbulos transfundidos como los propios glóbulos rojos del paciente, haciendo que la hemoglobina caiga **por debajo del nivel que tenía antes de la transfusión**.
* **Señales Rojas de Alerta:** Reaparición de dolor intenso en huesos, espalda o piernas (que imita una crisis normal), fiebre, palidez y cansancio súbito extremo, y **orina oscura color té o refresco de cola (hemoglobinuria)** días después de una transfusión.
* **⚠️ Alerta vital para la familia y el hospital:** Informar de inmediato en Urgencias la **fecha exacta de la última transfusión**. En el síndrome de hiperhemólisis, **aplicar otra transfusión sin valoración hematológica ni tratamiento inmunomodulador puede acelerar la destrucción sanguínea y empeorar gravemente al paciente** (las guías ASH 2020 sugieren inmunoglobulina intravenosa [IVIg], corticosteroides y/o rituximab en casos graves/de alto riesgo).

#### 11. Emergencias Oftalmológicas Súbitas: Hifema Post-Traumático y Pérdida Brusca de Visión
* **Golpe en el ojo / Hifema (sangrado interno en el ojo):** Un golpe directo en el ojo con una pelota, codo o caída es una **emergencia oftalmológica inmediata**, tanto en personas con **drepanocitosis (`HbSS`, `HbSC`) como en portadores sanos del rasgo falciforme (`HbAS`)**. Los glóbulos en hoz taponan los canales microscópicos de drenaje del ojo, elevando rápidamente la presión intraocular y amenazando el nervio óptico en cuestión de horas.
* **Pérdida súbita de visión, visión borrosa brusca, "moscas volantes" repentinas, destellos o sombra como cortina:** Pueden indicar oclusión de arteria retiniana, hemorragia vítrea o desprendimiento de retina (especialmente frecuente en `HbSC` y adultos). Acudir de inmediato a Urgencias oftalmológicas.

#### 12. Síndrome de Embolia Grasa (FES) y Necrosis de Médula Ósea *(Alerta incluso en `HbSC` y `HbSβ⁺`)*
* **Qué es:** Complicación infrecuente pero de altísima gravedad, paradójicamente reportada con mayor frecuencia en genotipos que suelen tener menos crisis previas (**`HbSC` y `HbSβ⁺`**), a veces detonada por infección por Parvovirus B19. La obstrucción masiva necrosa la médula ósea y libera glóbulos de grasa hacia pulmones y cerebro.
* **Señales Rojas de Alerta:** Crisis de dolor óseo muy intenso que en **1 a 3 días** evoluciona súbitamente a **dificultad respiratoria aguda, confusión, desorientación o somnolencia profunda, fiebre, puntitos rojos/morados nuevos en piel (petequias)** y caída brusca de plaquetas y hemoglobina. Requiere atención hospitalaria intensiva inmediata.

#### 13. Mordeduras de Perro, Gato u Otros Animales (y Picaduras de Garrapata)
* **Por qué es urgente en asplenia funcional:** Las personas sin función esplénica normal tienen un riesgo muy elevado de infección fulminante en sangre por bacterias presentes en la saliva animal (especialmente ***Capnocytophaga canimorsus*** en perros y gatos).
* **Acción inmediata:** Lavar la herida de inmediato con abundante agua y jabón y **acudir a valoración médica de urgencia el mismo día** (aunque la mordedura parezca superficial) para iniciar antibiótico preventivo y verificar vacuna antitetánica/antirrábica.

#### 14. Sospecha de Infección Ósea (*Osteomielitis*)
* **Cómo distinguirla de una crisis ósea común:** Las personas con drepanocitosis son especialmente susceptibles a infecciones profundas del hueso causadas por ***Salmonella* spp.** y *Staphylococcus aureus*. Acudir a Urgencias si el dolor se concentra en **un solo hueso o articulación**, empeora en lugar de ceder y se acompaña de **fiebre `≥ 38.3 °C`, hinchazón localizada progresiva, enrojecimiento o calor intenso** sobre el área afectada.

---

### 🟡 SEMÁFORO AMARILLO — Llamar al Médico o Hematólogo HOY (Evaluación el mismo día)

Si el paciente NO tiene señales rojas, pero presenta cualquiera de los siguientes signos, **comuníquese hoy mismo con su hematólogo o equipo médico** para recibir indicación oportuna:

1. **Temperatura entre `37.8 °C` y `38.2 °C` persistente** (si sube a `≥ 38.3 °C`, pasa de inmediato a Rojo / Urgencias; en lactantes pequeños consulte si su médico fijó `38.0 °C` como límite rojo).
2. **Aumento notorio de ictericia:** Ojos (escleróticas) o piel visiblemente más amarillos que su nivel basal sano habitual, sin dolor abdominal agudo ni fiebre.
3. **Vómito o diarrea repetida:** En la drepanocitosis los riñones pierden capacidad para concentrar la orina (*hipostenuria*), por lo que el paciente pierde agua muy rápido y puede deshidratarse en horas, disparando una crisis de dolor.
4. **Rechazo persistente a líquidos o medicamentos diarios:** El niño o adulto no logra retener agua ni tomar su penicilina, hidroxiurea o quelantes durante el día.
5. **Dolor leve a moderado que no cede en casa** tras aplicar medidas seguras indicadas por su médico (hidratación oral, calor tibio local y analgésicos prescritos para el hogar), o dolor óseo/articular que viene empeorando.
6. **Episodios breves repetidos de priapismo ("tartamudos") `< 2 horas`** que ceden en casa pero se repiten en días recientes (requieren ajuste preventivo con hematología).
7. **Herida nueva o úlcera en tobillo/pierna** que muestra signos iniciales de infección (enrojecimiento en expansión, secreción o aumento de dolor) o tarda en cicatrizar.

---

## 3. Vaso-oclusión Falciforme vs. Trombosis Real (Hipercoagulabilidad)

Muchas familias —e incluso personal de salud no especializado— piensan que todo bloqueo de sangre en la drepanocitosis es "lo mismo". Sin embargo, existen **dos mecanismos distintos** que pueden ocurrir por separado o al mismo tiempo, y requieren estudios y tratamientos completamente diferentes.

### 3.1 ¿Por qué una persona con drepanocitosis también forma coágulos venosos reales?
1. **Vaso-oclusión falciforme (el "taponamiento por forma de hoz"):**  
   Cuando el cuerpo sufre frío, deshidratación, infección, estrés o falta de oxígeno (por ejemplo en altura `> 1,500 m`), la hemoglobina S se vuelve rígida y deforma al glóbulo rojo en hoz. Estos glóbulos duros y pegajosos se atascan sobre todo en los **vasos muy pequeños (capilares y vénulas)** de huesos, pulmones, bazo, cerebro o pene.
2. **Trombosis real / Hipercoagulabilidad (coágulos de fibrina y plaquetas):**  
   Además de deformarse, la drepanocitosis mantiene a la sangre en un **estado crónico de hipercoagulabilidad ("sangre más propensa a coagular")**. Según evidencias de la **ASH** y los **CDC**:
   * La ruptura continua de glóbulos rojos (**hemólisis crónica**) libera hemoglobina y hemo libre hacia la sangre, los cuales consumen óxido nítrico (el gas que relaja los vasos) y activan directamente las plaquetas.
   * Las paredes internas de los vasos (endotelio) permanecen inflamadas y expresan proteínas pegajosas (como **P-selectina**) que atraen glóbulos blancos y plaquetas.
   * Los niveles de proteínas que promueven la coagulación (como Factor VIII y factor von Willebrand) suelen estar elevados, mientras disminuyen defensas anticoagulantes naturales (proteína C y proteína S).
   * Como resultado, las personas con drepanocitosis tienen un riesgo **significativamente mayor que la población general** de formar **coágulos venosos verdaderos**: **Trombosis Venosa Profunda (TVP)** en venas grandes de piernas o brazos, y **Embolia Pulmonar (EP)** cuando un coágulo viaja a los pulmones o se forma localmente (*trombosis in situ*) dentro de las arterias pulmonares.

### 3.2 Detonantes principales de Coágulos Reales (TEV) en Drepanocitosis
* **Inmovilidad prolongada:** Permanecer sentado muchas horas seguidas (en escritorio, auto o autobús) sin estirar piernas ni caminar.
* **Viajes largos en avión:** Suma tres riesgos a la vez —inmovilidad en asientos estrechos, aire muy seco que deshidrata y menor presión parcial de oxígeno en cabina— aumentando tanto crisis falciformes como coágulos venosos.
* **Hospitalización por crisis de dolor o embarazo:** El reposo prolongado en cama hospitalaria y la inflamación aguda disparan el riesgo de coágulos; por ello, tanto las guías ASH como la **Guía OMS de Embarazo (2025)** recomiendan ofrecer tromboprofilaxis durante hospitalizaciones en adultos y mujeres embarazadas (salvo contraindicaciones) y vigilancia estrecha en las 6 semanas posparto.
* **Cirugías, yesos o traumatismos recientes** y **catéteres venosos centrales**.
* **Anticonceptivos o terapias hormonales con ESTRÓGENOS:** Las pastillas, parches o anillos combinados que contienen estrógenos elevan de forma independiente el riesgo de trombosis. En mujeres con drepanocitosis, los hematólogos y ginecólogos evitan los estrógenos (Categoría 4 CDC U.S. MEC) y prefieren **métodos solo de progestágeno o no hormonales**, siempre evaluados de forma individualizada.

### 3.3 Tabla Comparativa: Crisis Vaso-oclusiva vs. Trombosis / Embolia

| Característica | Vaso-oclusión Falciforme | Trombosis Venosa Profunda (TVP) / Embolia Pulmonar (EP) |
| :--- | :--- | :--- |
| **¿Qué tapona el vaso?** | Glóbulos rojos rígidos en forma de hoz adheridos a la pared vascular. | Un **coágulo verdadero** de fibrina, plaquetas y células sanguíneas en venas grandes o arterias pulmonares. |
| **Zonas más frecuentes** | Huesos (brazos, piernas, espalda, costillas), pulmones (STA), bazo, cerebro, dedos de bebés, pene. | **TVP:** venas profundas de una pierna (pantorrilla/muslo) o brazo.<br>**EP:** arterias de los pulmones (a veces confundida con STA o neumonía). |
| **Señales clave que ayudan a sospecharlo** | Dolor óseo o articular típico conocido por el paciente; puede aparecer en ambos lados o cambiar de sitio. | **TVP:** hinchazón, dolor, pesadez, calor o enrojecimiento en **UNA SOLA** pierna o brazo (**asimetría marcada**).<br>**EP:** falta de aire súbita, dolor punzante en pecho al inspirar, pulso muy rápido sin fiebre proporcional, mareo o desmayo, tos con sangre. |
| **¿Se resuelve solo con agua, calor y analgésico?** | Crisis leves sí pueden mejorar con medidas indicadas por su médico; las graves requieren urgencias. | **NO.** Tomar más agua o analgésicos **NO disuelve un coágulo real** y retrasar el estudio puede ser fatal. |
| **Diagnóstico y tratamiento médico** | Valoración clínica, hidratación equilibrada, analgesia, oxígeno/antibiótico si hay STA. | **Requiere estudios de imagen urgentes** (ultrasonido Doppler venoso o angiotomografía pulmonar) y **medicamentos anticoagulantes** indicados por hematología. |

### 3.4 Duración de Anticoagulación (Guías ASH de TEV) y Prevención Práctica
* **Seguimiento tras un coágulo confirmado (Guías ASH):** En adultos con drepanocitosis que sufren un **primer episodio provocado** (por ejemplo, tras cirugía o catéter), las guías ASH sugieren un periodo definido de anticoagulación (**3 a 6 meses**). En cambio, ante un **primer episodio no provocado** o episodios recurrentes, las guías sugieren considerar **anticoagulación indefinida** bajo supervisión estricta del hematólogo, balanceando el riesgo de sangrado.
* **En viajes largos en avión o carretera (`> 3–4 horas`):** levantarse y caminar por el pasillo cada 1–2 horas cuando sea seguro; hacer flexiones de tobillo y giros de pie cada 30 minutos sentado; tomar agua constantemente; vestir ropa holgada sin resorte apretado en cintura o pantorrillas; consultar al hematólogo antes del viaje sobre medias de compresión o cuidados específicos.
* **Si está hospitalizado:** preguntar amablemente al equipo médico si requiere movilidad temprana supervisada o prevención antitrombótica según su edad y condición.
* **Salud femenina:** antes de iniciar cualquier método anticonceptivo o tratamiento hormonal, informar que vive con drepanocitosis para elegir opciones seguras libres de estrógenos.

---

## 4. Plantilla de Pantalla para el Médico de Urgencias

> **Propósito en la app:** Al llegar a Urgencias —donde muchas veces el personal de primer contacto no trata drepanocitosis todos los días—, el paciente o cuidador muestra esta vista limpia, respetuosa y en una sola pantalla para acelerar el triaje seguro. *(Basada en guías ASH, OMS, PECARN y CDPH/UCSF 2024).*

### 4.1 Bloque A — Ficha Clínica Basal del Paciente *(Datos guardados localmente en el teléfono)*

```text
======================================================================
      FICHA CLÍNICA DE URGENCIAS — ENFERMEDAD DE CÉLULAS FALCIFORMES
======================================================================
Nombre / Iniciales: [Dato local]           Edad / Peso: [X años] | [X.X kg]
Genotipo conocido:  [HbSS / HbSC / HbSβ⁰ / HbSβ⁺ / Otro]
Grupo Sanguíneo / Rh / Fenotipo Extendido (C/c, E/e, K, etc.): [Dato local]
Aloanticuerpos eritrocitarios conocidos: [Ninguno / Especificar]

★ HEMOGLOBINA BASAL EN ESTADO SANO: [X.X g/dL]  (Fecha: [MM/AAAA])
  (Dato crítico para comparar caída aguda frente a su nivel basal real)

Medicamentos diarios actuales: [Hidroxiurea / Penicilina V / Quelante / Otro]
Plan analgésico basal efectivo (si aplica): [Dato local]
Alergias a medicamentos:       [Ninguna conocida / Especificar]
★ ÚLTIMA TRANSFUSIÓN DE SANGRE: [Fecha exacta / Ninguna]
  (Alerta DHTR/Hiperhemólisis si ocurrió en los últimos 21 días)
Antecedentes de riesgo clave:  [Ej. STA previo / ACV / DTC alterado / Secuestro]
Hematólogo / Centro de atención: [Nombre y teléfono]
Contacto familiar de emergencia: [Nombre, parentesco y teléfono]
======================================================================
```

### 4.2 Bloque B — Recordatorio Clínico Respetuoso para el Equipo de Urgencias

> *Mensaje introductorio en pantalla:* **Estimado equipo médico y de enfermería:** Esta persona vive con **Enfermedad de Células Falciformes (Drepanocitosis)**. Con todo respeto, compartimos los puntos prioritarios de las guías internacionales (**ASH, OMS y UCSF/CDPH**) para su atención segura:

1. **Prioridad de Triaje y Evaluación Temprana:**  
   * El dolor vaso-oclusivo agudo es una urgencia médica aunque el paciente no presente heridas externas visibles ni fiebre.
2. **Analgesia Rápida (Meta ideal `< 30–60 minutos` desde llegada / triaje — Guías ASH):**  
   * Iniciar evaluación y primera dosis analgésica sin demoras; reevaluar dolor cada 30–60 minutos y titular hasta lograr control, utilizando su plan analgésico individualizado cuando exista.  
   * Si el acceso intravenoso se retrasa en dolor moderado a severo, las guías ASH y estudios PECARN respaldan **fentanilo intranasal** como puente rápido no invasivo (asociado a menor tasa de hospitalización).  
   * Usar AINEs (como ketorolaco o ibuprofeno) únicamente en ciclos cortos (`5–7 días`) y con precaución estricta tras verificar función renal e hidratación.
3. **Ante Fiebre `≥ 38.3 °C` (Meta antibiótico IV urgente `< 30–60 minutos` — Protocolos pediátricos y ASH/CDPH):**  
   * Considerar **asplenia funcional** con riesgo de sepsis fulminante por gérmenes encapsulados (*S. pneumoniae*, *H. influenzae*, *N. meningitidis*) y *Salmonella*.  
   * Tomar hemocultivo y administrar **antibiótico intravenoso de amplio espectro de forma inmediata**, sin esperar resultados de radiografía ni retrasar por biometría.
4. **Hidratación Cuidada (Mantener euvolemia — Evitar bolos rutinarios y sobrecarga):**  
   * Si tolera vía oral, preferir hidratación oral.  
   * Si requiere líquidos IV, **evitar bolos rutinarios de solución salina normal** salvo choque hipovolémico confirmado (p. ej., secuestro esplénico). Datos de PECARN y guías ASH advierten que los bolos rutinarios de solución salina se asocian a peor control del dolor y sobrecarga hídrica que precipita edema pulmonar y **Síndrome Torácico Agudo (STA)**; preferir tasas de mantenimiento prudentes (`¾` a `1x` mantenimiento) con balance hídrico estricto.
5. **Oximetría de Pulso (`SpO₂`) y Prevención de Síndrome Torácico Agudo:**  
   * Registrar oximetría de pulso al ingreso; ante dolor torácico/costal, fiebre, tos, taquipnea o descenso de `SpO₂`, realizar radiografía de tórax y considerar STA/embolia pulmonar.  
   * Fomentar **espirómetro incentivador** (10 respiraciones profundas cada hora mientras esté despierto), especialmente en dolor torácico/abdominal alto o uso de opioides.  
   * **Evitar compresas frías o hielo** (empeoran la falciformación por vasoconstricción).
6. **Comparación Obligatoria contra la Hemoglobina Basal y Fenotipado Extendido (ASH 2020):**  
   * Solicitar **Biometría Hemática con recuento absoluto de reticulocitos** (clave para distinguir *secuestro esplénico* [reticulocitos altos + bazo crecido] de *crisis aplásica por Parvovirus B19* [reticulocitopenia marcada]).  
   * No transfundir rutinariamente por anemia crónica compensada cercana a su basal (`[X.X g/dL]`) sin indicación aguda; si se requiere transfusión, usar sangre compatible **mínimo para antígenos Rh (`C/c, E/e`) y Kell (`K`)** (idealmente con perfil extendido `Jka/Jkb, Fya/Fyb, M/N, S/s`) y negativa para `HbS`.
7. **⚠️ Alerta de Reacción Hemolítica Transfusional Tardía (DHTR / Hiperhemólisis):**  
   * Si el paciente recibió una **transfusión en los últimos 21 días** y acude con fiebre, dolor, hemoglobinuria y caída de hemoglobina por debajo de su nivel pre-transfusional, **sospechar DHTR/hiperhemólisis**: consultar de inmediato a hematología y banco de sangre antes de administrar otra transfusión, y evaluar inmunosupresión (IVIg, corticosteroides y/o rituximab según ASH 2020).

---

## 5. Fuentes Oficiales de Referencia Consultadas
* **California Department of Public Health (CDPH) & UCSF Benioff Children's Hospital Oakland (2024):** Estándares de atención de urgencias y manual para cuidadores en enfermedad de células falciformes (fiebre `≥ 38.3 °C`, palpación del bazo, priapismo, hidratación segura).
* **American Society of Hematology (ASH):** *Clinical Practice Guidelines on Sickle Cell Disease* — Dolor Agudo y Crónico (2020), Enfermedad Cerebrovascular (2020), Complicaciones Cardiopulmonares y Renales / TEV (2019; reporte actualizado 2025), y Soporte Transfusional / Fenotipado Extendido / DHTR (2020).
* **Organización Mundial de la Salud (OMS / OPS):** Marcos normativos y *WHO Guideline on the Management of Sickle Cell Disease during Pregnancy* (junio 2025).
* **PECARN / NIH y StatPearls NCBI (actualización 2026):** Evidencia pediátrica sobre fentanilo intranasal, rapidez analgésica en urgencias y riesgos de bolos rutinarios de solución salina en crisis vaso-oclusivas.
* **Centers for Disease Control and Prevention (CDC) & NHS (Reino Unido):** Guías educativas sobre complicaciones de la drepanocitosis, prevención de trombosis, infecciones por mordeduras animales en asplenia y emergencias raras (FES, SCIC, hifema).
