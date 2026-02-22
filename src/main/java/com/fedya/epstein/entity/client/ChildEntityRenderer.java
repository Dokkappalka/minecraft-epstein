package com.fedya.epstein.entity.client;

import com.fedya.epstein.EpsteinMod;
import com.fedya.epstein.entity.ChildEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.util.Identifier;

/**
 * Рендерер для ChildEntity — отвечает за отрисовку моба в мире.
 *
 * Наследует MobEntityRenderer<T, S, M>:
 * - T = ChildEntity          — тип сущности (серверная логика)
 * - S = ChildEntityRenderState — состояние рендеринга (данные для клиента)
 * - M = ChildEntityModel      — модель (геометрия + анимация)
 *
 * Основная задача рендерера:
 * 1. Создать RenderState и заполнить его данными из Entity
 * 2. Выбрать правильную текстуру (по варианту)
 * 3. Передать модель на отрисовку
 *
 * Текстуры:
 * Каждый вариант моба имеет свою текстуру в формате PNG (64×64).
 * Путь: assets/epstein-mod/textures/entity/child/child_variant_N.png
 *
 * TODO: Для замены текстур — просто замени PNG-файлы.
 *       Формат: 64×64, UV-маппинг совпадает с ChildEntityModel.
 */
public class ChildEntityRenderer
        extends MobEntityRenderer<ChildEntity, ChildEntityRenderState, ChildEntityModel> {

    // ==========================================
    //  Текстуры вариантов
    // ==========================================

    /**
     * Массив текстур для каждого варианта.
     *
     * Identifier.of(MOD_ID, path) создаёт путь вида:
     * assets/epstein-mod/textures/entity/child/child_variant_0.png
     *
     * Minecraft автоматически ищет файлы по этому пути.
     *
     * Варианты:
     * 0 — мальчик-афроамериканец
     * 1 — девочка
     * 2 — белый мальчик
     * 3 — азиатский мальчик
     *
     * TODO: Добавь больше текстур, увеличив массив и VARIANT_COUNT в ChildEntity.
     */
    private static final Identifier[] TEXTURES = new Identifier[]{
            Identifier.of(EpsteinMod.MOD_ID, "textures/entity/child/child_variant_0.png"),
            Identifier.of(EpsteinMod.MOD_ID, "textures/entity/child/child_variant_1.png"),
            Identifier.of(EpsteinMod.MOD_ID, "textures/entity/child/child_variant_2.png"),
            Identifier.of(EpsteinMod.MOD_ID, "textures/entity/child/child_variant_3.png"),
    };

    // ==========================================
    //  Конструктор
    // ==========================================

    /**
     * @param context Контекст рендерера (модели, текстуры, и т.д.)
     *
     * super() принимает:
     * - context — фабричный контекст
     * - new ChildEntityModel(...) — экземпляр модели,
     *   получаем ModelPart из зарегистрированного MODEL_LAYER
     * - 0.4f — размер тени (в блоках). Меньше = маленькая тень.
     *   Игрок = 0.5f, курица = 0.3f.
     *
     * TODO: Чтобы изменить размер тени моба, меняй последний параметр.
     */
    public ChildEntityRenderer(EntityRendererFactory.Context context) {
        super(context, new ChildEntityModel(context.getPart(ChildEntityModel.MODEL_LAYER)), 0.4f);
    }

    // ==========================================
    //  Выбор текстуры
    // ==========================================

    /**
     * Возвращает текстуру для отрисовки, основываясь на RenderState.
     *
     * В 1.21.x getTexture() получает RenderState (не Entity!).
     * Мы читаем variant из ChildEntityRenderState и выбираем текстуру.
     *
     * Если вариант вне диапазона — используем текстуру 0 (защита от крашей).
     */
    @Override
    public Identifier getTexture(ChildEntityRenderState state) {
        int variant = state.variant;
        // Защита от выхода за границы массива
        if (variant < 0 || variant >= TEXTURES.length) {
            variant = 0;
        }
        return TEXTURES[variant];
    }

    // ==========================================
    //  Создание и обновление RenderState
    // ==========================================

    /**
     * Создаёт новый экземпляр RenderState.
     * Вызывается один раз для каждого рендерера.
     */
    @Override
    public ChildEntityRenderState createRenderState() {
        return new ChildEntityRenderState();
    }

    /**
     * Копирует данные из Entity в RenderState.
     *
     * Вызывается каждый кадр перед отрисовкой.
     * Здесь мы копируем вариант из ChildEntity в ChildEntityRenderState.
     *
     * ВАЖНО: сначала вызываем super.updateRenderState() —
     * он копирует стандартные данные (позиция, анимация ходьбы и т.д.).
     */
    @Override
    public void updateRenderState(ChildEntity entity, ChildEntityRenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        // Копируем вариант для выбора текстуры
        state.variant = entity.getVariant();
    }
}
