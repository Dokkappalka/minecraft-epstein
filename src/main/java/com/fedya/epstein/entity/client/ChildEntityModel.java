package com.fedya.epstein.entity.client;

import com.fedya.epstein.EpsteinMod;
import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/**
 * Модель моба-ребёнка — упрощённый гуманоид.
 *
 * Модель состоит из 6 частей: голова, тело, 2 руки, 2 ноги.
 * Размеры уменьшены по сравнению с игроком (ребёнок!).
 *
 * Система моделей в Minecraft:
 * - ModelData → дерево ModelPartData (описание частей)
 * - ModelPart → реальные части модели, которые рендерятся
 * - ModelPartBuilder — удобный конструктор для создания кубоидов
 * - ModelTransform.pivot() — точка поворота (вращения) части
 *
 * Координаты: Y идёт ВВЕРХ, но pivot указывается относительно центра модели.
 * Minecraft использует систему координат, где Y=24 — это "пол" модели.
 *
 * TODO: Для изменения внешнего вида модели:
 *       1. Меняй размеры кубоидов в getTexturedModelData()
 *       2. Меняй pivot-точки для изменения позиционирования
 *       3. Для полностью кастомной модели используй Blockbench
 *          и экспортируй в формате "Fabric 1.17+"
 *
 * EntityModel<ChildEntityRenderState> — модель получает данные
 * через RenderState, а не напрямую из Entity.
 */
public class ChildEntityModel extends EntityModel<ChildEntityRenderState> {

    // ==========================================
    //  Константы
    // ==========================================

    /**
     * ModelLayer — уникальный идентификатор слоя модели.
     * Используется при регистрации в EntityModelLayerRegistry.
     * "main" — основной (и единственный) слой модели.
     */
    public static final EntityModelLayer MODEL_LAYER =
            new EntityModelLayer(Identifier.of(EpsteinMod.MOD_ID, "child_entity"), "main");

    // ==========================================
    //  Части модели (ссылки на ModelPart)
    // ==========================================

    /**
     * Каждая часть тела — это ModelPart, который можно:
     * - Поворачивать (pitch, yaw, roll)
     * - Перемещать
     * - Скрывать (visible = false)
     *
     * Они парсятся из дерева ModelPart по имени.
     */
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    // ==========================================
    //  Конструктор
    // ==========================================

    /**
     * @param root Корневой ModelPart, полученный из TexturedModelData.
     *
     * getChild(name) находит дочернюю часть по имени.
     * Имена должны совпадать с теми, что указаны в getTexturedModelData().
     */
    public ChildEntityModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    // ==========================================
    //  Описание геометрии модели
    // ==========================================

    /**
     * Создаёт описание модели — вызывается ОДИН раз при регистрации.
     *
     * TexturedModelData = геометрия + размер текстуры.
     *
     * Каждая часть тела описывается:
     * - ModelPartBuilder.create() — начинаем добавлять кубоиды
     * - .uv(u, v) — координаты текстуры на UV-развёртке (для mapping)
     * - .cuboid(x, y, z, w, h, d) — кубоид относительно pivot-точки
     * - ModelTransform.pivot(px, py, pz) — точка поворота
     *
     * Размеры в пикселях модели (1 блок = 16 пикселей).
     *
     * Для ребёнка все части немного меньше, чем у стандартного игрока:
     * - Голова: 6×6×6 (игрок: 8×8×8)
     * - Тело: 6×8×4 (игрок: 8×12×4)
     * - Руки: 3×8×3 (игрок: 4×12×4)
     * - Ноги: 3×8×3 (игрок: 4×12×4)
     *
     * TODO: Если хочешь изменить пропорции моба:
     *       - Меняй размеры в .cuboid(x, y, z, sizeX, sizeY, sizeZ)
     *       - Меняй pivot для корректного крепления частей
     *       - Не забудь обновить UV-координаты, если меняешь размеры!
     *         (UV зависит от размеров кубоида)
     */
    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        // ====== ГОЛОВА ======
        // Pivot: (0, 8, 0) — крепится к верху тела
        // Cuboid: (-3, -6, -3, 6, 6, 6) — куб 6×6×6, смещён вверх от pivot
        //   → занимает Y=2..8 (верхушка модели)
        // UV: (0, 0) — верхний левый угол текстуры
        //
        // Система координат модели: Y=24 это "пол" (уровень земли).
        // Модель ребёнка занимает Y=2..24, итого 22 пикселя ≈ 1.375 блока.
        root.addChild("head",
                ModelPartBuilder.create()
                        .uv(0, 0)
                        .cuboid(-3.0f, -6.0f, -3.0f, 6.0f, 6.0f, 6.0f),
                ModelTransform.origin(0.0f, 8.0f, 0.0f));

