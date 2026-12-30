# CynthiStuff

Plugin para Paper 26.4 (Java 25): misiones, avisos de tótems y mensajes de entrada.

## Antes de instalar
- **No se ha hecho una compilación real con Gradle** ni se ha probado en un servidor. El código se revisó
  con `javac` 21 contra las fuentes de la API de Paper (rama 26.4.1, 29-12-2026), sin errores ni avisos en el código del plugin.
- A fecha de 29-12-2026 las builds de Paper 26.4 figuraban como alpha. Prueba primero en un servidor
  de prueba y haz copia de seguridad del mundo.

## Compilar
Necesitas JDK 25 (`java -version`) e internet la primera vez.

    Windows:      gradlew.bat build
    Linux/macOS:  chmod +x gradlew && ./gradlew build

El resultado es `build/libs/CynthiStuff.jar`.

Si tu versión exacta de Paper no coincide, ajusta `paper-api:26.4.build.+` en `build.gradle.kts`.

## Compilar en GitHub
1. Sube el contenido de esta carpeta a un repositorio (`build.gradle.kts` debe quedar en la raíz).
2. Abre la pestaña **Actions** y la ejecución **Compilar CynthiStuff**.
3. Con la marca verde, descarga **CynthiStuff** en **Artifacts** (es un ZIP con el `.jar` dentro).

## Instalar
1. Copia `CynthiStuff.jar` en la carpeta `plugins/` del servidor.
2. Reinicia el servidor (no uses `/reload`).
3. Edita los archivos de `plugins/CynthiStuff/` y aplica con `/cynthistuff reload`.

## Comandos y permisos
| Comando | Permiso | Por defecto |
|---|---|---|
| `/misiones` | `cynthistuff.misiones` | todos |
| `/joinmsg [set <mensaje>\|reset\|toggle]` | `cynthistuff.joinmsg` | todos |
| `/cynthistuff` | ninguno | todos |
| `/cynthistuff reload` | `cynthistuff.reload` | OP |

## Configurar
- `config.yml`: prefijo, mensajes, tótems, mensaje predeterminado, rotación, recompensas por
  dificultad, premio especial y activación de cada función (`funciones`).
- `misiones.yml`: lista de misiones. Puedes añadir, quitar o cambiar; las instrucciones están al inicio
  del archivo. Una misión mal escrita se omite y se avisa en la consola.
- Al actualizar el plugin, los archivos ya creados no se sobrescriben.

## Cómo funciona
- Las diarias alternan 24 h disponibles y 24 h de descanso (`horas-activas`, `horas-descanso`). El primer
  ciclo empieza activo al instalar y se guarda en `rotacion.yml` (bórralo, con el servidor apagado, para
  reiniciarlo).
- En las horas activas hay 3 misiones media-difíciles iguales para todos, que cambian cada 2 horas. El
  progreso sin terminar se pierde al cambiar.
- `/misiones` tiene tres pestañas: Diarias, Generales y Crafteos.
- Las generales se completan una sola vez por jugador.
- Todas las misiones activas avanzan solas; la recompensa se entrega al completarlas.
- Solo se avanza en supervivencia o aventura, en mundos Overworld.
- Los bloques colocados por jugadores no cuentan (los cultivos solo cuentan maduros). La marca se
  aplica a los bloques colocados desde que el plugin está instalado.
- Las criaturas de generadores y huevos no cuentan (configurable).
- Al completar 100 diarias se entrega, una sola vez, un libro de Filo VI para aplicar en el yunque.
- Las misiones solo dan objetos, no experiencia.
- `/joinmsg toggle` desactivado muestra el mensaje predeterminado.
- Colores en `/joinmsg`: `&a`, `&l`, `&#ff88cc`. `{player}` inserta tu nombre; si no lo pones,
  se antepone para evitar suplantaciones (`entrada.exigir-nombre`).

## Crafteos (mesa de trabajo)
| Resultado | Arriba | Medio | Abajo |
|---|---|---|---|
| Élitros con Protección II | bloque diamante, lingote netherita, bloque diamante | manzana de Notch, libro Protección II, manzana de Notch | igual que arriba |
| Poción de Tranquilidad | bloque amatista, manzana dorada, bloque amatista | fragmento de eco, frasco, fragmento de eco | igual que arriba |
| Poción Antifantasmas | membrana, pararrayos, membrana | diamante, frasco, diamante | igual que arriba |

El libro debe tener solo Protección II. Las recetas se ven en la pestaña Crafteos de `/misiones`.

| Poción | Efecto | Duración | Enfriamiento | Radio |
|---|---|---|---|---|
| Tranquilidad | sin monstruos nuevos (los que ya están se quedan) | 2 min | 10 min | 48 |
| Antifantasmas | sin phantoms nuevos; un rayo sin daño elimina a los cercanos | 5 min | 15 min | 64 |

Al beberlas aparece un aviso en pantalla y un contador arriba que solo ve quien las bebió. Los tiempos se
cambian en `pociones`. El tiempo sigue corriendo si te desconectas.

## Datos
`plugins/CynthiStuff/jugadores/<uuid>.yml` (progreso y mensaje) y `rotacion.yml` (diarias activas).

## Prueba rápida
1. Baja `misiones-necesarias` a 1, recarga y completa una diaria: debes recibir el libro (aplícalo en un yunque y comprueba que queda en Filo VI)
   (una sola vez por jugador; para repetir, borra su archivo con el servidor apagado). Restaura el 100.
2. Coloca y rompe un tronco: no debe sumar.
3. Fabrica con clic y con Shift + clic y revisa el progreso.
4. Activa un tótem y prueba `/joinmsg set`, reconectando después.
