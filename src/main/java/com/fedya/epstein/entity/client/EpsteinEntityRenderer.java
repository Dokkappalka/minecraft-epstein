package com.fedya.epstein.entity.client;

import com.fedya.epstein.EpsteinMod;
import com.fedya.epstein.entity.EpsteinEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.util.Identifier;

/**
 * Рендерер для EpsteinEntity — отвечает за отрисовку босса в мире.
 *
 * Наследует MobEntityRenderer<T, S, M>:
 * - T = EpsteinEntity             — тип сущности (серверная логика)
 * - S = EpsteinEntityRenderState  — состояние рендеринга (клиентские данные)
 * - M = EpsteinEntityModel        — модель (геометрия + анимация)
 *
 * Текстура: textures/entity/epstein/epstein.png — скин 64×64 пикселя.
 * UV-маппинг модели совпадает с форматом скина игрока,
 * поэтому стандартный скин будет отображён корректно.
 */
public class EpsteinEntityRenderer
        extends MobEntityRenderer<EpsteinEntity, EpsteinEntityRenderState, EpsteinEntityModel> {

    // ==========================================
    //  Текстура
    // ==========================================

    /**
     * Путь к текстуре босса.
     *
     * Identifier.of(MOD_ID, path) создаёт путь:
     * assets/epstein-mod/textures/entity/epstein/epstein.png
     *
     * Файл уже лежит в ресурсах (скин был добавлен пользователем).
     *
     * TODO: Если хочешь сменить скин — просто замени epstein.png.
     *       Формат: 64×64, стандартная UV-развёртка скина игрока.
     */
    private static final Identifier TEXTURE =
            Identifier.of(EpsteinMod.MOD_ID, "textures/entity/epstein/epstein.png");

    // ==========================================
    //  Конструктор
    // ==========================================

    /**
     * @param context Контекст рендерера (модели, шрифты и т.д.)
     *
     * super() принимает:
     * - context     — фабричный контекст
     * - new EpsteinEntityModel(...) — экземпляр модели из зарегистрированного MODEL_LAYER
     * - 0.5f        — размер тени (как у игрока)
     */
    public EpsteinEntityRenderer(EntityRendererFactory.Context context) {
        super(context,
              new EpsteinEntityModel(context.getPart(EpsteinEntityModel.MODEL_LAYER)),
              0.5f);
    }

    // ==========================================
    //  Выбор текстуры
    // ==========================================

    /**
     * Возвращает текстуру для отрисовки.
     *
     * В 1.21.x getTexture() принимает RenderState (не Entity!).
     * У Эпштейна только одна текстура — всегда возвращаем TEXTURE.
     */
    @Override
    public Identifier getTexture(EpsteinEntityRenderState state) {
        return TEXTURE;
    }

    // ==========================================
    //  RenderState — создание и обновление
    // ==========================================

    /**
     * Создаёт новый экземпляр RenderState.
     * Вызывается один раз для каждого рендерера.
     */
    @Override
    public EpsteinEntityRenderState createRenderState() {
        return new EpsteinEntityRenderState();
    }

    /**
     * Копирует данные из Entity в RenderState перед каждым кадром.
     *
     * У Эпштейна нет дополнительных полей — всё нужное (позиция,
     * анимация ходьбы, поворот головы) уже копирует родительский super().
     */
    @Override
    public void updateRenderState(EpsteinEntity entity, EpsteinEntityRenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        // Дополнительные поля не нужны — скин всегда один и тот же.
    }
}
