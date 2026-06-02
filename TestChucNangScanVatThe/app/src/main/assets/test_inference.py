import tensorflow as tf
import numpy as np

def main():
    interpreter = tf.lite.Interpreter(model_path="yolov8s-oiv7_float32.tflite")
    interpreter.allocate_tensors()
    
    input_details = interpreter.get_input_details()
    output_details = interpreter.get_output_details()
    
    # Create a dummy image (zeros)
    dummy_input = np.zeros((1, 640, 640, 3), dtype=np.float32)
    
    interpreter.set_tensor(input_details[0]['index'], dummy_input)
    interpreter.invoke()
    
    output_data = interpreter.get_tensor(output_details[0]['index'])
    print(f"Output shape: {output_data.shape}")
    
    # output_data is [1, 605, 8400]
    # Boxes:
    boxes = output_data[0, 0:4, :]
    print(f"Boxes min/max: {np.min(boxes)} / {np.max(boxes)}")
    
    # Confidences:
    confs = output_data[0, 4:, :]
    print(f"Confidences min/max: {np.min(confs)} / {np.max(confs)}")
    
    # Check if there are any confidences exactly equal to 1.0
    print(f"Any exactly 1.0? {np.any(confs == 1.0)}")
    print(f"Any > 1.0? {np.any(confs > 1.0)}")
    
if __name__ == "__main__":
    main()
