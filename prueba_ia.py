from ultralytics import YOLO
import cv2

# Tu modelo entrenado
ruta_modelo = r'runs\segment\ProyectoVacas\vaca_v1_roboflow\weights\best.pt'
model = YOLO(ruta_modelo)

# La foto de prueba local
foto_prueba = r'C:\Users\s-f-d\Downloads\frisona.jpg'

print("¡Iniciando prueba rápida de la IA...")

# Ejecutamos la predicción
model.predict(foto_prueba, show=True, conf=0.3)

resultados = model.predict(foto_prueba, conf=0.3, save=True)
print("Confianza:", resultados[0].boxes.conf.tolist())

cv2.waitKey(0)