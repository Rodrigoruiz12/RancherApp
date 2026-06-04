from ultralytics import YOLO
import cv2

# 1. El cerebro ganador
ruta_modelo = r'C:\Users\s-f-d\OneDrive\Escritorio\vaquita\runs\segment\ProyectoVacas\vaca_segmentacion_FINAL\weights\last.pt'
model = YOLO(ruta_modelo)

# 2. LA RUTA DEL ESCRITORIO (La que tú creaste)
# Ajusté la ruta para que busque en tu Escritorio de usuario
foto_prueba = r'C:\Users\s-f-d\OneDrive\Escritorio\vaca_test_final.jpg'

print(f"¡Analizando la foto editada: {foto_prueba}!")

# 3. Predicción
model.predict(foto_prueba, show=True, conf=0.3)

cv2.waitKey(0)