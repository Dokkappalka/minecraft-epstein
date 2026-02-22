package com.fedya.epstein;

import com.fedya.epstein.entity.ModEntities;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Главный класс мода — точка входа.
 *
 * Fabric вызывает onInitialize() при старте игры.
 * Здесь мы инициализируем все наши регистрации (предметы, блоки и т.д.).
 *
 * Entrypoint указывается в fabric.mod.json → "entrypoints" → "main".
 */
public class EpsteinMod implements ModInitializer {

    // MOD_ID — уникальный идентификатор мода. Используется как namespace:
    // все наши предметы будут иметь ID вида "epstein-mod:cocaine"
    public static final String MOD_ID = "epstein-mod";

    // SLF4J логгер — стандарт в Fabric. Выводит в консоль/логи Minecraft.
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        // Этот метод вызывается при старте игры (и клиент, и сервер).
        // Здесь инициализируем все наши классы-регистраторы.

        LOGGER.info("Initializing {} ...", MOD_ID);

        // Важно: блоки инициализируются ДО предметов,
        // потому что BlockItem (предмет пиццы) ссылается на ModBlocks.PIZZA.
        // Если ModBlocks не загружен — будет NullPointerException.
        ModBlocks.initialize();

        // Инициализация мобов — должна быть ДО предметов,
        // потому что SpawnEggItem ссылается на EntityType из ModEntities.
        ModEntities.initialize();

        // Статическая инициализация класса ModItems:
        // Java загрузит класс и выполнит все static final поля,
        // что зарегистрирует наши предметы в реестре Minecraft.
        ModItems.initialize();

        LOGGER.info("{} initialized!", MOD_ID);
    }
}
