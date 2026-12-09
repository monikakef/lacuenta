"""Publica la app web en app/ para que los móviles se actualicen solos.

Uso:
    python herramientas/publicar_app.py <numero_de_version> [nativo]

Coge lo que haya en web/, lo empaqueta como app/bundle-1.<numero>.zip y
reescribe app/version.json. Después hay que hacer commit y push de app/.

<nativo> es la versión mínima de carcasa que necesita el bundle (el valor de
`nativo` en android/app/build.gradle.kts). Solo hay que subirlo si la web
empieza a necesitar algo que la carcasa vieja no sabe hacer; entonces los
móviles con el APK antiguo se quedan en la versión anterior hasta reinstalar.
"""
import hashlib
import json
import sys
import zipfile
from pathlib import Path

raiz = Path(__file__).resolve().parent.parent
numero = int(sys.argv[1])
nativo = int(sys.argv[2]) if len(sys.argv) > 2 else 1

origen = raiz / "web"
if not (origen / "index.html").is_file():
    sys.exit("No hay web/index.html")

destino = raiz / "app"
destino.mkdir(exist_ok=True)
for viejo in destino.glob("bundle-*.zip"):
    viejo.unlink()

version = f"1.{numero}"
archivo = destino / f"bundle-{version}.zip"
with zipfile.ZipFile(archivo, "w", zipfile.ZIP_DEFLATED) as z:
    for f in sorted(origen.rglob("*")):
        if f.is_file():
            z.write(f, f.relative_to(origen).as_posix())

datos = {
    "version": version,
    "archivo": archivo.name,
    "checksum": hashlib.sha256(archivo.read_bytes()).hexdigest(),
    "nativo": nativo,
}
(destino / "version.json").write_text(json.dumps(datos, indent=2) + "\n", encoding="utf-8")
print(datos)
