import tensorflow as tf
import numpy as np

def main():
    interpreter = tf.lite.Interpreter(model_path="yolov8s-oiv7_float32.tflite")
    interpreter.allocate_tensors()
    
    input_details = interpreter.get_input_details()
    output_details = interpreter.get_output_details()
    
    # Use zeros to see baseline grid centers
    dummy_input = np.zeros((1, 640, 640, 3), dtype=np.float32)
    interpreter.set_tensor(input_details[0]['index'], dummy_input)
    interpreter.invoke()
    
    output_data = interpreter.get_tensor(output_details[0]['index'])
    
    boxes = output_data[0, 0:4, 0:10]
    print(f"First 10 boxes:\n{boxes}")
    
if __name__ == "__main__":
    main()
