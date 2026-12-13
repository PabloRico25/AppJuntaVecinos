# AppJuntaVecinos

Aplicación Android para administrar los arriendos de las salas de una junta de vecinos y registrar sus pagos. Se conecta a un backend de microservicios ([junta-zaror-backend](https://github.com/PabloRico25/junta-zaror-backend)). El caso es ficticio: Junta de Vecinos Población Zaror, Los Jazmines 425, Cerrillos.

| | |
|---|---|
| Asignatura | DSY1105 Desarrollo de Aplicaciones Móviles, Duoc UC |
| Evaluación | Examen Final Transversal (EFT). Continúa el trabajo del Parcial 2 y de los Parciales 4 y 5 |
| Integrantes | Pablo Alexander Rico Rodríguez, William Martín Rodríguez Troncoso |
| Planificación | [Tablero de Trello](https://trello.com/b/Cb8xIwiv/appjuntavecinos-parcial-2) |
| Otros documentos | [DECISIONES.md](DECISIONES.md): por qué está hecho así. [README del backend](https://github.com/PabloRico25/junta-zaror-backend): endpoints, modelo de datos y cómo encenderlo |

## Qué hace

Los vecinos piden reservas del Salón Principal o de la Sala Multiuso. Cuando la reserva está confirmada y pagada, reciben un ticket con código QR. La directiva confirma o rechaza reservas, registra pagos, revisa las finanzas y valida los QR en la entrada. Una tablet fija en una sala puede validar los QR por sí sola (modo puerta). Cada cambio en los pagos queda en un historial que toda la comunidad ve, y la app avisa con notificaciones lo que hace el otro lado.

La app tiene **4 roles con privilegios diferenciados**. En el código son 2 roles (`VECINO` y `DIRECTIVA`), y la directiva se divide en 3 cargos (`SECRETARIA`, `TESORERIA` y `PRESIDENCIA`) que habilitan botones distintos.

| Usuario | Puede |
|---|---|
| Vecino/a | Pedir reservas, ver su estado, cancelar las pendientes, ver la disponibilidad (con los feriados) y las finanzas de la junta, mostrar su ticket QR y revisar los movimientos de la Tesorería |
| Secretaría | Confirmar o rechazar las reservas pendientes |
| Tesorería | Registrar pagos, con comprobante de cámara o galería, y corregirlos o eliminarlos con un motivo |
| Presidencia | Solo mirar |

Los tres cargos de la directiva ven reservas, pagos y resumen financiero, y pueden escanear QR. Todos ven la campana con los movimientos de la Tesorería.

## Arquitectura

![Arquitectura de Junta Zaror: la app, la API externa de feriados, el gateway, los tres servicios y sus bases de datos](docs/arquitectura_junta_zaror.png)

La app sigue el patrón MVVM que se vio en clase (Guía 7 y el documento "Arquitectura de una APP"), con las carpetas `ui`, `viewmodel` y `data/{model, remote, repository}`.

- **Pantallas** (`ui/screens`) solo dibujan y avisan lo que toca la persona. No tienen reglas.
- **ViewModel** guarda el estado de cada pantalla en un `StateFlow` y valida los formularios.
- **JuntaRepository** decide de dónde salen los datos: primero el servidor y, si no responde, la copia local de **Room**. El servidor tiene los datos oficiales; la app no inventa datos.
- **Retrofit** habla con el servidor por el gateway. El **token** de la sesión vive en memoria y `TokenInterceptor` lo agrega a cada petición. Si el servidor responde 401 con una sesión abierta, la app avisa que venció y vuelve al login.
- **API externa.** Disponibilidad consulta los feriados de Chile en [Nager.Date](https://date.nager.at), un servicio público que no es parte del backend. Tiene su propio Retrofit (`FeriadosInstance`), sin token y sin pasar por el gateway: la falla de uno no afecta al otro.

## Cómo funciona por dentro

**El camino de una reserva**, de punta a punta:

1. Juan llena Nueva reserva. `NuevaReservaViewModel` valida la fecha, las horas y el reglamento antes de enviar, y un segundo toque mientras se envía no hace nada.
2. `JuntaRepository.crearReserva` llama a `POST /reservas` con Retrofit. El gateway valida el token y lo pasa a `reserva-service`, que vuelve a validar todo, revisa el choque con reservas confirmadas y la guarda como pendiente en MySQL.
3. El repositorio pide de nuevo las reservas y reemplaza la copia de Room en un solo paso (`withTransaction`). Las pantallas observan Room con un `Flow`, así que se actualizan solas.
4. En el teléfono de María, la app revisa el servidor cada 10 segundos. Ve una reserva pendiente que antes no estaba y muestra la notificación "Nueva solicitud de reserva".
5. María la confirma. `reserva-service` revisa otra vez el choque de horario. Al teléfono de Juan le llega "Tu reserva fue confirmada".
6. Luis (Tesorería) registra el pago. `pago-service` le pregunta a `reserva-service` si la reserva está confirmada (`WebClient`), guarda el pago y lo anota en el historial. A Juan le llegan "Pago registrado" y "Tesorería registró un pago", y el botón "Ver ticket QR" aparece en su detalle sin salir de la pantalla.

**Los avisos.** Mientras hay una sesión abierta, `AppNavigation` corre un ciclo cada 10 segundos: `AvisosViewModel` pide las reservas y el historial de pagos, los compara con la revisión anterior (`avisosNuevos` y `avisosDeMovimientos`, lógica pura con pruebas) y devuelve solo lo nuevo. Nadie recibe aviso de lo que hizo él mismo.

**Los estados de la conexión.** Las listas y el detalle muestran tres cosas distintas: un esqueleto mientras carga, una franja con "se muestran los datos guardados" si falla la actualización, y una pantalla con botón Reintentar si no hay nada guardado. Los errores de un formulario se muestran en su campo y los del servidor en un aviso con su mensaje.

## Funcionalidades implementadas

| Pantalla | La usa | Qué hace |
|---|---|---|
| Login | Todos | Entra con correo y clave contra el servidor. Se cierra sesión desde el menú de la cuenta |
| Crear cuenta | Quien no tiene cuenta | Registro con nombre, correo, clave y repetir clave, con el error de cada campo. Toda cuenta nueva es de vecino y entra con la sesión abierta |
| Recuperar clave | Todos | Dos pasos: se pide un código con el correo y después se escribe con la clave nueva. No hay servidor de correo: en modo demostración el servidor devuelve el código y la pantalla lo muestra (decisión de alcance documentada en `CONTRATO_API.md`) |
| Mi perfil | Todos | Edita el nombre y el correo desde el menú de la cuenta. El rol y el cargo solo se muestran |
| Mis reservas | Vecino | Lista de reservas con su estado, con ícono y color. Al tocar una se abre su detalle |
| Detalle de reserva | Vecino | Cancela si está pendiente. Abre el ticket si está confirmada y pagada |
| Nueva reserva | Vecino | Formulario con validación de fecha, horas, horario de la sede y horario ocupado. Al enviarla muestra "Solicitud enviada" |
| Ticket QR | Vecino | Muestra el QR, la ventana de ingreso y un código corto |
| Disponibilidad | Vecino y directiva | Bloques horarios libres, confirmados y solicitados por sala y fecha. La directiva ve quién pidió cada uno. Si el día es feriado nacional, lo avisa con su nombre (API externa) |
| Finanzas | Vecino | Ingresos, gastos, saldo y gastos por categoría del mes elegido, solo lectura |
| Reservas | Directiva | La Secretaría confirma o rechaza. Al confirmar, el servidor revisa de nuevo el choque de horario y rechaza las otras pendientes que se cruzan |
| Pagos | Directiva | Lista de ingresos y gastos, y aviso de las reservas confirmadas que faltan por pagar. Tesorería puede editar el monto y la descripción de un pago, o eliminarlo, siempre con un motivo |
| Registrar pago | Tesorería | Formulario para un pago de arriendo o de un consumo básico, con comprobante opcional |
| Resumen | Directiva | Lo mismo que Finanzas |
| Movimientos (campana) | Todos | Lo que la Tesorería registró, editó o eliminó, con el monto anterior y el nuevo, el motivo y la hora. El número rojo cuenta los que llegaron sin verse |
| Escanear | Directiva | Valida un QR con la cámara o un código corto escrito a mano |
| Modo puerta | Aparato fijo | Valida QR con la cámara frontal, sin que nadie de la directiva esté presente |
| Sesión vencida | Todos | Avisa cuando el servidor rechaza el token y lleva al login |

**Diseño.** La interfaz sigue el kit de diseño entregado: paleta naranja y crema, tarjetas de reserva con la foto de la sala de fondo, etiquetas de estado con ícono, una barra superior con la campana a la izquierda y la cuenta (nombre, cargo y avatar, que abre el menú) a la derecha, y una barra de navegación con íconos propios. Tiene modo claro y oscuro según el teléfono. En pantallas anchas la barra pasa a un panel lateral y el contenido se centra con un máximo de 640 dp. Hay transiciones entre pantallas, listas que aparecen escalonadas y animaciones en los estados de sin conexión, solicitud enviada y puerta. Todas se saltan si el teléfono tiene activado "Reducir animaciones". La app no usa sonidos propios: las notificaciones suenan con el tono del teléfono.

## Reglas de negocio

El servidor las aplica y la app las repite para avisar antes de enviar.

- La fecha de una reserva no puede ser pasada. Las horas van de 09:00 a 22:00 y la de fin es posterior a la de inicio.
- No se puede reservar un horario ocupado por una reserva confirmada de la misma sala. Se revisa al pedirla y otra vez al confirmarla.
- Varias solicitudes pendientes pueden pedir el mismo horario. Al confirmar una, el servidor rechaza solo las otras pendientes que se cruzan con ella, y a esos vecinos les llega el aviso de rechazo.
- Solo se cancela una reserva pendiente. Solo la Secretaría confirma o rechaza, y solo las pendientes.
- Solo la Tesorería registra, edita y elimina pagos. Un pago de arriendo exige una reserva confirmada y cada reserva tiene como máximo uno.
- El monto es mayor que 0 y tiene hasta 9 dígitos. La fecha del pago no puede ser futura. Un pago es informativo: no procesa transacciones reales.
- Editar o eliminar un pago exige un motivo de 10 a 200 letras. Cada registro, edición y eliminación queda en un historial que nadie puede borrar.
- El QR solo existe si la reserva está confirmada y pagada.
- Las fechas se muestran como día-mes-año, por ejemplo 21-10-2026, y viajan y se guardan como año-mes-día para poder ordenarlas y compararlas.

## Notificaciones y transparencia

La propuesta técnica del docente pide avisos cuando cambia el estado de una reserva y transparencia financiera hacia los vecinos. La app lo resuelve así:

| Pasa esto | Le llega a | Texto |
|---|---|---|
| Un vecino pide una reserva | Directiva | "Nueva solicitud de reserva" |
| Un vecino cancela | Directiva | "Un vecino canceló su reserva" |
| La Secretaría confirma o rechaza | El vecino | "Tu reserva fue confirmada" o "rechazada". También "rechazada" si se confirmó otra que se cruzaba con la suya |
| La Tesorería registra el pago de su arriendo | El vecino | "Pago registrado. Tu ticket QR ya está disponible" |
| La Tesorería registra, edita o elimina cualquier pago | Todos, menos quien lo hizo | "Tesorería editó un pago: Agua, $11.111 → $22.222. Motivo: ..." |

Las notificaciones son locales: llegan con la app abierta o recién minimizada. El historial, en cambio, lo guarda el servidor: quien abra la campana después ve todo lo que pasó. La campana muestra el cargo ("Tesorería") y no el nombre de la persona, porque la propuesta pide no exponer datos personales a los vecinos.

## QR y modo puerta

**Ticket.** El QR lleva la reserva, la sala, la fecha, las horas, el nombre del vecino y una firma (un hash de esos datos más una clave de la app). La pantalla muestra además la ventana de ingreso, por ejemplo "de 17:50 a 18:15", y un código corto como `1-5267E2`.

**Escanear.** La directiva lee el QR con la cámara o escribe el código corto. La app responde:

| Respuesta | Cuándo |
|---|---|
| Acceso permitido | La firma es válida y es el día de la reserva, entre 10 minutos antes y 15 después de la hora de inicio |
| Fuera de horario | La firma es válida, pero es otro día u otra hora |
| Código no válido | No es un QR de la junta, o alguien cambió un dato |

**Modo puerta.** Un aparato, por ejemplo una tablet fija en una sala, valida los QR sin supervisión.

- Para activarlo, en el Login se toca 7 veces seguidas el título "Inicia sesión", con menos de 2 segundos entre toques. Se elige la sala y se inicia sesión con una cuenta de la directiva: el servidor entrega un token que dura 7 días, con los permisos de esa cuenta. También se elige una clave para salir, que se guarda como hash. Desde entonces el aparato arranca siempre en "Acerque su QR" y usa la cámara frontal.
- El QR pasa 4 revisiones: firma válida, sala de esa puerta, ventana de ingreso y que no se haya usado antes. Esa última la responde el servidor, así que vale entre todos los aparatos. Si pasa, la pantalla se pone verde con "Puerta abierta". Si no, se pone roja con el motivo, que distingue un QR inválido, un problema de conexión y un error del servidor. El aviso se quita solo a los 4 segundos. La puerta es simulada.
- Para salir se repite el gesto de 7 toques sobre "Acerque su QR" y se escribe la clave elegida.

## Recursos nativos

| Recurso | Para qué | Detalle |
|---|---|---|
| Cámara | Foto del comprobante de un pago | Pide el permiso `CAMERA`. Si se niega, la app avisa y deja usar la galería |
| Galería | Elegir un comprobante ya guardado | No pide permiso. El archivo se copia a la carpeta privada de la app |
| Lector de códigos de Google | Escanear el QR en la pestaña Escanear | Usa la pantalla de lectura de Google Play Services |
| Cámara frontal (CameraX y ML Kit) | Leer el QR en el modo puerta | El lector de Google no permite elegir la cámara |
| Notificaciones | Avisar los cambios de reservas y los movimientos de la Tesorería | Permiso `POST_NOTIFICATIONS` (Android 13 en adelante) y un canal de importancia alta. Si se niega, la app funciona igual, sin avisos |
| Internet | Hablar con el servidor y con la API de feriados | Permiso `INTERNET`. Solo se permite http hacia el servidor de desarrollo, por `network_security_config.xml`. La API de feriados va por https |

## Tecnologías

La columna "En clase" dice dónde se vio cada una. "No" significa que la integramos por nuestra cuenta; las librerías externas, con el permiso del docente.

| Tecnología | Versión | Para qué | En clase | Por qué esta |
|---|---|---|---|---|
| Kotlin | 2.2.10 | Lenguaje | Experiencia 1 (guías 2 a 5) | Es el lenguaje del curso |
| Jetpack Compose con Material 3 | BOM 2026.02.01 | Interfaz, tema claro y oscuro | Guías 8 y 9, y los ejemplos del docente | Interfaz declarativa, como se enseñó |
| Navigation Compose y `NavigationSuiteScaffold` | 2.10.2 | Navegación y barra que se adapta al ancho | Guía 10 y ejemplo `App Navegacion` | La barra pasa a panel lateral en una tablet sin código aparte |
| ViewModel con `StateFlow` | Lifecycle 2.11.0 | Estado y validaciones de cada pantalla | Guías 11 y 14, ejemplo `AppEjemplo-API` | Sobrevive a la rotación y separa la lógica de la pantalla |
| Retrofit con Gson | 2.11.0 | Hablar con el servidor y con la API de feriados | Guía 14 y ejemplo `AppEjemplo-API` | Es el patrón del curso: `ApiService`, `RetrofitInstance`, repositorio |
| OkHttp | 4.12.0 | Tiempo de espera y el interceptor del token | La propuesta técnica lo nombra; viene dentro de Retrofit. El interceptor no se vio | Se declara aparte porque `TokenInterceptor` es de OkHttp |
| Room con KSP | 2.8.5 y 2.3.12 | Copia local de reservas, pagos, salas y usuarios | Ejemplo `MiApp-Room` | La propuesta pide Room como caché local |
| DataStore | 1.2.1 | Configuración del modo puerta | Guía 12 y ejemplo `MiApp - Estado` | Guarda pocos datos sin una base completa |
| Coil | 2.7.0 | Vista previa del comprobante | Guía 13 y ejemplo `MiApp-Camara` | Carga la imagen desde su dirección local |
| Nager.Date (API pública) | v3 | Feriados de Chile en Disponibilidad | El consumo de una API externa se vio en la Guía 14 (`AppEjemplo` usa JSONPlaceholder) | Gratuita y sin clave. La rúbrica pide una API externa |
| ZXing | 3.5.3 | Dibuja el código QR | No | Genera el QR sin servicios de Google |
| Lector de códigos de Google | 16.1.0 | Escanea el QR en Escanear | No | Trae su propia pantalla de lectura |
| CameraX y ML Kit | 1.6.2 y 17.3.0 | Lee el QR con la cámara frontal en la puerta | No | El lector de Google no permite elegir la cámara |
| Notificaciones locales (`NotificationCompat`) | AndroidX Core | Avisos de reservas y pagos | No; la propuesta técnica las pide | No requieren servidor de mensajes ni cuenta externa |
| Kotest, MockK y coroutines-test | 5.8.0, 1.13.10 y 1.8.1 | Pruebas unitarias | Guía 15 | Cada regla se describe con una frase, y MockK reemplaza el servidor y Room |
| Compose UI Test | BOM de Compose | Pruebas de pantalla | Guía 15, partes 5 y 6 | Prueba la pantalla real como la tocaría una persona |
| JaCoCo | Incluido en el plugin de Android | Medir la cobertura de las pruebas | No; la rúbrica pide cubrir el 80 % | No agrega librerías: se activa con una línea |
| APK firmado con KeyStore | | Distribuir la app | Actividad 3.3 | La firma va escrita en `build.gradle.kts` para que `gradlew assembleRelease` la genere |
| Android Gradle Plugin y Gradle | 9.4.1 y 9.6.0 | Compilación | Plantilla de Android Studio | |

## Piezas que no se vieron en clase

Además de las librerías marcadas "No" en la tabla de arriba. En el código cada una lleva un comentario `No visto en clase`.

| Pieza | Dónde | Para qué |
|---|---|---|
| Interceptor de OkHttp | `data/remote/TokenInterceptor.kt` | Agrega el token a cada petición y detecta la sesión vencida |
| `SharedFlow` | `data/remote/EventosSesion.kt` | Avisa a la navegación que la sesión venció |
| Conversión de errores | `data/remote/ErroresApi.kt` | Convierte lo que falla en un mensaje para la pantalla |
| `withTransaction` | `data/repository/JuntaRepository.kt` | Actualiza la copia local de Room en un solo paso |
| SHA-256 con `MessageDigest` | `utils/validacion/ClaveUtils.kt` | Firma el QR y guarda la clave de salida de la puerta como hash |
| Canal, permiso y `PendingIntent` de las notificaciones | `utils/notificaciones/Notificaciones.kt` | Mostrar el aviso y volver a la app al tocarlo |
| `mapLatest` | `viewmodel/MisReservasViewModel.kt` | Vuelve a pedir las reservas pagadas cada vez que cambian las reservas guardadas |
| `BadgedBox` | `navigation/AppNavigation.kt` | El número rojo sobre la campana |
| `rememberLazyListState` y `scrollToItem` | `ui/screens/PagosScreen.kt` | La lista sube al primero cuando llega un pago nuevo |
| `buildConfigField` | `app/build.gradle.kts` | Cambia la dirección del servidor al compilar |
| `signingConfigs` con `keystore.properties` | `app/build.gradle.kts` | La firma del APK sin escribir las claves dentro de `build.gradle.kts` |
| Configuración de seguridad de red | `res/xml/network_security_config.xml` | Permite http solo hacia el servidor de desarrollo |
| Copia a `filesDir` | `utils/finanzas/ComprobanteUtils.kt` | Guarda el comprobante en la carpeta privada |
| `BackHandler` y `keepScreenOn` | `ui/screens/PuertaScreen.kt` | Bloquean el botón atrás y mantienen la pantalla encendida |
| `verticalScroll` | Disponibilidad, Escanear, Nueva reserva, Registrar pago, Resumen y Ticket QR | Permite recorrer la pantalla hacia abajo |
| `imePadding` | `MainActivity.kt` | Deja sitio al teclado para que no tape lo que se escribe |
| `KeyboardActions` (`KeyboardOptions` sí se vio) | `ui/screens/LoginScreen.kt` | Qué hace la tecla de confirmar del teclado |
| `toggleable` | Nueva reserva y Registrar pago | Tocar el texto de una casilla también la marca |
| `LifecycleEventObserver` | `ui/components/estructura/ActualizarAlVolver.kt` | Las listas vuelven a pedir sus datos cada vez que se muestran |
| `LocalDensity.fontScale` | `ui/components/botones/FilaCampoYBoton.kt` | Con letra muy grande, el botón pasa debajo del campo |
| `LocalSoftwareKeyboardController` | `ui/screens/LoginScreen.kt` | Oculta el teclado al enviar el login |
| `combine` | Resumen y Pagos | Junta varios flujos de datos en uno |
| `navArgument` | `navigation/AppNavigation.kt` | Pasa el número de la reserva al Detalle y al Ticket QR |
| `MutableInteractionSource` y `translationX` (`graphicsLayer` sí se vio) | `ui/components/botones/Botones.kt` y `ui/components/tarjetas/Movimiento.kt` | El botón se achica al presionarlo y el campo con error se sacude |
| `Animatable` con retraso | `ui/components/tarjetas/Tarjetas.kt` | Las barras de gastos de Finanzas crecen en secuencia, una tras otra |
| Colores propios en un `CompositionLocal` | `ui/theme/ColoresJunta.kt` | Colores de estado que Material no trae |
| Fuente variable | `ui/theme/Type.kt` | Nunito Sans en todos sus pesos desde un solo archivo, y Poppins en el logo |
| `PathParser` (`Canvas` sí se vio) | `ui/components/imagenes/Ilustraciones.kt` | Convierte el trazo de un SVG en una figura, para dibujar las ilustraciones por código, incluida la casa animada del indicador de carga |
| "Reducir animaciones" | `ui/components/estados/Esqueletos.kt` | Las animaciones se saltan si el teléfono lo pide |
| `widthIn` y la clase de tamaño de ventana | `ui/components/estructura/ContenidoCentrado.kt` y Resumen | El contenido no se estira en una tablet |
| `VisualTransformation.None` | `ui/components/formularios/CampoJunta.kt` | "No cambiar nada" al escribir, para los campos que no son de clave |
| `filterIsInstance` | `utils/finanzas/ResumenFinanciero.kt` | Se queda solo con los pagos de consumo para sumar por categoría |
| `popBackStack` con una ruta | `navigation/AppNavigation.kt` | Vuelve hasta el login desde la recuperación de clave |
| `semantics` con `liveRegion` | `ui/components/estados/AvisosDeEstado.kt` y `ui/components/puerta/ResultadoDePuerta.kt` | El lector de pantalla lee el aviso cuando aparece (accesibilidad) |
| `stateIn` | `viewmodel/PuertaViewModel.kt` | Convierte el flujo de DataStore en un `StateFlow` para la pantalla |
| `Brush.verticalGradient` | `ui/components/tarjetas/Tarjetas.kt` | Oscurece la foto de la sala para que se lea el texto encima |

## Lo que se vio en clase y no se integró

| Qué | Dónde se vio | Por qué no |
|---|---|---|
| Docker y Docker Compose | Ejemplo `Microservicios-Docker-Con-JWT` | La rúbrica no lo pide. El backend se enciende con scripts de PowerShell. Hay `Dockerfile` para dos servicios, copiados del ejemplo, que no se ejecutan |
| Liquibase, Swagger, HATEOAS, Actuator y Datafaker | Mismo ejemplo | El caso no los necesita |
| Pruebas de pantalla de las pantallas que dependen del servidor | Guía 15 | Pedirían un servidor falso. Se probó la lógica y esas pantallas se revisaron a mano en teléfonos |
| Operaciones pendientes sin conexión | Propuesta técnica | Sin conexión, la app muestra lo guardado y las escrituras avisan el error |

## Cómo ejecutarla

Requisitos: una versión de Android Studio que soporte el Android Gradle Plugin 9.4.1 (el wrapper trae Gradle 9.6.0), internet la primera vez y un aparato o emulador con Android 7.0 (API 24) o superior. La app necesita el backend encendido: ver su [README](https://github.com/PabloRico25/junta-zaror-backend).

1. Encender el backend con `levantar.ps1`, desde la carpeta del backend.
2. Clonar el repositorio: `git clone https://github.com/PabloRico25/AppJuntaVecinos.git`
3. Abrir la carpeta con Android Studio y esperar a que termine la sincronización de Gradle.
4. Ejecutar el módulo `app` en un emulador. Por defecto la app llama a `http://10.0.2.2:9090`, que es el computador visto desde el emulador.

**Con un teléfono real.** Hay dos caminos, y en los dos el computador debe dejar pasar el puerto 9090 en su firewall y su IP debe estar en `app/src/main/res/xml/network_security_config.xml`:

- **Mismo wifi.** Se usa la IP del computador en esa red. Cambia cada vez que cambia la red.
- **Tailscale.** El teléfono y el computador están en la misma red de Tailscale y se usa la IP de Tailscale del computador, que no cambia con la red. Es lo que se usa en la presentación: ver [Presentación en sala](#presentación-en-sala).

Luego se compila con esa dirección:

```
gradlew assembleDebug -PurlServidor=http://IP-DEL-COMPUTADOR:9090/
```

Si el teléfono ya tenía la app instalada con otra firma, hay que desinstalarla antes.

**Usuarios de prueba.** Todos los datos son ficticios y la clave de todos es `1234`. Los carga el backend la primera vez que arranca.

| Correo | Rol |
|---|---|
| juan.perez@zaror.test | Vecino |
| ana.munoz@zaror.test | Vecina (empieza sin reservas) |
| pedro.soto@zaror.test | Vecino |
| maria.torres@zaror.test | Directiva, Secretaría |
| luis.rojas@zaror.test | Directiva, Tesorería |
| carmen.vidal@zaror.test | Directiva, Presidencia |

## Endpoints usados

**Propios** (todos por el gateway, `http://<equipo>:9090`; el detalle de cada cuerpo está en el [README del backend](https://github.com/PabloRico25/junta-zaror-backend) y en su `CONTRATO_API.md`). Son las funciones de `data/remote/ApiService.kt`:

| Servicio | Endpoints |
|---|---|
| auth | `POST /auth/login`, `POST /auth/registro`, `POST /auth/recuperar`, `POST /auth/restablecer`, `GET /usuarios`, `PUT /usuarios/yo` |
| reservas y accesos | `GET /dependencias`, `GET /reservas`, `POST /reservas`, `PUT /reservas/{id}/cancelar`, `PUT /reservas/{id}/confirmar`, `PUT /reservas/{id}/rechazar`, `GET /reservas/ocupacion`, `GET /accesos/usadas`, `POST /accesos` |
| pagos | `GET /pagos`, `GET /pagos/pagadas`, `POST /pagos`, `PUT /pagos/{id}`, `DELETE /pagos/{id}`, `GET /pagos/historial` |

**Externo.** `GET https://date.nager.at/api/v3/PublicHolidays/{año}/CL`, los feriados de Chile (Nager.Date, pública y sin clave). Se llama con su propio Retrofit (`FeriadosInstance`), sin el token de la junta, y se muestra en Disponibilidad.

## Trabajo colaborativo

Planificación en el [tablero de Trello](https://trello.com/b/Cb8xIwiv/appjuntavecinos-parcial-2). Commits por persona en este repositorio, al 2026-12-13 (`git shortlog -sn --all`): Pablo Rico, 184; William Rodríguez (`williykz`), 6. En el backend: Pablo Rico, 25. El historial completo, con las ramas y los pull requests, está en la pestaña Commits de GitHub.

## Pruebas

**259 pruebas unitarias** en `app/src/test`, con Kotest, MockK y coroutines-test. Cubren las reglas de fechas, bloques horarios, QR y puerta, el resumen financiero, las validaciones, los mensajes de error del servidor, el `TokenInterceptor`, los repositorios (incluido el de feriados), los avisos de notificación y los ViewModel del login, registro, perfil, recuperación de clave, nueva reserva (incluido el doble toque), mis reservas, disponibilidad, reservas de la directiva, registrar pago, pagos, resumen y avisos. Se ejecutan con `gradlew testDebugUnitTest`.

**Cobertura: 84 % del código lógico** (1044 de 1234 líneas, medido el 2026-12-04). La mide JaCoCo: `gradlew createDebugUnitTestCoverageReport` deja el informe en `app/build/reports/coverage/test/debug/index.html`. Se cuenta como código lógico `viewmodel/`, `utils/`, `data/repository/` y `data/remote/`. Quedan fuera las pantallas (`ui/`), el código que Room genera solo (`*_Impl`) y las piezas atadas al teléfono, que se prueban en él: `AppDatabase`, `PuertaPreferencias`, `RetrofitInstance`, `FeriadosInstance`, `Notificaciones`, `QrImagen`, `ComprobanteUtils`, `TamanoPantallaUtils` y `EventosSesion`. Lo que menos cubren las pruebas son los ViewModel de la puerta y de Escanear, que dependen de la cámara.

**17 pruebas de pantalla** con Compose UI Test en `app/src/androidTest`, como pide la Guía 15. Muestran la pantalla de verdad y la tocan como lo haría una persona: el Login con sus validaciones, sus enlaces a Crear cuenta y Olvidé mi clave y el gesto de 7 toques de la puerta, la sesión vencida, la solicitud enviada, los errores con y sin botón Reintentar, el resultado de la puerta, las tarjetas de reserva y el botón que pasa debajo del campo con letra muy grande. Ninguna depende de la respuesta del servidor. Necesitan un teléfono o un emulador y se ejecutan con `gradlew connectedDebugAndroidTest`.

El backend tiene otras **97 pruebas** propias.

**Pruebas en vivo.** El 2026-11-19 y el 2026-11-20 se recorrió la app completa en dos teléfonos reales conectados por Tailscale, con una sesión distinta en cada uno: el login con todos sus errores (incluido el servidor apagado), Nueva reserva con un doble toque en Enviar, el detalle, la cancelación, la disponibilidad con un feriado, Finanzas por mes, la confirmación y el rechazo desde la Secretaría, el registro, la edición y la eliminación de pagos desde la Tesorería, las notificaciones que llegan al otro teléfono y la campana. Antes, en el Parcial 4, el APK de `release` se probó con letra grande, con animaciones reducidas y matando la app en segundo plano, y el modo puerta leyó el QR de un ticket real. Para el EFT, el 2026-12-04 se probó en un teléfono real lo nuevo: crear una cuenta, recuperar la clave con el código, entrar con la clave nueva y editar el perfil; ese día también pasaron en el teléfono las 17 pruebas de pantalla.

## Presentación en sala

En la presentación el backend corre en el notebook de quien presenta y los teléfonos lo alcanzan por Tailscale. El porqué está en [DECISIONES.md](DECISIONES.md).

**Cómo está montado**

- **Dirección fija.** El notebook tiene en Tailscale la IP `100.65.13.28`, que no cambia con la red. El APK se compila con `-PurlServidor=http://100.65.13.28:9090/` y esa IP está en `network_security_config.xml`, que es lo que deja a Android usar http hacia ella.
- **Solo entra el gateway.** El firewall del notebook acepta el puerto 9090 únicamente desde el rango de Tailscale, y los tres servicios escuchan solo en `127.0.0.1`. El comando de la regla y los scripts para encender y apagar todo están en el [README del backend](https://github.com/PabloRico25/junta-zaror-backend).
- **Permisos de Tailscale.** Cada aparato necesita Tailscale instalado y un permiso en la política de acceso de la cuenta para llegar al notebook solo por el puerto TCP 9090.
- **Internet.** Tailscale necesita alguna salida a internet para conectar los aparatos, y la API de feriados también. Si la red de la sala no sirve, se comparte internet desde un teléfono (hotspot).

**Antes de presentar**

1. Notebook conectado al cargador y con la suspensión desactivada, para que no se duerma a mitad de la presentación.
2. Tailscale conectado en el notebook y en cada aparato que se vaya a usar.
3. Encender el backend con `levantar.ps1` y esperar el mensaje "Todo encendido". Tarda varios minutos: hacerlo antes de entrar a la sala.
4. Abrir `http://100.65.13.28:9090/dependencias` en el navegador del teléfono. Debe mostrar las dos salas. Si las muestra, el camino completo funciona.
5. Correr `reiniciar-datos.ps1` para partir con los datos de ejemplo y el historial de pagos vacío. Se hace el mismo día porque las fechas de las reservas de ejemplo se calculan a partir del día en que se corre el script.
6. Iniciar sesión en cada aparato con su usuario de prueba y aceptar el permiso de notificaciones.

**Si algo falla**

| Síntoma | Qué revisar |
|---|---|
| La app dice que no puede conectar | Que el backend esté encendido (el notebook pudo suspenderse), Tailscale conectado en el teléfono y en el notebook, y el paso 4 de arriba |
| La red de la sala bloquea o no tiene internet | Compartir internet desde un teléfono al notebook y a los demás aparatos |
| Un servicio no responde | Correr `levantar.ps1` otra vez (deja como está lo que ya funciona) y leer `logs\<servicio>.log` |
| No llegan las notificaciones | Que la app esté abierta en los dos teléfonos y que se haya aceptado el permiso. Llegan hasta 10 segundos después del cambio |
| Disponibilidad dice que no pudo consultar los feriados | Falta salida a internet. El resto de la pantalla sigue funcionando |
| La puerta no abre | Hace falta una reserva de hoy, confirmada y pagada, y dentro de su ventana de ingreso: de 10 minutos antes a 15 después de la hora de inicio, con la sede abierta de 09:00 a 22:00 |
| Se cerró la sesión de golpe | Es esperado si el sistema mató la app o si pasaron 12 horas: se vuelve a entrar |

## APK firmado

El APK de `release` (versión 1.2, `versionCode` 3) se firma con la llave `app/junta-zaror-eft.jks`. La configuración de la firma está en `app/build.gradle.kts` (`signingConfigs`), y lee la ruta del `.jks`, el alias y las claves desde `keystore.properties`, en la raíz del proyecto. Con él, `gradlew assembleRelease` deja el APK firmado en `app/build/outputs/apk/release/app-release.apk`. También se puede firmar desde Android Studio con Build, Generate Signed App Bundle or APK, como se vio en clase, eligiendo ese mismo `.jks`.

El release usa la optimización de R8 y las reglas de `app/proguard-rules.pro`, que conservan los modelos que Gson lee del servidor y las clases de ML Kit. Sin esa última regla el APK se cerraba al abrir la cámara de la puerta. **Ubicación:** el APK queda en `app/build/outputs/apk/release/app-release.apk`, el `.jks` en `app/junta-zaror-eft.jks` y sus datos en `keystore.properties`. La pauta del EFT pide la llave en el repositorio, funcional y con su configuración. Por eso se creó una llave solo para esta entrega, con una clave que no se usa en ningún otro lado: en una app real la llave nunca se publica, porque quien la tenga puede firmar versiones falsas.

La dirección del servidor se fija al compilar. Para que el APK apunte a la de Tailscale, se escribe `urlServidor=http://100.65.13.28:9090/` en el `gradle.properties` del usuario (`%USERPROFILE%\.gradle\gradle.properties`), no en el del proyecto, y se vuelve a firmar. Sin esa línea el APK usa la del emulador (`10.0.2.2`) y no conecta en un teléfono real. R8 deja un archivo `mapping.txt` junto al APK, que sirve para leer los errores de un APK de `release`.

Si el teléfono tenía la app instalada con otra firma, Android la rechaza: hay que desinstalarla primero.

## Estructura del proyecto

```
AppJuntaVecinos/
├─ app/
│  ├─ build.gradle.kts              módulo: SDK mínimo 24, objetivo 36, dependencias, URL del servidor,
│  │                                cobertura (JaCoCo) y firma del release
│  ├─ proguard-rules.pro            reglas de R8 para el APK de release
│  └─ src/
│     ├─ main/
│     │  ├─ AndroidManifest.xml     permisos de cámara, internet y notificaciones, y actividad principal
│     │  ├─ assets/licencias/       licencias de las tipografías
│     │  ├─ res/                    íconos, tipografías, colores, textos, tema y configuración de red
│     │  └─ java/com/example/appjuntavecinos/
│     │     ├─ MainActivity.kt
│     │     ├─ navigation/          AppNavigation (NavHost, barras y ciclo de avisos), Destinos, Rutas y Transiciones
│     │     ├─ ui/
│     │     │  ├─ theme/            Color, ColoresJunta, Theme (claro y oscuro) y Type
│     │     │  ├─ components/       botones/, estados/, imagenes/, tarjetas/ (por tipo), puerta/ (lector de QR,
│     │     │  │                    diálogo y resultado) y estructura/ (cabecera, menú, contenido centrado)
│     │     │  └─ screens/          una pantalla por archivo
│     │     ├─ viewmodel/           un ViewModel por flujo: estado y validaciones
│     │     ├─ utils/               formato/ (fechas, texto, cargo), validacion/ (validaciones, clave y hash),
│     │     │                       puerta/ (QR), finanzas/ (resumen, comprobante), reservas/ (bloques),
│     │     │                       interfaz/ (movimiento, tamaño de pantalla) y notificaciones/ (avisos)
│     │     └─ data/
│     │        ├─ model/            entidades de Room, DTO del servidor y de la API de feriados, y estados de
│     │        │                    formulario (UiState)
│     │        ├─ remote/           ApiService y RetrofitInstance (servidor), FeriadosApiService y
│     │        │                    FeriadosInstance (API externa), TokenInterceptor, SesionToken,
│     │        │                    EventosSesion y ErroresApi
│     │        └─ repository/       JuntaRepository, FeriadoRepository, DAOs, AppDatabase y PuertaPreferencias
│     ├─ test/                      pruebas unitarias
│     └─ androidTest/               pruebas de pantalla
├─ docs/                            diagrama de arquitectura
├─ gradle/libs.versions.toml        versiones de todas las dependencias
├─ keystore.properties              datos de la firma del APK (la llave está en app/junta-zaror-eft.jks)
├─ build.gradle.kts, settings.gradle.kts, gradlew y gradlew.bat
├─ DECISIONES.md
└─ README.md
```

## Limitaciones

- La firma del QR es de demostración. La clave está dentro de la app y el repositorio es público, así que alguien que lea el código podría fabricar un QR. Para un uso real el servidor debería firmarlo.
- Escanear y la puerta revisan la firma del QR, la sala, el horario y si ya se usó, pero no si el pago sigue registrado. Si la Tesorería elimina el pago de un arriendo, un QR que ya se mostró sigue sirviendo hasta que se cierre la ventana de ingreso.
- El token de la puerta dura 7 días y tiene los mismos permisos de la cuenta de la directiva que la activó. Para un uso real debería servir solo para registrar ingresos.
- Sin conexión, la app muestra lo último que descargó. No se puede pedir una reserva ni registrar un pago, y esas acciones no se guardan para enviarlas después.
- La clave se envía al servidor sin cifrar por la red local de desarrollo. En un uso real iría sobre HTTPS.
- El token vive en memoria: al cerrar la app hay que iniciar sesión otra vez.
- Las notificaciones son locales: llegan con la app abierta o recién minimizada, hasta 10 segundos después del cambio. Con la app cerrada del todo no llegan. Para eso haría falta un servicio de mensajes como Firebase Cloud Messaging.
- La API de feriados necesita internet. Si no responde, Disponibilidad lo avisa y sigue funcionando sin el dato.
- El lector de códigos de Google necesita Google Play Services. Si no está, se puede escribir el código corto.
- El modo puerta es simulado y no abre ninguna cerradura. La clave de salida se escribe con el teclado normal del celular, que a veces agrega una mayúscula o un espacio de más.
- El comprobante de un pago no se sube al servidor: solo viaja una referencia.
- El resumen financiero muestra totales, no una lista de movimientos. El detalle de cada pago está en Pagos, que solo ve la directiva.
- Solo el Resumen cambia su disposición según el ancho de la pantalla. En el resto el contenido se limita a 640 dp de ancho y se centra.
