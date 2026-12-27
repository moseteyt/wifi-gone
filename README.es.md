# wifi-gone

Una app de Android que hace sonar y vibrar el móvil cuando pierde el wifi, para que no descubras más tarde que estabas gastando datos o que no tenías conexión.

[English](README.md) · **Español**

<img src="docs/screen-es.png" width="270" alt="La app: «Con wifi. Te avisaré cuando se pierda», y sus ajustes">

## Por qué

Android pasa del wifi a los datos sin decir nada, y si los datos están apagados te quedas sin conexión. En el foro de F-Droid alguien [pidió en noviembre de 2026](https://forum.f-droid.org/t/notify-when-losing-wifi/34982) algo que hiciera ruido o vibrara al perder el wifi, después de salir de casa con los datos apagados y darse cuenta al mandar un mensaje importante.

Las apps de automatizar (MacroDroid, Tasker, Automate) pueden hacerlo si montas tú la regla, y hacen mucho más. El 27 de diciembre de 2026 no encontré ninguna app libre solo para esto.

## Instalación

1. Baja el APK de la [última versión](https://github.com/moseteyt/wifi-gone/releases/latest) y ábrelo en el móvil. Android te pedirá permiso para instalar desde el navegador.
2. Pulsa **Avísame**.
3. Si la app dice «El móvil puede parar la vigilancia», pulsa **Permitirlo**.

Android 8.0 o posterior. No está en Google Play ni en F-Droid.

## Uso

- **Esperar antes de avisar:** 3 segundos, 20 segundos, 1 minuto o 5 minutos. Si el wifi vuelve en ese tiempo, no dice nada.
- **El aviso** dice si el móvil está usando datos o no tiene otra conexión, y lleva un botón a los interruptores de red.
- **Si apagas tú el wifi** se calla, salvo que le pidas lo contrario en los ajustes.
- **Cuando vuelve el wifi** también puede avisarte.
- **Sonido y vibración** abre la pantalla de Android para elegirlos.
- Arranca sola al encender el móvil.

## Límites

- Nota que el móvil ha *salido* del wifi, no que el wifi siga ahí pero sin Internet.
- No enciende ni apaga el wifi o los datos: Android ya no deja hacerlo a las apps.
- No puede recordarte que enciendas el wifi al llegar a casa, porque necesitaría tu ubicación.
- En silencio o en No molestar, el aviso es tan discreto como cualquier otra notificación.
- Mientras vigila hay una notificación fija; Android obliga. Algunas marcas cierran igualmente las apps en segundo plano: abre la app y vuelve a empezar.
- Probada en emuladores con Android 8 y 15, todavía no en un móvil físico.

## Privacidad

No tiene permiso de Internet, así que no puede enviar nada. Sabe si hay wifi, no cómo se llama ni dónde estás. Sin anuncios, rastreadores ni cuentas.

## Desarrollo

Kotlin, sin bibliotecas. `./gradlew testDebugUnitTest` para las reglas y `./gradlew connectedDebugAndroidTest` en un emulador, donde apaga el wifi de verdad.

## Licencia

[MIT](LICENSE)
