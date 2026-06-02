import os
import shutil
import subprocess
import sys

def main():
    try:
        import ultralytics
    except ImportError:
        print("Installing ultralytics...")
        subprocess.check_call([sys.executable, "-m", "pip", "install", "ultralytics"])
        from ultralytics import YOLO

    from ultralytics import YOLO

    print("Downloading and exporting YOLOv8n to TFLite...")
    model = YOLO("yolov8n.pt")
    # TFLite export
    model.export(format="tflite")

    # Move the file
    source = "yolov8n_saved_model/yolov8n_float32.tflite"
    dest_dir = "app/src/main/assets"
    os.makedirs(dest_dir, exist_ok=True)
    dest = os.path.join(dest_dir, "yolov8n.tflite")

    if os.path.exists(source):
        shutil.move(source, dest)
        print(f"Success! Model saved at: {dest}")
    else:
        print(f"Error: Could not find file {source} after export.")

if __name__ == "__main__":
    main()
