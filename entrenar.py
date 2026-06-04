from ultralytics import YOLO
import torch

def entrenar_modelo():
    # 1. Verificar hardware
    device = '0' if torch.cuda.is_available() else 'cpu'
    print(f"--- Iniciando entrenamiento en: {torch.cuda.get_device_name(0) if device == '0' else 'CPU'} ---")

    # 2. Cargar el modelo base nano
    model = YOLO('yolov8n-seg.pt') 

    # 3. EL NUEVO ENTRENAMIENTO (Aquí está la magia)
    model.train(
        data='data.yaml', 
        epochs=300,        # Subimos de 50 a 300 para que tenga tiempo de aprender
        imgsz=640, 
        batch=4,           # Bajamos a 4 fotos por lote. Esto multiplica x4 los pasos de aprendizaje
        device=device,
        project='ProyectoVacas',
        name='vaca_segmentacion_FINAL', # Carpeta nueva para no confundirnos
        patience=50        # Si la IA deja de aprender por 50 epochs seguidos, se detiene sola
    )

    print("--- Entrenamiento Finalizado ---")
    print("El nuevo cerebro está en: ProyectoVacas/vaca_segmentacion_FINAL/weights/best.pt")

if __name__ == '__main__':
    entrenar_modelo()