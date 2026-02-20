"""
Генератор моделей блока пиццы для Minecraft.

Пицца — круглый блок высотой 4 пикселя. Делится на 8 треугольных секторов.
При каждом откусе один сектор исчезает, как в настоящей пицце.

Каждый пиксель (1x4x1 кубоид) принадлежит определённому сектору.
Сектор определяется углом от центра пиццы (atan2).
Пиксели группируются в прямоугольники (greedy merging) для оптимизации.
"""

import json
import math
import os

# Параметры пиццы
CENTER = 8.0       # Центр пиццы (между пикселями 7 и 8)
RADIUS = 7.0       # Радиус в пикселях
HEIGHT = 4         # Высота пиццы в пикселях
NUM_SLICES = 8     # Количество кусочков

OUTPUT_DIR = "src/main/resources/assets/epstein-mod/models/block"


def is_in_circle(x, z):
    """Проверяет, попадает ли пиксель в круг пиццы."""
    dx = (x + 0.5) - CENTER
    dz = (z + 0.5) - CENTER
    return dx * dx + dz * dz <= RADIUS * RADIUS


def get_slice(x, z):
    """Определяет, к какому сектору (0-7) принадлежит пиксель по углу от центра."""
    dx = (x + 0.5) - CENTER
    dz = (z + 0.5) - CENTER
    angle = math.degrees(math.atan2(dz, dx))
    if angle < 0:
        angle += 360
    # Каждый сектор = 45°, сдвиг на 22.5° чтобы границы были ровными
    return int((angle + 22.5) / 45.0) % NUM_SLICES


def get_present_pixels(eaten_slices):
    """Возвращает set пикселей, которые ещё не съедены."""
    pixels = set()
    for x in range(16):
        for z in range(16):
            if is_in_circle(x, z) and get_slice(x, z) not in eaten_slices:
                pixels.add((x, z))
    return pixels


def greedy_merge(pixels):
    """
    Жадная группировка пикселей в прямоугольники.
    Сначала объединяем по строке (ось X), потом расширяем вниз (ось Z).
    Это уменьшает количество элементов модели.
    """
    remaining = set(pixels)
    rects = []

    for z in range(16):
        x = 0
        while x < 16:
            if (x, z) in remaining:
                # Находим горизонтальную полосу
                x_start = x
                while x < 16 and (x, z) in remaining:
                    x += 1
                x_end = x

                # Пробуем расширить вниз (увеличивая z)
                z_end = z + 1
                while z_end < 16:
                    if all((xx, z_end) in remaining for xx in range(x_start, x_end)):
                        z_end += 1
                    else:
                        break

                # Убираем все пиксели этого прямоугольника из remaining
                for zz in range(z, z_end):
                    for xx in range(x_start, x_end):
                        remaining.discard((xx, zz))

                rects.append((x_start, z, x_end, z_end))
            else:
                x += 1

    return rects


def make_element(x1, z1, x2, z2):
    """Создаёт JSON-элемент кубоида для модели Minecraft."""
    return {
        "from": [x1, 0, z1],
        "to": [x2, HEIGHT, z2],
        "faces": {
            "up":    {"uv": [x1, z1, x2, z2], "texture": "#top"},
            "down":  {"uv": [x1, z1, x2, z2], "texture": "#bottom", "cullface": "down"},
            "north": {"uv": [x1, 0, x2, HEIGHT], "texture": "#side"},
            "south": {"uv": [x1, 0, x2, HEIGHT], "texture": "#side"},
            "east":  {"uv": [z1, 0, z2, HEIGHT], "texture": "#side"},
            "west":  {"uv": [z1, 0, z2, HEIGHT], "texture": "#side"}
        }
    }


def generate_model(bites):
    """
    Генерирует JSON-модель для состояния с {bites} откусами.
    bites=0 → полная пицца, bites=7 → последний кусочек.
    """
    eaten = set(range(bites))
    pixels = get_present_pixels(eaten)
    rects = greedy_merge(pixels)
    elements = [make_element(*r) for r in rects]

    return {
        "textures": {
            "top": "epstein-mod:block/pizza_top",
            "bottom": "epstein-mod:block/pizza_bottom",
            "side": "epstein-mod:block/pizza_side",
            "particle": "epstein-mod:block/pizza_top"
        },
        "elements": elements
    }


if __name__ == "__main__":
    os.makedirs(OUTPUT_DIR, exist_ok=True)

    for bites in range(8):
        model = generate_model(bites)
        filename = f"pizza_bites{bites}.json"
        filepath = os.path.join(OUTPUT_DIR, filename)
        with open(filepath, 'w') as f:
            json.dump(model, f, indent=2)
        print(f"  {filename}: {len(model['elements'])} elements")

    print("Done!")
