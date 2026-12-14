from ultralytics import YOLO

DATA = "Dataset_YOLO/data.yaml"

model = YOLO("yolo11n.pt")

model.train(
    data=DATA,
    epochs=50,
    imgsz=640,
    batch=4
)

metrics = model.val(data=DATA)

print("Precision :", metrics.box.mp)
print("Recall    :", metrics.box.mr)
print("mAP50     :", metrics.box.map50)
print("mAP50-95  :", metrics.box.map)