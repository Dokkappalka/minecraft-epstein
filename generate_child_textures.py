"""
Генератор текстур для 4 вариантов моба-ребёнка.

Создаёт 4 PNG-файла 64×64 в формате Minecraft entity skin.
Каждая текстура — упрощённый гуманоид-ребёнок с уникальной внешностью.

UV-маппинг соответствует модели ChildEntityModel:
- Голова  (6×6×6):  UV (0,0)
- Тело    (6×8×4):  UV (0,12)
- Правая рука (3×8×3): UV (20,12)
- Левая рука  (3×8×3): UV (32,12)
- Правая нога (3×8×3): UV (0,24)
- Левая нога  (3×8×3): UV (12,24)

Варианты:
0 — мальчик-афроамериканец (тёмная кожа, чёрные волосы, синяя футболка)
1 — девочка (светлая кожа, каштановые волосы, розовое платье)
2 — белый мальчик (светлая кожа, русые волосы, зелёная футболка)
3 — азиатский мальчик (желтоватая кожа, чёрные волосы, жёлтая футболка)

TODO: Замени сгенерированные текстуры на свои для лучшего качества.
      Можно нарисовать в любом редакторе (размер 64×64 PNG).
      UV-координаты описаны выше и в ChildEntityModel.java.

Запуск:
  python3 -m venv venv
  source venv/bin/activate
  pip install Pillow
  python3 generate_child_textures.py
"""

from PIL import Image, ImageDraw
import os

# Папка для сохранения текстур
OUTPUT_DIR = "src/main/resources/assets/epstein-mod/textures/entity/child"

# ==========================================
#  Цвета для каждого варианта
# ==========================================

# Каждый вариант определяет:
# - skin: цвет кожи
# - hair: цвет волос
# - shirt: цвет футболки/платья
# - pants: цвет штанов
# - shoes: цвет обуви
# - eyes: цвет глаз
VARIANTS = [
    {
        "name": "мальчик-афроамериканец",
        "skin": (101, 67, 33),      # тёмная кожа
        "hair": (30, 20, 10),        # чёрные волосы
        "shirt": (50, 80, 160),      # синяя футболка
        "pants": (50, 50, 60),       # тёмные штаны
        "shoes": (40, 30, 25),       # тёмные ботинки
        "eyes": (50, 30, 10),        # карие глаза
    },
    {
        "name": "девочка",
        "skin": (234, 192, 163),     # светлая кожа
        "hair": (139, 69, 19),       # каштановые волосы
        "shirt": (255, 120, 160),    # розовое платье
        "pants": (255, 100, 140),    # розовая юбка (часть платья)
        "shoes": (180, 80, 80),      # красные туфельки
        "eyes": (60, 120, 60),       # зелёные глаза
    },
    {
        "name": "белый мальчик",
        "skin": (245, 210, 180),     # светлая кожа
        "hair": (180, 140, 80),      # русые волосы
        "shirt": (60, 150, 60),      # зелёная футболка
        "pants": (70, 70, 120),      # синие джинсы
        "shoes": (100, 80, 60),      # коричневые ботинки
        "eyes": (50, 100, 170),      # голубые глаза
    },
    {
        "name": "азиатский мальчик",
        "skin": (240, 200, 150),     # желтоватая кожа
        "hair": (40, 30, 20),        # чёрные волосы
        "shirt": (240, 200, 50),     # жёлтая футболка
        "pants": (60, 60, 70),       # тёмные штаны
        "shoes": (50, 40, 35),       # тёмные ботинки
        "eyes": (40, 30, 20),        # тёмные глаза
    },
]


