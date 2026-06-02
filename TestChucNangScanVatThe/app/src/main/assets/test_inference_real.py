import tensorflow as tf
import numpy as np

def main():
    interpreter = tf.lite.Interpreter(model_path="yolov8s-oiv7_float32.tflite")
    interpreter.allocate_tensors()
    
    input_details = interpreter.get_input_details()
    output_details = interpreter.get_output_details()
    
    # Create an image with a white square in the center
    img = np.zeros((1, 640, 640, 3), dtype=np.float32)
    img[0, 200:440, 200:440, :] = 1.0
    
    interpreter.set_tensor(input_details[0]['index'], img)
    interpreter.invoke()
    
    output_data = interpreter.get_tensor(output_details[0]['index'])
    
    # output_data is [1, 605, 8400]
    boxes = output_data[0, 0:4, :] # shape [4, 8400]
    confs = output_data[0, 4:, :]  # shape [601, 8400]
    
    max_confs = np.max(confs, axis=0) # shape [8400]
    best_idx = np.argmax(max_confs)
    
    print(f"Best anchor index: {best_idx}")
    print(f"Best confidence: {max_confs[best_idx]}")
    print(f"Best box: {boxes[:, best_idx]}")
    print(f"Best class: {np.argmax(confs[:, best_idx])}")
    
if __name__ == "__main__":
    main()
