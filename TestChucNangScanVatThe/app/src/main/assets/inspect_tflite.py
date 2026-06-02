import tensorflow as tf

def main():
    interpreter = tf.lite.Interpreter(model_path="yolov8s-oiv7_float32.tflite")
    interpreter.allocate_tensors()
    input_details = interpreter.get_input_details()
    output_details = interpreter.get_output_details()
    
    print("Input details:")
    print(input_details)
    print("\nOutput details:")
    print(output_details)

if __name__ == "__main__":
    main()
