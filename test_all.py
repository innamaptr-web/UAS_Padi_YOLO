from ultralytics import YOLO

model = YOLO("runs/detect/train/weights/best.pt")
DATA = "Dataset_YOLO/data.yaml"

results = model.predict(
    source="Dataset_YOLO/test/images",
    conf=0.25,
    save=True
)

metrics = model.val(
    data=DATA,
    split="test"
)

print("Precision :", metrics.box.mp)
print("Recall    :", metrics.box.mr)
print("mAP50     :", metrics.box.map50)
print("mAP50-95  :", metrics.box.map)