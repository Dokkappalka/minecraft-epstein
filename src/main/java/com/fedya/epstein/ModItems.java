package com.fedya.epstein;

import com.fedya.epstein.entity.ModEntities;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

import java.util.function.Function;

/**
 * Регистрация всех предметов мода.
 *
 * Как это работает:
 * 1. Каждый предмет в Minecraft хранится в глобальном реестре (Registry).
 *    Реестр — это Map<Identifier, Item>, где Identifier = "namespace:path".
 *
 * 2. Для регистрации нужно:
 *    - Создать Identifier — уникальный ID предмета
 *    - Создать сам Item с нужными свойствами (Item.Settings)
 *    - Вызвать Registry.register()
 *
 * 3. FoodComponent определяет пищевые свойства:
 *    - nutrition — сколько "голода" восстанавливает (в полу-иконках)
 *    - saturationModifier — насыщение (влияет на скорость убывания голода)
 *    - alwaysEdible — можно есть даже при полном голоде
 *    - statusEffect — эффекты зелий при употреблении
 *
 * 4. StatusEffectInstance(effect, duration, amplifier):
 *    - duration в тиках (20 тиков = 1 секунда)
 *    - amplifier: 0 = Level I, 1 = Level II, и т.д.
 */
public class ModItems {

    // ==========================================
    //  Компонент еды для "Cocaine"
    // ==========================================

    /**
     * FoodComponent — пищевая ценность + эффекты.
     *
     * В 1.21.1 эффекты добавляются прямо через FoodComponent.Builder.statusEffect():
     *   .statusEffect(StatusEffectInstance, float chance)
     *
     * nutrition(1) = восстанавливает 0.5 голода (1 "полу-иконка")
     * saturationModifier(0.1f) = минимальное насыщение
     * alwaysEdible() = можно есть при полном голоде (как золотое яблоко)
     *
     * Эффекты:
     * - Speed II (30 сек)       — бежишь быстрее
     * - Haste II (30 сек)       — копаешь быстрее
     * - Night Vision (30 сек)   — видишь в темноте
     * - Hunger III (45 сек)     — голод убывает быстрее (дебафф)
     * - Nausea (10 сек)         — экран "плывёт" (дебафф)
     *
     * Последний аргумент statusEffect() — вероятность (1.0f = 100%)
     */
    public static final FoodComponent COCAINE_FOOD = new FoodComponent.Builder()
            .nutrition(1)
            .saturationModifier(0.1f)
            .alwaysEdible()
            // Баффы
            // .statusEffect(new StatusEffectInstance(StatusEffects.SPEED, 30 * 20, 1), 1.0f)
            // .statusEffect(new StatusEffectInstance(StatusEffects.HASTE, 30 * 20, 1), 1.0f)
            // .statusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 30 * 20, 0), 1.0f)
            // Дебаффы
            // .statusEffect(new StatusEffectInstance(StatusEffects.HUNGER, 45 * 20, 2), 1.0f)
            // .statusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 10 * 20, 0), 1.0f)
            .build();

    // ==========================================
    //  Компонент еды для кусочка пиццы
    // ==========================================

    /**
     * FoodComponent для кусочка пиццы.
     *
     * nutrition(2) = восстанавливает 1 иконку голода (2 полу-иконки)
     *   Это аналогично кусочку ванильного торта.
     *
     * saturationModifier(0.6f) = хорошее насыщение (пицца сытная!)
     *   Для сравнения: торт = 0.4f, стейк = 0.8f.
     *
     * Эффектов зелий нет — обычная еда.
     */
    public static final FoodComponent PIZZA_SLICE_FOOD = new FoodComponent.Builder()
            .nutrition(2)
            .saturationModifier(0.6f)
            .build();

    // ==========================================
    //  Регистрация предметов
    // ==========================================

