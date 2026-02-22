package com.fedya.epstein.entity.client;

import com.fedya.epstein.EpsteinMod;
import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/**
 * Модель Эпштейна — стандартная модель игрока (slim=false, 64×64).
 *
 * Пропорции совпадают с ванильным игроком:
 * - Голова: 8×8×8
 * - Тело:   8×12×4
 * - Руки:   4×12×4 (каждая)
 * - Ноги:   4×12×4 (каждая)
 *
 * UV-маппинг точно соответствует формату скина игрока (64×64),
 * поэтому любой стандартный скин будет корректно отображён.
 *
 * Система координат модели:
 * - Y=24 — уровень «пола» (подошвы)
 * - Y=0  — примерно уровень плеч
 * - Всё, что выше 0 — голова
 * Это стандарт Minecraft; pivot-точки указываются в этой системе.
 *
 * ModelTransform.origin(x, y, z) — создаёт трансформ только со смещением
 * (pitch/yaw/roll = 0). Это стандартный способ в MC 1.21.x.
 */
public class EpsteinEntityModel extends EntityModel<EpsteinEntityRenderState> {

    // ==========================================
    //  Идентификатор слоя модели
    // ==========================================

    /**
     * MODEL_LAYER — уникальный ключ для регистрации в EntityModelLayerRegistry.
     * «main» — основной (и единственный) слой модели.
     */
    public static final EntityModelLayer MODEL_LAYER =
            new EntityModelLayer(Identifier.of(EpsteinMod.MOD_ID, "epstein_entity"), "main");

    // ==========================================
    //  Части модели (ссылки на ModelPart)
    // ==========================================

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
     * @param root Корневой ModelPart, полученный из зарегистрированного MODEL_LAYER.
     *             getChild(name) возвращает дочернюю часть по имени —
     *             имена должны совпадать с теми, что в getTexturedModelData().
     */
    public EpsteinEntityModel(ModelPart root) {
        super(root);
        this.head     = root.getChild("head");
        this.body     = root.getChild("body");
        this.rightArm = root.getChild("right_arm");
        this.leftArm  = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg  = root.getChild("left_leg");
    }

    // ==========================================
    //  Описание геометрии модели
    // ==========================================

    /**
     * Создаёт TexturedModelData — описание геометрии и UV-развёртки.
     * Вызывается ОДИН РАЗ при регистрации; результат кешируется.
     *
     * UV-координаты точно соответствуют стандартному скину игрока (64×64 px):
     *
     * Разметка текстуры игрока:
     * - Голова (front):    uv(8, 8)    в UV-группе (0,0)
     * - Тело (front):      uv(20, 20)  в UV-группе (16,16)
     * - Правая рука:       uv(44, 20)  в UV-группе (40,16)
     * - Левая рука:        uv(36, 52)  в UV-группе (32,48)
     * - Правая нога:       uv(4, 20)   в UV-группе (0,16)
     * - Левая нога:        uv(20, 52)  в UV-группе (16,48)
     *
     * uv(u, v) задаёт начальную позицию UV-прямоугольника.
     * Minecraft обходит грани кубоида в порядке: low, up, north, south, west, east.
     */
    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        // ====== ГОЛОВА ======
        // UV: (0, 0) — стандартная позиция головы на скине игрока
        // Cuboid: (-4, -8, -4, 8, 8, 8) — куб 8×8×8 над pivot-точкой
        // origin: (0, 0, 0) — верхняя точка позвоночника (Y=0 модели = уровень плеч)
        root.addChild("head",
                ModelPartBuilder.create()
                        .uv(0, 0)
                        .cuboid(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f),
                ModelTransform.origin(0.0f, 0.0f, 0.0f));

        // ====== ТЕЛО ======
        // UV: (16, 16) — стандартная позиция тела на скине игрока
        // Cuboid: (-4, 0, -2, 8, 12, 4) — прямоугольник 8×12×4 вниз от плеч
        // origin: (0, 0, 0) — та же базовая точка, что и голова
        root.addChild("body",
                ModelPartBuilder.create()
                        .uv(16, 16)
                        .cuboid(-4.0f, 0.0f, -2.0f, 8.0f, 12.0f, 4.0f),
                ModelTransform.origin(0.0f, 0.0f, 0.0f));

