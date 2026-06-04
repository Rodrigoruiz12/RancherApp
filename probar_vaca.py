from ultralytics import YOLO

# 1. Cargar TU modelo entrenado (el archivo best.pt)
# Usamos la letra 'r' antes de las comillas para que Windows lea bien las barras (\)
ruta_modelo = r'C:\Users\s-f-d\OneDrive\Escritorio\vaquita\runs\segment\ProyectoVacas\vaca_segmentacion2\weights\best.pt'
model = YOLO(ruta_modelo)

# 2. Descargar una foto de prueba directamente de Wikipedia
url_vaca_prueba = 'https://upload.wikimedia.org/wikipedia/commons/0/0c/Cow_female_black_white.jpg'

print("\nPon a prueba la IA...")
# 3. La instrucción "save=True" guardará la foto con la silueta dibujada
resultados = model(url_vaca_prueba, save=True)

print("\n¡Proceso terminado!")
print("Busca en la carpeta: vaquita/runs/segment/predict para ver a tu IA en acción.")