    /**
     * Наш предмет "Cocaine".
     */
    public static final Item COCAINE = register(
            "cocaine",
            Item::new,
            new Item.Settings()
                    .food(COCAINE_FOOD)
                    .component(net.minecraft.component.DataComponentTypes.CONSUMABLE, net.minecraft.component.type.ConsumableComponents.food()
                            .consumeEffect(new net.minecraft.item.consume.ApplyEffectsConsumeEffect(new StatusEffectInstance(StatusEffects.SPEED, 30 * 20, 1), 1.0f))
                            .consumeEffect(new net.minecraft.item.consume.ApplyEffectsConsumeEffect(new StatusEffectInstance(StatusEffects.HASTE, 30 * 20, 1), 1.0f))
                            .consumeEffect(new net.minecraft.item.consume.ApplyEffectsConsumeEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 30 * 20, 0), 1.0f))
                            .consumeEffect(new net.minecraft.item.consume.ApplyEffectsConsumeEffect(new StatusEffectInstance(StatusEffects.HUNGER, 45 * 20, 2), 1.0f))
                            .consumeEffect(new net.minecraft.item.consume.ApplyEffectsConsumeEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 10 * 20, 0), 1.0f))
                            .build())
                    .maxCount(64)
    );

    /**
     * Кусочек пиццы — съедобный предмет.
     *
     * .food(PIZZA_SLICE_FOOD) — делает предмет едой.
     *   Игрок может зажать ПКМ с этим предметом в руке, чтобы съесть.
     * .maxCount(64) — стакается до 64 штук.
     */
    public static final Item PIZZA_SLICE = register(
            "pizza_slice",
            Item::new,
            new Item.Settings()
                    .food(PIZZA_SLICE_FOOD)
                    .maxCount(64)
    );

    /**
     * Целая пицца — BlockItem.
     *
     * BlockItem — особый тип предмета, который при ПКМ ставит блок.
     * Мы передаём ему ModBlocks.PIZZA — наш блок пиццы.
     *
     * Когда игрок кликает ПКМ по поверхности с этим предметом в руке,
     * Minecraft вызывает BlockItem.place(), который ставит PizzaBlock.
     *
     * .maxCount(64) — можно носить стопками.
     *
     * Обрати внимание: мы используем лямбду (settings -> new BlockItem(...))
     * вместо Item::new, потому что BlockItem нуждается в ссылке на блок.
     */
    public static final Item PIZZA = register(
            "pizza",
            settings -> new BlockItem(ModBlocks.PIZZA, settings),
            new Item.Settings()
                    // BlockItems additionally need the setting of useBlockPrefixedTranslationKey() usually, but here just maxCount
                    .maxCount(64)
                    .useBlockPrefixedTranslationKey()
    );

    // ==========================================
    //  Яйцо призыва моба-ребёнка
    // ==========================================

    /**
     * SpawnEggItem — яйцо призыва для ChildEntity.
     *
     * В 1.21.11 SpawnEggItem принимает только Item.Settings.
     * Тип сущности указывается через метод .spawnEgg(EntityType),
     * который внутри устанавливает компонент ENTITY_DATA.
     * Без этого вызова яйцо не будет знать, какого моба спавнить,
     * и будет иметь чёрно-фиолетовую текстуру (missing texture).
     *
     * .spawnEgg() также автоматически:
     * - Задаёт правильную текстуру яйца
     * - Регистрирует связь EntityType → SpawnEggItem в карте SPAWN_EGGS
     */
    public static final Item CHILD_SPAWN_EGG = register(
            "child_spawn_egg",
            SpawnEggItem::new,
            new Item.Settings()
                    .useItemPrefixedTranslationKey()
                    .spawnEgg(ModEntities.CHILD_ENTITY)
    );

    // ==========================================
    //  Яйцо призыва босса Эпштейна
    // ==========================================

    /**
     * SpawnEggItem для EpsteinEntity.
     *
     * Аналогично яйцу ребёнка — вызываем .spawnEgg(EPSTEIN_ENTITY),
     * чтобы яйцо знало, какого моба спавнить.
     */
    public static final Item EPSTEIN_SPAWN_EGG = register(
            "epstein_spawn_egg",
            SpawnEggItem::new,
            new Item.Settings()
                    .useItemPrefixedTranslationKey()
                    .spawnEgg(ModEntities.EPSTEIN_ENTITY)
    );

    /*
     * ==========================================
     *  TODO: Рецепт крафта пиццы
     * ==========================================
     *
     * Рецепт крафта определяется в JSON-файле:
     *   data/epstein-mod/recipe/pizza.json
     *
     * Пример рецепта (shaped crafting):
     * {
     *   "type": "minecraft:crafting_shaped",
     *   "pattern": ["CCC", "SSS", "DDD"],
     *   "key": {
     *     "C": {"item": "minecraft:red_mushroom"},  // Начинка
     *     "S": {"item": "minecraft:milk_bucket"},    // Соус/сыр
     *     "D": {"item": "minecraft:wheat"}           // Тесто
     *   },
     *   "result": {
     *     "id": "epstein-mod:pizza",
     *     "count": 1
     *   }
     * }
     *
     * TODO: Создать файл data/epstein-mod/recipe/pizza.json с рецептом.
     */

    // ==========================================
    //  Вспомогательные методы
    // ==========================================

    /**
     * Универсальный метод регистрации предмета.
     *
     * @param name        Строковый ID предмета (без namespace) → "cocaine"
     * @param factory     Фабрика для создания предмета (обычно Item::new)
     * @param settings    Свойства предмета
     * @return Зарегистрированный предмет
     *
     * Что происходит:
     * 1. Создаём Identifier = "epstein-mod:cocaine"
     * 2. factory.apply(settings) — создаём экземпляр Item
     * 3. Registry.register() — добавляем в глобальный реестр Minecraft
     */
    public static <T extends Item> T register(String name, Function<Item.Settings, T> factory, Item.Settings settings) {
        Identifier id = Identifier.of(EpsteinMod.MOD_ID, name);
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, id);
        T item = factory.apply(settings.registryKey(key));
        Registry.register(Registries.ITEM, id, item);
        return item;
    }

    /**
     * Инициализация — вызывается из EpsteinMod.onInitialize().
     *
     * Зачем нужен пустой метод?
     * Java выполняет статические инициализаторы класса (static final поля)
     * при первом обращении к классу. Вызывая ModItems.initialize(),
     * мы заставляем JVM загрузить ModItems и выполнить все static final = register(...).
     *
     * Также здесь мы добавляем наши предметы в creative tab.
     */
    public static void initialize() {
        // Добавляем предметы во вкладку "Food & Drinks" в Creative-инвентаре.
        // ItemGroupEvents — Fabric API event для модификации creative tabs.
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FOOD_AND_DRINK)
                .register(entries -> {
                    entries.add(COCAINE);
                    entries.add(PIZZA);          // Целая пицца (BlockItem)
                    entries.add(PIZZA_SLICE);    // Кусочек пиццы
                });

        // Добавляем яйца призыва во вкладку "Spawn Eggs" в Creative-инвентаре.
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS)
                .register(entries -> {
                    entries.add(CHILD_SPAWN_EGG);
                    entries.add(EPSTEIN_SPAWN_EGG); // Яйцо босса
                });

        EpsteinMod.LOGGER.info("Registered items for {}", EpsteinMod.MOD_ID);
    }
}
