package com.fedya.epstein;

import com.fedya.epstein.entity.ModEntities;
import com.fedya.epstein.entity.client.ChildEntityModel;
import com.fedya.epstein.entity.client.ChildEntityRenderer;
import com.fedya.epstein.entity.client.EpsteinEntityModel;
import com.fedya.epstein.entity.client.EpsteinEntityRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/**
 * Клиентский entrypoint мода.
 *
 * ClientModInitializer вызывается ТОЛЬКО на клиенте (не на сервере).
 * Здесь регистрируется всё, что связано с рендерингом:
 * - Рендереры сущностей (EntityRendererRegistry)
 * - Слои моделей (EntityModelLayerRegistry)
 * - Текстуры, шейдеры и т.д.
 *
 * Регистрируется в fabric.mod.json → "entrypoints" → "client".
 *
 * ВАЖНО: Не регистрируй серверную логику здесь!
 * Серверный код (регистрация сущностей, атрибутов) — в EpsteinMod.
 */
public class EpsteinModClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        EpsteinMod.LOGGER.info("Initializing client for {} ...", EpsteinMod.MOD_ID);

        // ==========================================
        //  Регистрация слоёв моделей
        // ==========================================

        /**
         * EntityModelLayerRegistry.registerModelLayer() регистрирует
         * "рецепт" создания модели (TexturedModelData).
         *
         * Аргументы:
         * - MODEL_LAYER — уникальный ключ слоя (ID модели)
         * - ChildEntityModel::getTexturedModelData — лямбда/ссылка на метод,
         *   который возвращает TexturedModelData (геометрия + текстура)
         *
         * После регистрации: context.getPart(MODEL_LAYER) в рендерере
         * вернёт уже готовый ModelPart.
         */
        EntityModelLayerRegistry.registerModelLayer(
                ChildEntityModel.MODEL_LAYER,
                ChildEntityModel::getTexturedModelData
        );

        // Регистрируем слой модели босса Эпштейна.
        // getTexturedModelData() создаёт геометрию игрока-подобной модели (UV 64×64).
        EntityModelLayerRegistry.registerModelLayer(
                EpsteinEntityModel.MODEL_LAYER,
                EpsteinEntityModel::getTexturedModelData
        );

        // ==========================================
        //  Регистрация рендереров сущностей
        // ==========================================

        /**
         * EntityRendererRegistry.register() связывает EntityType
         * с фабрикой рендерера.
         *
         * Когда Minecraft нужно отрисовать ChildEntity,
         * он создаёт ChildEntityRenderer через эту фабрику
         * и вызывает его render().
         */
        EntityRendererRegistry.register(
                ModEntities.CHILD_ENTITY,
                ChildEntityRenderer::new
        );

        // Регистрируем рендерер для босса.
        // Когда Minecraft нужно отрисовать EpsteinEntity,
        // он создаст EpsteinEntityRenderer через фабрику.
        EntityRendererRegistry.register(
                ModEntities.EPSTEIN_ENTITY,
                EpsteinEntityRenderer::new
        );

        EpsteinMod.LOGGER.info("Client initialized for {}", EpsteinMod.MOD_ID);
    }
}