        // ====== ТЕЛО ======
        // Pivot: (0, 8, 0) — крепится к той же точке, что и голова
        // Cuboid: (-3, 0, -2, 6, 8, 4) — прямоугольник ниже pivot
        //   → занимает Y=8..16
        // UV: (0, 12)
        root.addChild("body",
                ModelPartBuilder.create()
                        .uv(0, 12)
                        .cuboid(-3.0f, 0.0f, -2.0f, 6.0f, 8.0f, 4.0f),
                ModelTransform.origin(0.0f, 8.0f, 0.0f));

        // ====== ПРАВАЯ РУКА ======
        // Pivot: (-4, 8, 0) — крепится сбоку от тела на уровне плеч
        // Cuboid: (-1, 0, -1.5, 3, 8, 3) — «палочка» вниз от плеча
        //   → занимает Y=8..16
        // UV: (20, 12)
        root.addChild("right_arm",
                ModelPartBuilder.create()
                        .uv(20, 12)
                        .cuboid(-1.0f, 0.0f, -1.5f, 3.0f, 8.0f, 3.0f),
                ModelTransform.origin(-4.0f, 8.0f, 0.0f));

        // ====== ЛЕВАЯ РУКА ======
        // Pivot: (4, 8, 0) — симметрично правой
        //   → занимает Y=8..16
        // UV: (32, 12)
        root.addChild("left_arm",
                ModelPartBuilder.create()
                        .uv(32, 12)
                        .cuboid(-2.0f, 0.0f, -1.5f, 3.0f, 8.0f, 3.0f),
                ModelTransform.origin(4.0f, 8.0f, 0.0f));

        // ====== ПРАВАЯ НОГА ======
        // Pivot: (-1.5, 16, 0) — крепится к низу тела
        // Cuboid: (-1.5, 0, -1.5, 3, 8, 3)
        //   → занимает Y=16..24 (стопы касаются пола Y=24!)
        // UV: (0, 24)
        root.addChild("right_leg",
                ModelPartBuilder.create()
                        .uv(0, 24)
                        .cuboid(-1.5f, 0.0f, -1.5f, 3.0f, 8.0f, 3.0f),
                ModelTransform.origin(-1.5f, 16.0f, 0.0f));

        // ====== ЛЕВАЯ НОГА ======
        // Pivot: (1.5, 16, 0) — симметрично правой
        //   → занимает Y=16..24 (стопы касаются пола!)
        // UV: (12, 24)
        root.addChild("left_leg",
                ModelPartBuilder.create()
                        .uv(12, 24)
                        .cuboid(-1.5f, 0.0f, -1.5f, 3.0f, 8.0f, 3.0f),
                ModelTransform.origin(1.5f, 16.0f, 0.0f));

        // Текстура 64×64 пикселей — стандартный размер для мобов Minecraft.
        // Все UV-координаты выше рассчитаны под эту сетку.
        return TexturedModelData.of(modelData, 64, 64);
    }

    // ==========================================
    //  Анимация
    // ==========================================

    /**
     * Устанавливает углы поворота частей тела на основе состояния рендеринга.
     *
     * Вызывается каждый кадр перед отрисовкой.
     *
     * RenderState содержит:
     * - limbSwingAnimationProgress — фаза анимации ходьбы (0.0 - 2π)
     * - limbSwingAmplitude — амплитуда качания (0.0 при стоянии, >0 при ходьбе)
     *
     * MathHelper.cos() создаёт плавное покачивание рук и ног при ходьбе.
     * Руки и ноги качаются в противофазе (левая рука + правая нога вперёд).
     */
    @Override
    public void setAngles(ChildEntityRenderState state) {
        // Сброс всех углов к 0 (важно, иначе углы накапливаются)
        super.setAngles(state);

        // Поворот головы вслед за взглядом
        // relativeHeadYaw — горизонтальный поворот головы (лево/право)
        // pitch — вертикальный наклон (вверх/вниз)
        // Конвертируем из градусов в радианы (* π/180)
        this.head.yaw = state.relativeHeadYaw * ((float) Math.PI / 180.0f);
        this.head.pitch = state.pitch * ((float) Math.PI / 180.0f);

        // Анимация ходьбы — качание рук и ног
        float limbSwing = state.limbSwingAnimationProgress;
        float limbSwingAmount = state.limbSwingAmplitude;

        // cos(фаза * 0.6662) — создаёт плавный цикл ходьбы
        // * 1.4 — амплитуда качания
        // * limbSwingAmount — 0 при стоянии, больше при ходьбе/беге
        // Правая рука качается в одну сторону, левая — в другую (+ и -)
        this.rightArm.pitch = MathHelper.cos(limbSwing * 0.6662f) * 1.4f * limbSwingAmount;
        this.leftArm.pitch = MathHelper.cos(limbSwing * 0.6662f + (float) Math.PI) * 1.4f * limbSwingAmount;

        // Ноги — в противофазе с руками (правая нога + левая рука вперёд)
        this.rightLeg.pitch = MathHelper.cos(limbSwing * 0.6662f + (float) Math.PI) * 1.4f * limbSwingAmount;
        this.leftLeg.pitch = MathHelper.cos(limbSwing * 0.6662f) * 1.4f * limbSwingAmount;
    }
}
