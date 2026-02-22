package com.fedya.epstein.entity;

import com.fedya.epstein.EpsteinMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

/**
 * Регистрация всех типов сущностей (мобов) мода.
 *
 * Аналогично ModItems и ModBlocks — при вызове initialize()
 * Java загружает класс и выполняет все static final поля,
 * регистрируя наши EntityType в реестре Minecraft.
 *
 * Что нужно для регистрации моба:
 * 1. EntityType — описание типа сущности (фабрика, размер, спавн-группа)
 * 2. DefaultAttributeContainer — атрибуты (здоровье, скорость и т.д.)
 *
 * EntityType регистрируется в Registries.ENTITY_TYPE.
 * Атрибуты — через FabricDefaultAttributeRegistry (Fabric API).
 */
public class ModEntities {

    // ==========================================
    //  Тип сущности — ChildEntity
    // ==========================================

    /**
     * EntityType для моба-ребёнка.
     *
     * EntityType.Builder.create() принимает:
     * - ChildEntity::new — ссылка на конструктор (фабрика для создания экземпляров)
     * - SpawnGroup.CREATURE — группа спавна (влияет на лимиты мобов в чанке)
     *   CREATURE = пассивные мобы (коровы, свиньи). Не спавнятся в темноте.
     *
     * .dimensions(width, height) — хитбокс моба в блоках:
     * - 0.6f ширина (как у игрока)
     * - 1.4f высота (ребёнок ниже игрока, у которого 1.8f)
     *
     * TODO: Чтобы изменить размер хитбокса моба, меняй значения dimensions().
     *       Ширина и высота не влияют на визуальный размер модели —
     *       только на физику столкновений.
     *
     * .maxTrackingRange(48) — максимальная дальность отслеживания клиентом (в блоках).
     *   Если игрок дальше — моб не рендерится на клиенте.
     *
     * .build(key) — финализация. В 1.21.11 принимает RegistryKey.
     */
    public static final EntityType<ChildEntity> CHILD_ENTITY = register(
            "child_entity",
            EntityType.Builder.create(ChildEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.6f, 1.4f)
                    .maxTrackingRange(48)
    );

    // ==========================================
    //  Тип сущности — EpsteinEntity (босс)
    // ==========================================

    /**
     * EntityType для босса Эпштейна.
     *
     * SpawnGroup.MONSTER — враждебный моб (спавнится в темноте).
     * dimensions(0.6f, 1.8f) — хитбокс как у игрока.
     * maxTrackingRange(80) — рендерится с большего расстояния (босс виден издалека).
     */
    public static final EntityType<EpsteinEntity> EPSTEIN_ENTITY = register(
            "epstein_entity",
            EntityType.Builder.create(EpsteinEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.6f, 1.8f)
                    .maxTrackingRange(80)
    );

    // ==========================================
    //  Утилита для регистрации
    // ==========================================

    /**
     * Регистрирует EntityType в реестре Minecraft.
     *
     * Паттерн аналогичен ModItems.register() и ModBlocks.register():
     * 1. Создаём Identifier — "epstein-mod:child_entity"
     * 2. Создаём RegistryKey — уникальный ключ в реестре ENTITY_TYPE
     * 3. builder.build(key) — создаём EntityType с привязанным ключом
     * 4. Registry.register() — регистрируем в глобальном реестре
     */
    private static <T extends net.minecraft.entity.Entity> EntityType<T> register(
            String name,
            EntityType.Builder<T> builder
    ) {
        Identifier id = Identifier.of(EpsteinMod.MOD_ID, name);
        RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, id);
        EntityType<T> entityType = builder.build(key);
        return Registry.register(Registries.ENTITY_TYPE, id, entityType);
    }

    // ==========================================
    //  Инициализация
    // ==========================================

    /**
     * Вызывается из EpsteinMod.onInitialize().
     *
     * Помимо загрузки класса (которая регистрирует EntityType),
     * здесь мы регистрируем атрибуты моба через Fabric API.
     *
     * FabricDefaultAttributeRegistry.register() связывает EntityType
     * с набором атрибутов (здоровье, скорость и т.д.).
     * Без этого Minecraft крашнется при попытке создать моба —
     * у него не будет атрибутов.
     */
    public static void initialize() {
        // Регистрируем атрибуты для ChildEntity
        FabricDefaultAttributeRegistry.register(CHILD_ENTITY, ChildEntity.createChildAttributes());

        // Регистрируем атрибуты для EpsteinEntity (босс)
        // Без этого вызова игра крашнется при создании моба —
        // entity не сможет найти свои атрибуты (HP, скорость и т.д.)
        FabricDefaultAttributeRegistry.register(EPSTEIN_ENTITY, EpsteinEntity.createEpsteinAttributes());

        EpsteinMod.LOGGER.info("Registered entities for {}", EpsteinMod.MOD_ID);
    }
}