        // ====== ПРАВАЯ РУКА ======
        // UV: (40, 16) — правая рука на скине игрока
        // Cuboid: (-3, -2, -2, 4, 12, 4) — рука 4×12×4 вниз от плеча
        // origin: (-5, 2, 0) — левее центра тела, чуть ниже плеча
        root.addChild("right_arm",
                ModelPartBuilder.create()
                        .uv(40, 16)
                        .cuboid(-3.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f),
                ModelTransform.origin(-5.0f, 2.0f, 0.0f));

        // ====== ЛЕВАЯ РУКА ======
        // UV: (32, 48) — левая рука на скине игрока
        // Cuboid: (-1, -2, -2, 4, 12, 4) — рука 4×12×4 вниз от плеча
        // origin: (5, 2, 0) — правее центра тела, симметрично правой руке
        root.addChild("left_arm",
                ModelPartBuilder.create()
                        .uv(32, 48)
                        .cuboid(-1.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f),
                ModelTransform.origin(5.0f, 2.0f, 0.0f));

        // ====== ПРАВАЯ НОГА ======
        // UV: (0, 16) — правая нога на скине игрока
        // Cuboid: (-2, 0, -2, 4, 12, 4) — нога 4×12×4 вниз от бедра
        // origin: (-1.9, 12, 0) — чуть правее центра, крепится к низу тела
        //   Y=12 — нижний край тела (body от 0 до 12)
        root.addChild("right_leg",
                ModelPartBuilder.create()
                        .uv(0, 16)
                        .cuboid(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f),
                ModelTransform.origin(-1.9f, 12.0f, 0.0f));

        // ====== ЛЕВАЯ НОГА ======
        // UV: (16, 48) — левая нога на скине игрока
        // Cuboid: (-2, 0, -2, 4, 12, 4) — нога 4×12×4 вниз от бедра
        // origin: (1.9, 12, 0) — симметрично правой ноге
        root.addChild("left_leg",
                ModelPartBuilder.create()
                        .uv(16, 48)
                        .cuboid(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f),
                ModelTransform.origin(1.9f, 12.0f, 0.0f));

        // Текстура 64×64 — стандартный формат скина игрока.
        // Все UV-координаты рассчитаны под эту сетку.
        return TexturedModelData.of(modelData, 64, 64);
    }

    // ==========================================
    //  Анимация ходьбы
    // ==========================================

    /**
     * Устанавливает углы поворота частей тела на каждый кадр.
     *
     * Вызывается перед отрисовкой.
     * super.setAngles() обнуляет все углы (иначе они накапливаются между кадрами).
     *
     * Руки и ноги качаются в противофазе:
     * - Правая рука вперёд → Левая нога вперёд (и наоборот)
     * Это стандартная анимация ходьбы гуманоида.
     */
    @Override
    public void setAngles(EpsteinEntityRenderState state) {
        super.setAngles(state);

        // Поворот головы вслед за взглядом.
        // relativeHeadYaw — горизонт (лево/право), pitch — вертикаль (вверх/вниз).
        // Конвертируем из градусов в радианы (* π/180).
        this.head.yaw   = state.relativeHeadYaw * ((float) Math.PI / 180.0f);
        this.head.pitch = state.pitch           * ((float) Math.PI / 180.0f);

        // Анимация ходьбы: cos(фаза * 0.6662) — стандартный цикл ходьбы Minecraft.
        // limbSwingAnimationProgress — фаза animation (0..2π)
        // limbSwingAmplitude — амплитуда (0 при стоянии, >0 при ходьбе/беге)
        float swing  = state.limbSwingAnimationProgress;
        float amount = state.limbSwingAmplitude;

        // * 0.5f в конце — уменьшаем амплитуду рук (по умолчанию слишком размашисто)
        this.rightArm.pitch = MathHelper.cos(swing * 0.6662f)                    * 2.0f * amount * 0.5f;
        this.leftArm.pitch  = MathHelper.cos(swing * 0.6662f + (float) Math.PI)  * 2.0f * amount * 0.5f;

        // Ноги — в противофазе с руками (правая нога + левая рука вперёд)
        this.rightLeg.pitch = MathHelper.cos(swing * 0.6662f + (float) Math.PI)  * 1.4f * amount;
        this.leftLeg.pitch  = MathHelper.cos(swing * 0.6662f)                    * 1.4f * amount;
    }
}