def draw_face(draw, x, y, variant):
    """
    Рисует лицо на передней грани головы.

    На 64×64 текстуре, передняя грань головы 6×6 начинается
    в UV-координатах, определяемых развёрткой куба:
    - Для куба 6×6×6, передняя грань: UV (6+3, 0+6) = (9, 6)
    Но мы рисуем в пространстве, выделенном для передней грани.

    x, y — верхний левый угол передней грани головы.
    """
    skin = variant["skin"]
    eyes = variant["eyes"]
    hair = variant["hair"]

    # Заливка кожей
    for dx in range(6):
        for dy in range(6):
            draw.point((x + dx, y + dy), fill=skin)

    # Волосы — верхние 2 ряда
    for dx in range(6):
        draw.point((x + dx, y), fill=hair)
        draw.point((x + dx, y + 1), fill=hair)

    # Глаза — 3-й ряд, пиксели 1 и 4
    draw.point((x + 1, y + 2), fill=(255, 255, 255))  # белок
    draw.point((x + 2, y + 2), fill=eyes)               # зрачок
    draw.point((x + 3, y + 2), fill=(255, 255, 255))  # белок
    draw.point((x + 4, y + 2), fill=eyes)               # зрачок

    # Рот — 5-й ряд, пиксели 2-3
    mouth_color = (min(skin[0] - 30, 255), max(skin[1] - 30, 0), max(skin[2] - 20, 0))
    draw.point((x + 2, y + 4), fill=mouth_color)
    draw.point((x + 3, y + 4), fill=mouth_color)


def fill_rect(draw, x, y, w, h, color):
    """Заливает прямоугольник указанным цветом."""
    for dx in range(w):
        for dy in range(h):
            draw.point((x + dx, y + dy), fill=color)


