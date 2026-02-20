"""
Генератор текстур пиццы для Minecraft (16x16 PNG).
Не требует Pillow — использует только стандартные модули Python (struct, zlib).

Генерирует 5 текстур:
1. pizza_top.png    — вид сверху (сыр, пепперони, соус)
2. pizza_side.png   — бок пиццы (корочка)
3. pizza_bottom.png — низ пиццы (тесто)
4. pizza_inner.png  — срез пиццы (сыр, соус, тесто слоями)
5. pizza_slice.png  — предмет кусочка пиццы (item texture)
"""

import struct
import zlib
import os
import math

BLOCK_TEX_DIR = "src/main/resources/assets/epstein-mod/textures/block"
ITEM_TEX_DIR  = "src/main/resources/assets/epstein-mod/textures/item"

# Цвета (R, G, B, A)
TRANSPARENT = (0, 0, 0, 0)
CHEESE_YELLOW  = (230, 190, 60, 255)
CHEESE_DARK    = (210, 170, 40, 255)
SAUCE_RED      = (180, 40, 30, 255)
SAUCE_DARK     = (150, 30, 20, 255)
PEPPERONI      = (160, 35, 25, 255)
PEPPERONI_DARK = (130, 25, 15, 255)
CRUST_LIGHT    = (200, 160, 90, 255)
CRUST_MEDIUM   = (180, 140, 70, 255)
CRUST_DARK     = (160, 120, 55, 255)
DOUGH_LIGHT    = (220, 190, 140, 255)
DOUGH_MEDIUM   = (200, 170, 120, 255)
DOUGH_DARK     = (180, 150, 100, 255)


def write_png(filepath, pixels):
    """Записывает 16x16 RGBA пиксели в PNG файл (минимальный PNG)."""
    width = height = 16

    # Сырые данные строк (filter byte + RGBA данные)
    raw_data = b""
    for y in range(height):
        raw_data += b"\x00"  # filter: None
        for x in range(width):
            r, g, b, a = pixels[y][x]
            raw_data += struct.pack("BBBB", r, g, b, a)

    # PNG сигнатура
    signature = b"\x89PNG\r\n\x1a\n"

    # IHDR chunk
    ihdr_data = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    ihdr = make_chunk(b"IHDR", ihdr_data)

    # IDAT chunk (сжатые данные)
    compressed = zlib.compress(raw_data)
    idat = make_chunk(b"IDAT", compressed)

    # IEND chunk
    iend = make_chunk(b"IEND", b"")

    os.makedirs(os.path.dirname(filepath), exist_ok=True)
    with open(filepath, "wb") as f:
        f.write(signature + ihdr + idat + iend)


def make_chunk(chunk_type, data):
    """Создаёт PNG chunk: length + type + data + CRC."""
    chunk = chunk_type + data
    return struct.pack(">I", len(data)) + chunk + struct.pack(">I", zlib.crc32(chunk) & 0xFFFFFFFF)


def make_grid(color=TRANSPARENT):
    """Создаёт пустую 16x16 сетку."""
    return [[color for _ in range(16)] for _ in range(16)]


def is_in_circle(x, z, cx=7.5, cz=7.5, r=6.5):
    """Проверяет, внутри ли круга."""
    return (x - cx) ** 2 + (z - cz) ** 2 <= r * r


