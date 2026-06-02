import tensorflow as tf
import numpy as np

def main():
    interpreter = tf.lite.Interpreter(model_path="yolov8s-oiv7_float32.tflite")
    interpreter.allocate_tensors()
    
    input_details = interpreter.get_input_details()
    output_details = interpreter.get_output_details()
    
    # Create a dummy image (random)
    np.random.seed(42)
    dummy_input = np.random.rand(1, 640, 640, 3).astype(np.float32)
    
    interpreter.set_tensor(input_details[0]['index'], dummy_input)
    interpreter.invoke()
    
    output_data = interpreter.get_tensor(output_details[0]['index'])
    
    boxes = output_data[0, 0:4, :]
    print(f"Boxes min/max: {np.min(boxes)} / {np.max(boxes)}")
    
if __name__ == "__main__":
    main()
