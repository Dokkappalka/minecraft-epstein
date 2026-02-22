package com.fedya.epstein.entity.client;

import net.minecraft.client.render.entity.state.LivingEntityRenderState;

/**
 * Состояние рендеринга для ChildEntity.
 *
 * В Minecraft 1.21.x рендеринг сущностей использует паттерн "Render State":
 * - Сервер хранит данные сущности (Entity)
 * - Клиент копирует нужные данные в RenderState
 * - Рендерер работает только с RenderState (не трогает Entity напрямую)
 *
 * Это разделяет логику сервера и клиента.
 *
 * Мы добавляем поле variant, чтобы рендерер знал, какую текстуру показывать.
 * Поле limbAngle и limbDistance уже есть в LivingEntityRenderState
 * (limbSwingAnimationProgress, limbSwingAmplitude).
 */
public class ChildEntityRenderState extends LivingEntityRenderState {

    /**
     * Вариант внешности моба (0-3).
     * Копируется из ChildEntity.getVariant() в updateRenderState().
     *
     * Используется в ChildEntityRenderer.getTexture() для выбора текстуры.
     */
    public int variant = 0;
}