def generate_pizza_top():
    """Вид сверху: круглая пицца с сыром, соусом и пепперони."""
    px = make_grid()

    # Рисуем круглую пиццу
    for y in range(16):
        for x in range(16):
            if is_in_circle(x, y):
                # Корочка по краю (расстояние от центра > 5.5)
                dist = math.sqrt((x - 7.5) ** 2 + (y - 7.5) ** 2)
                if dist > 5.5:
                    px[y][x] = CRUST_LIGHT if (x + y) % 3 != 0 else CRUST_MEDIUM
                else:
                    # Сыр с небольшими вариациями
                    px[y][x] = CHEESE_YELLOW if (x + y) % 4 != 0 else CHEESE_DARK

    # Пепперони (маленькие красные кружки)
    pepperoni_positions = [(4, 4), (9, 3), (6, 7), (10, 8), (4, 10), (8, 11), (7, 5)]
    for px_x, px_y in pepperoni_positions:
        if 0 <= px_x < 16 and 0 <= px_y < 16 and is_in_circle(px_x, px_y):
            px[px_y][px_x] = PEPPERONI
            # Добавляем тёмный край пепперони
            for dx, dy in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
                nx, ny = px_x + dx, px_y + dy
                if 0 <= nx < 16 and 0 <= ny < 16 and is_in_circle(nx, ny):
                    dist = math.sqrt((nx - 7.5) ** 2 + (ny - 7.5) ** 2)
                    if dist <= 5.5:  # Не перезаписываем корку
                        px[ny][nx] = PEPPERONI_DARK

    # Немного соуса видно между сыром
    sauce_positions = [(3, 6), (5, 9), (9, 5), (11, 7), (6, 3)]
    for sx, sy in sauce_positions:
        if 0 <= sx < 16 and 0 <= sy < 16 and is_in_circle(sx, sy):
            dist = math.sqrt((sx - 7.5) ** 2 + (sy - 7.5) ** 2)
            if dist <= 5.5:
                px[sy][sx] = SAUCE_RED

    return px


def generate_pizza_side():
    """Бок пиццы: слои корочки."""
    px = make_grid(CRUST_MEDIUM)
    for y in range(16):
        for x in range(16):
            if y < 4:
                px[y][x] = CRUST_MEDIUM
            elif y < 8:
                px[y][x] = CRUST_LIGHT
            elif y < 12:
                px[y][x] = CRUST_MEDIUM
            else:
                px[y][x] = CRUST_DARK
            # Добавляем текстурности
            if (x + y) % 5 == 0:
                px[y][x] = CRUST_DARK if y < 8 else CRUST_LIGHT
    return px


def generate_pizza_bottom():
    """Низ пиццы: запечённое тесто."""
    px = make_grid()
    for y in range(16):
        for x in range(16):
            if (x + y) % 3 == 0:
                px[y][x] = DOUGH_DARK
            elif (x * y) % 5 == 0:
                px[y][x] = DOUGH_LIGHT
            else:
                px[y][x] = DOUGH_MEDIUM
    return px


def generate_pizza_slice_item():
    """Предмет-кусочек: треугольный кусок пиццы."""
    px = make_grid()

    # Треугольник: вершина вверху по центру, основание внизу
    # Рисуем от строки 2 до строки 14
    for y in range(2, 15):
        # Ширина растёт сверху вниз
        progress = (y - 2) / 12.0  # 0.0 сверху, 1.0 снизу
        half_width = progress * 6  # от 0 до 6 пикселей по каждую сторону
        cx = 7.5  # центр

        for x in range(16):
            if abs(x - cx) <= half_width:
                if y >= 12:
                    # Корочка (нижняя часть)
                    px[y][x] = CRUST_LIGHT if (x + y) % 2 == 0 else CRUST_MEDIUM
                elif y <= 4:
                    # Кончик — больше соуса
                    px[y][x] = SAUCE_RED if (x + y) % 2 == 0 else CHEESE_YELLOW
                else:
                    # Сыр с пепперони
                    if (x == 7 and y == 7) or (x == 6 and y == 9) or (x == 9 and y == 8):
                        px[y][x] = PEPPERONI
                    elif (x + y) % 4 == 0:
                        px[y][x] = CHEESE_DARK
                    else:
                        px[y][x] = CHEESE_YELLOW

    return px


if __name__ == "__main__":
    textures = [
        (os.path.join(BLOCK_TEX_DIR, "pizza_top.png"),    generate_pizza_top()),
        (os.path.join(BLOCK_TEX_DIR, "pizza_side.png"),   generate_pizza_side()),
        (os.path.join(BLOCK_TEX_DIR, "pizza_bottom.png"), generate_pizza_bottom()),
        (os.path.join(ITEM_TEX_DIR,  "pizza_slice.png"),  generate_pizza_slice_item()),
    ]

    for filepath, pixels in textures:
        write_png(filepath, pixels)
        print(f"  Generated: {filepath}")

    print("Done!")