def generate_texture(variant_index, variant):
    """
    Генерирует текстуру 64×64 для одного варианта моба.

    UV-развёртка для наших кубоидов (из ChildEntityModel):

    ГОЛОВА (6×6×6), UV начало (0, 0):
    Развёртка куба:
      - Верх:    (6, 0) 6×6
      - Низ:     (12, 0) 6×6
      - Перед:   (6, 6) 6×6   ← тут лицо
      - Зад:     (18, 6) 6×6
      - Лево:    (0, 6) 6×6
      - Право:   (12, 6) 6×6

    ТЕЛО (6×8×4), UV начало (0, 12):
    Развёртка:
      - Верх:    (4, 12) 6×4
      - Перед:   (4, 16) 6×8   ← основная часть тела
      - Лево:    (0, 16) 4×8
      - Право:   (10, 16) 4×8
      - Зад:     (14, 16) 6×8

    ПРАВАЯ РУКА (3×8×3), UV начало (20, 12):
    - Верх:    (23, 12) 3×3
    - Перед:   (23, 15) 3×8
    - Лево:    (20, 15) 3×8
    - Право:   (26, 15) 3×8
    - Зад:     (29, 15) 3×8

    ЛЕВАЯ РУКА (3×8×3), UV начало (32, 12):
    - Верх:    (35, 12) 3×3
    - Перед:   (35, 15) 3×8
    - Лево:    (32, 15) 3×8
    - Право:   (38, 15) 3×8
    - Зад:     (41, 15) 3×8

    ПРАВАЯ НОГА (3×8×3), UV начало (0, 24):
    - Верх:    (3, 24) 3×3
    - Перед:   (3, 27) 3×8
    - Лево:    (0, 27) 3×8
    - Право:   (6, 27) 3×8
    - Зад:     (9, 27) 3×8

    ЛЕВАЯ НОГА (3×8×3), UV начало (12, 24):
    - Верх:    (15, 24) 3×3
    - Перед:   (15, 27) 3×8
    - Лево:    (12, 27) 3×8
    - Право:   (18, 27) 3×8
    - Зад:     (21, 27) 3×8
    """
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    skin = variant["skin"]
    hair = variant["hair"]
    shirt = variant["shirt"]
    pants = variant["pants"]
    shoes = variant["shoes"]

    # ====== ГОЛОВА ======

    # Верх головы — волосы
    fill_rect(draw, 6, 0, 6, 6, hair)    # top face
    # Низ головы — кожа
    fill_rect(draw, 12, 0, 6, 6, skin)   # bottom face

    # Передняя грань — лицо
    draw_face(draw, 6, 6, variant)

    # Задняя грань — волосы
    fill_rect(draw, 18, 6, 6, 6, hair)

    # Левая грань — кожа с полоской волос
    fill_rect(draw, 0, 6, 6, 6, skin)
    fill_rect(draw, 0, 6, 6, 2, hair)    # верхние 2 ряда — волосы

    # Правая грань — аналогично
    fill_rect(draw, 12, 6, 6, 6, skin)
    fill_rect(draw, 12, 6, 6, 2, hair)

    # ====== ТЕЛО ======

    # Верх тела
    fill_rect(draw, 4, 12, 6, 4, shirt)
    # Передняя грань — футболка/платье
    fill_rect(draw, 4, 16, 6, 8, shirt)
    # Левая грань
    fill_rect(draw, 0, 16, 4, 8, shirt)
    # Правая грань
    fill_rect(draw, 10, 16, 4, 8, shirt)
    # Задняя грань
    fill_rect(draw, 14, 16, 6, 8, shirt)

    # ====== ПРАВАЯ РУКА ======

    # Верх — кожа (плечо)
    fill_rect(draw, 23, 12, 3, 3, skin)
    # Передняя грань — верх кожа, низ кожа (рука коротко в рубашке)
    fill_rect(draw, 23, 15, 3, 2, shirt)   # рукав
    fill_rect(draw, 23, 17, 3, 6, skin)    # кожа
    # Левая грань
    fill_rect(draw, 20, 15, 3, 2, shirt)
    fill_rect(draw, 20, 17, 3, 6, skin)
    # Правая грань
    fill_rect(draw, 26, 15, 3, 2, shirt)
    fill_rect(draw, 26, 17, 3, 6, skin)
    # Задняя грань
    fill_rect(draw, 29, 15, 3, 2, shirt)
    fill_rect(draw, 29, 17, 3, 6, skin)

    # ====== ЛЕВАЯ РУКА ======

    fill_rect(draw, 35, 12, 3, 3, skin)
    fill_rect(draw, 35, 15, 3, 2, shirt)
    fill_rect(draw, 35, 17, 3, 6, skin)
    fill_rect(draw, 32, 15, 3, 2, shirt)
    fill_rect(draw, 32, 17, 3, 6, skin)
    fill_rect(draw, 38, 15, 3, 2, shirt)
    fill_rect(draw, 38, 17, 3, 6, skin)
    fill_rect(draw, 41, 15, 3, 2, shirt)
    fill_rect(draw, 41, 17, 3, 6, skin)

    # ====== ПРАВАЯ НОГА ======

    fill_rect(draw, 3, 24, 3, 3, pants)   # верх
    fill_rect(draw, 3, 27, 3, 6, pants)   # перед — штаны
    fill_rect(draw, 3, 33, 3, 2, shoes)   # перед — ботинки
    fill_rect(draw, 0, 27, 3, 6, pants)
    fill_rect(draw, 0, 33, 3, 2, shoes)
    fill_rect(draw, 6, 27, 3, 6, pants)
    fill_rect(draw, 6, 33, 3, 2, shoes)
    fill_rect(draw, 9, 27, 3, 6, pants)
    fill_rect(draw, 9, 33, 3, 2, shoes)

    # ====== ЛЕВАЯ НОГА ======

    fill_rect(draw, 15, 24, 3, 3, pants)
    fill_rect(draw, 15, 27, 3, 6, pants)
    fill_rect(draw, 15, 33, 3, 2, shoes)
    fill_rect(draw, 12, 27, 3, 6, pants)
    fill_rect(draw, 12, 33, 3, 2, shoes)
    fill_rect(draw, 18, 27, 3, 6, pants)
    fill_rect(draw, 18, 33, 3, 2, shoes)
    fill_rect(draw, 21, 27, 3, 6, pants)
    fill_rect(draw, 21, 33, 3, 2, shoes)

    # ====== Сохранение ======

    os.makedirs(OUTPUT_DIR, exist_ok=True)
    filepath = os.path.join(OUTPUT_DIR, f"child_variant_{variant_index}.png")
    img.save(filepath)
    print(f"[OK] Сгенерирована текстура: {filepath} ({variant['name']})")


def main():
    print("=== Генерация текстур мобов-детей ===\n")
    for i, variant in enumerate(VARIANTS):
        generate_texture(i, variant)
    print(f"\nГотово! Сгенерировано {len(VARIANTS)} текстур в {OUTPUT_DIR}/")


if __name__ == "__main__":
    main()
