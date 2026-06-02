import json
from ultralytics import YOLO

def main():
    try:
        model = YOLO("yolov8s-oiv7.pt")
        names = model.names
        # names is a dict {index: 'class_name'}
        
        # ensure sorted by index
        labels = [names[i] for i in range(len(names))]
        
        with open("oiv7_original_labels.txt", "w", encoding="utf-8") as f:
            for label in labels:
                f.write(f"{label}\n")
        print(f"Extracted {len(labels)} labels successfully.")
    except Exception as e:
        print(f"Error: {e}")

if __name__ == "__main__":
    main()
