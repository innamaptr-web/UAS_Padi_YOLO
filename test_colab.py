from ultralytics import YOLO

model = YOLO("best_colab.pt")
metrics = model.val(data="Dataset_YOLO/data.yaml", split="test", imgsz=960)

print("Precision :", metrics.box.mp)
print("Recall    :", metrics.box.mr)
print("mAP50     :", metrics.box.map50)
print("mAP50-95  :", metrics.box.map)