# -*- coding: utf-8 -*-
"""Regenera los diagramas y los documentos de análisis de Planilla de Campo (no toca la ERS ni los ejemplos):
diagramas C4, casos de uso, modelo de dominio y procesos; y Historias de Usuario, Casos de Uso, Modelo de Dominio y Procesos (.docx).
Uso (desde la carpeta del proyecto): python Documentacion/Herramientas/generar_documentacion.py
Mientras el usuario no edite a mano un .docx se regenera; si ya lo editó, ese documento se corrige editando su XML."""
import os
import subprocess
import sys

H = os.path.dirname(os.path.abspath(__file__))
DOC = os.path.dirname(H)
D = os.path.join(DOC, "Diagramas")

PASOS = [
    ("diagramas_c4.py", os.path.join(D, "C4")),
    ("diagramas_casos_uso.py", os.path.join(D, "Casos de Usos")),
    ("diagrama_dominio.py", os.path.join(D, "Modelo de Dominio", "Modelo_Dominio.png")),
    ("diagramas_procesos.py", os.path.join(D, "Procesos")),
    ("generar_historias.py", os.path.join(DOC, "Historias de Usuario.docx")),
    ("generar_casos_uso.py", os.path.join(DOC, "Casos de Uso.docx")),
    ("generar_modelo_dominio.py", os.path.join(DOC, "Modelo de Dominio.docx")),
    ("generar_procesos.py", os.path.join(DOC, "Procesos.docx")),
]

if __name__ == "__main__":
    os.makedirs(os.path.join(D, "Modelo de Dominio"), exist_ok=True)
    entorno = dict(os.environ, PYTHONIOENCODING="utf-8")
    for script, salida in PASOS:
        subprocess.run([sys.executable, os.path.join(H, script), salida], check=True, cwd=H, env=entorno)
