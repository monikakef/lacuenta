# lacuenta — La cuenta byFran

Marcador para el juego de mesa **La Cuenta** (2Tomatoes Games), adaptado hasta **14 jugadores**.
Lleva la cuenta de los ahorros de cada uno, quién paga en cada bar y cómo se reparte.

Mismo montaje que CestaMixta: el APK es una carcasa fina y la app de verdad viaja
en `app/bundle-*.zip`. El móvil comprueba `app/version.json` al arrancar y se
actualiza solo, sin reinstalar nada.

## Qué hay aquí

| Carpeta | Qué es |
|---|---|
| `web/` | La app. Un único `index.html`, sin dependencias ni compilación. |
| `app/` | El bundle publicado y `version.json`. Es lo que descargan los móviles. |
| `android/` | La carcasa nativa (WebView). Casi nunca cambia. |
| `herramientas/publicar_app.py` | Empaqueta `web/` y reescribe `version.json`. |

## Publicar un cambio en la app

```bash
# 1. editar web/index.html
python herramientas/publicar_app.py 2      # sube a la versión 1.2
git add app web && git commit -m "App 1.2" && git push
```

Los móviles lo cogen la próxima vez que abran la app.

## Ahorro inicial

Las reglas van de 900 € con 3 jugadores a 1.400 € con 8, o sea 100 € más por jugador.
Se mantiene esa progresión hasta 14:

| Jugadores | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 | 13 | 14 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Ahorro | 900 | 1.000 | 1.100 | 1.200 | 1.300 | 1.400 | 1.500 | 1.600 | 1.700 | 1.800 | 1.900 | 2.000 |

Se puede cambiar a mano antes de empezar la partida.

Con 14 jugadores hacen falta **dos barajas**: el juego trae 100 cartas y se reparten 5 a cada uno.

## El APK

Lo compila GitHub Actions (`.github/workflows/compilar-apk.yml`) y queda como artefacto
`la-cuenta-apk`. Solo hay que volver a compilarlo si cambia algo de `android/`.

### Firma

Sin configurar nada, el APK sale firmado con la clave de depuración: se instala bien,
pero si algún día se recompila la carcasa, la clave será otra y Android no dejará
actualizar encima (hay que desinstalar e instalar de nuevo).

Para evitarlo, se crea una clave una vez y se guarda en los secretos del repositorio:

```bash
keytool -genkeypair -v -keystore firma.jks -alias lacuenta \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass TU_CLAVE -keypass TU_CLAVE -dname "CN=La cuenta"
base64 -w0 firma.jks     # esto va en el secreto FIRMA_B64
```

En *Settings → Secrets and variables → Actions*: `FIRMA_B64` (lo de arriba) y
`FIRMA_PASS` (la clave). El keystore **no** se sube al repositorio.

## Cómo se reparte la cuenta

Quien la pide paga el total de lo que se haya jugado en la ronda. Encima de eso:

- **Propina**: suma el precio de la tapa más barata.
- **A medias**: la mitad cada uno, entre quien la pide y otro jugador.
- **A escote**: entre todos los que no estén en el baño ni de cumpleaños.

Quien está **en el baño** o **de cumpleaños** se marca dentro del panel de la cuenta:
toca su nombre para ponerlo en el baño, otra vez para cumpleaños y otra para quitarlo.
Ninguno paga ni entra en el reparto. Quien cumple años sí puede pedir la cuenta:
su parte la pagan los demás (a medias, la paga entera el otro). Al cerrar la cuenta se limpian solos.

La partida acaba cuando alguien se queda sin ahorros; gana quien más conserve.
Si hay empate, desempata quien lleve más dinero suelto encima.

Las cuentas se hacen en céntimos enteros, así que a escote entre 13 no se pierde
ni se inventa ningún céntimo: el sobrante va a quien pide la cuenta.
