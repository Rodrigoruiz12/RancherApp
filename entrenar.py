from ultralytics import YOLO
import torch

def entrenar_modelo():
    device = '0' if torch.cuda.is_available() else 'cpu'
    print(f"--- Entrenando en: {torch.cuda.get_device_name(0) if device == '0' else 'CPU'} ---")

    model = YOLO('yolov8n-seg.pt')

    model.train(
        data='dataset_v1/data.yaml',
        epochs=300,
        imgsz=640,
        batch=16,
        device=device,
        project='ProyectoVacas',
        name='vaca_v1_roboflow',
        patience=50,
    )

    print("--- Entrenamiento finalizado ---")
    print("Pesos en: ProyectoVacas/vaca_v1_roboflow/weights/best.pt")

if __name__ == '__main__':
    entrenar_modelo()