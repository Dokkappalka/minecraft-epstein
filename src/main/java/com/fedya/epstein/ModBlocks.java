package com.fedya.epstein;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import java.util.function.Function;

/**
 * Регистрация всех блоков мода.
 *
 * Блоки в Minecraft — это то, из чего состоит мир (камень, дерево, наш пицца-блок).
 * Каждый блок нужно зарегистрировать в двух реестрах:
 * 1. Registries.BLOCK — сам блок (физика, взаимодействие, рендер)
 * 2. Registries.ITEM — предмет-блок (BlockItem), чтобы блок можно было держать в руке
 *
 * AbstractBlock.Settings определяет свойства блока:
 * - strength(hardness, resistance) — прочность (время ломания) и взрывоустойчивость
 * - nonOpaque() — блок не полностью заполняет куб (видно сквозь него)
 * - sounds() — звуки при ходьбе, ломании, размещении
 * - pistonBehavior() — что происходит при толкании поршнем
 */
public class ModBlocks {

    // ==========================================
    //  Блок пиццы
    // ==========================================

    /**
     * Регистрируем блок пиццы.
     *
     * Настройки блока:
     * - strength(0.5f) — ломается быстро (как торт, hardness=0.5)
     * - nonOpaque() — блок не полноразмерный, через него видно другие блоки
     * - sounds(WOOL) — звуки как у шерсти (мягкие, подходят для еды)
     * - pistonBehavior(DESTROY) — поршень ломает блок, а не двигает
     *   (как торт, цветы и другие хрупкие блоки)
     */
    public static final PizzaBlock PIZZA = register(
            "pizza",
            PizzaBlock::new,
            AbstractBlock.Settings.create()
                    .strength(0.5f)
                    .nonOpaque()
                    .sounds(BlockSoundGroup.WOOL)
                    .pistonBehavior(PistonBehavior.DESTROY)
    );

    // ==========================================
    //  Вспомогательные методыа
    // ==========================================

    /**
     * Регистрация блока в реестре Minecraft.
     *
     * Аналогично ModItems.register(), но для блоков:
     * 1. Создаём Identifier ("epstein-mod:pizza")
     * 2. Регистрируем блок в Registries.BLOCK
     *
     * В отличие от предметов, BlockItem регистрируется отдельно
     * (в ModItems), чтобы разделить ответственность.
     */
    public static <T extends Block> T register(String name, Function<AbstractBlock.Settings, T> factory, AbstractBlock.Settings settings) {
        Identifier id = Identifier.of(EpsteinMod.MOD_ID, name);
        RegistryKey<Block> key = RegistryKey.of(RegistryKeys.BLOCK, id);
        T block = factory.apply(settings.registryKey(key));
        Registry.register(Registries.BLOCK, id, block);
        return block;
    }

    /**
     * Инициализация — вызывается из EpsteinMod.onInitialize().
     *
     * Как и ModItems.initialize(), этот метод нужен, чтобы JVM
     * загрузила класс и выполнила все static final инициализаторы.
     */
    public static void initialize() {
        EpsteinMod.LOGGER.info("Registered blocks for {}", EpsteinMod.MOD_ID);
    }
}
