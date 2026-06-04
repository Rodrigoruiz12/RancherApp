from ultralytics import YOLO
import cv2

# Tu modelo entrenado
ruta_modelo = r'C:\Users\s-f-d\OneDrive\Escritorio\vaquita\runs\segment\ProyectoVacas\vaca_segmentacion_FINAL\weights\last.pt'
model = YOLO(ruta_modelo)

# La foto de prueba local
foto_prueba = r'C:\Users\s-f-d\OneDrive\Escritorio\MUUU2\vaca30.jpg'

print("¡Iniciando prueba rápida de la IA...")

# Ejecutamos la predicción
model.predict(foto_prueba, show=True, conf=0.3)

cv2.waitKey(0)