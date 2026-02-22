package com.fedya.epstein.entity.client;

import net.minecraft.client.render.entity.state.LivingEntityRenderState;

/**
 * Состояние рендеринга для EpsteinEntity.
 *
 * Паттерн «Render State» разделяет серверную логику и клиентский рендеринг:
 * - Сервер хранит данные в EpsteinEntity
 * - Клиент копирует нужные данные сюда в updateRenderState()
 * - Рендерер работает только с этим объектом
 *
 * Для Эпштейна нет вариантов текстур — всегда один скин,
 * поэтому никаких дополнительных полей не нужно.
 */
public class EpsteinEntityRenderState extends LivingEntityRenderState {
    // У Эпштейна нет вариантов внешности — поля не нужны.
    // LivingEntityRenderState уже содержит limbSwingAnimationProgress,
    // limbSwingAmplitude, relativeHeadYaw, pitch и другие стандартные поля.
}
