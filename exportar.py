from ultralytics import YOLO

# 1. Cargamos tu modelo ganador
ruta_modelo = r'C:\Users\s-f-d\OneDrive\Escritorio\vaquita\runs\segment\ProyectoVacas\vaca_segmentacion_FINAL\weights\last.pt'
modelo = YOLO(ruta_modelo)

print("Iniciando exportación a TFLite para Android...")

# 2. Exportamos (imgsz=640 es vital para estandarizar la entrada de la cámara del celular)
modelo.export(format='tflite', imgsz=640)