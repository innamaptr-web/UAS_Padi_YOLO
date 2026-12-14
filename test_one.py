from ultralytics import YOLO
from collections import Counter

model = YOLO("runs/detect/train/weights/best.pt")

results = model.predict(
    source="foto_uji/foto6.jpg",   # ganti nama file tiap kali
    conf=0.25,
    save=True
)

counter = Counter()

for result in results:
    for box in result.boxes:
        class_id = int(box.cls[0])
        confidence = float(box.conf[0])
        name = model.names[class_id]
        counter[name] += 1
        print("Class       :", name, " | Confidence :", round(confidence, 4))

print("\n==============================")
print("JUMLAH OBJEK")
print("==============================")

if not counter:
    print("Tidak ada objek terdeteksi")

for name, jumlah in counter.items():
    print(name, ":", jumlah)

results[0].show()