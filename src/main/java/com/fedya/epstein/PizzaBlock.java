package com.fedya.epstein;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import net.minecraft.world.event.GameEvent;

/**
 * Блок пиццы — работает по принципу торта (CakeBlock) из ванильного Minecraft.
 *
 * Основные концепции:
 *
 * 1. BlockState и Properties:
 *    Каждый блок в Minecraft может иметь несколько "состояний" (BlockState).
 *    Состояние определяется набором свойств (Properties).
 *    Пример: блок лестницы имеет свойство FACING (направление) и HALF (верх/низ).
 *
 *    Наша пицца имеет свойство BITES (IntProperty, 0-7):
 *    - BITES=0 → полная пицца (8 кусочков)
 *    - BITES=7 → остался 1 кусочек
 *    Minecraft автоматически сохраняет/загружает состояния при сохранении мира.
 *
 * 2. VoxelShape:
 *    Определяет форму хитбокса блока (collision + outline).
 *    В отличие от полноразмерного блока (1x1x1), пицца — плоская (14x4x14 пикселей).
 *    createCuboidShape(x1, y1, z1, x2, y2, z2) — координаты в пикселях (0-16).
 *
 * 3. onUse():
 *    Вызывается при ПКМ по блоку. Здесь мы:
 *    - Создаём ItemStack с кусочком пиццы
 *    - Кладём его в инвентарь игрока (или бросаем, если инвентарь полон)
 *    - Увеличиваем BITES или удаляем блок
 *
 * 4. canPlaceAt():
 *    Пиццу можно поставить только на твёрдую поверхность (как торт).
 *
 * 5. getStateForNeighborUpdate():
 *    Если блок под пиццей убрали — пицца тоже исчезает.
 */
public class PizzaBlock extends Block {

    /**
     * Максимальное количество откусов (0-7 = 8 состояний).
     * При BITES=7 остаётся последний кусочек. Следующий ПКМ удаляет блок.
     */
    public static final int MAX_BITES = 7;

    /**
     * IntProperty — целочисленное свойство блока.
     * "bites" — имя свойства (используется в blockstates JSON).
     * Диапазон 0..7 (8 значений = 8 кусочков пиццы).
     */
    public static final IntProperty BITES = IntProperty.of("bites", 0, MAX_BITES);

    /**
     * Хитбокс пиццы — плоский прямоугольник.
     * Координаты в пикселях (16 пикселей = 1 блок):
     * от (1, 0, 1) до (15, 4, 15) = 14x4x14 пикселей.
     *
     * Мы используем один хитбокс для всех состояний — это упрощение.
     * В ванильном торте хитбокс уменьшается с каждым откусом,
     * но для круглой пиццы с треугольными секторами это сложно реализовать.
     */
    protected static final VoxelShape SHAPE = Block.createCuboidShape(1, 0, 1, 15, 4, 15);

    public PizzaBlock(Settings settings) {
        super(settings);
        // Устанавливаем состояние по умолчанию: BITES=0 (полная пицца).
        // Без этого Minecraft не знает, какое состояние использовать при размещении.
        setDefaultState(getDefaultState().with(BITES, 0));
    }

    // ==========================================
    //  Форма блока
    // ==========================================

    /**
     * getOutlineShape — определяет контур блока (чёрная рамка при наведении).
     * Также используется для collision (столкновения).
     */
    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    // ==========================================
    //  Взаимодействие (ПКМ)
    // ==========================================

    /**
     * onUse — вызывается при нажатии ПКМ на блок.
     *
     * Логика:
     * 1. Создаём ItemStack с одним кусочком пиццы (ModItems.PIZZA_SLICE)
     * 2. Пробуем положить в инвентарь (insertStack).
     *    Если инвентарь полон — бросаем предмет на землю (dropItem).
     * 3. Проигрываем звук еды.
     * 4. Если BITES < 7 — увеличиваем BITES (блок остаётся, но модель меняется).
     *    Если BITES == 7 — это был последний кусок, удаляем блок.
     *
     * ActionResult.SUCCESS — говорит Minecraft, что взаимодействие обработано
     * (не нужно пробовать другие действия, например ставить блок из руки).
     *
     * world.isClient() — проверяем, что мы на сервере.
     * Модификации мира (setBlockState, removeBlock) делаются ТОЛЬКО на сервере.
     * Сервер потом синхронизирует состояние с клиентом.
     */
    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos,
                                 PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient()) {
            int bites = state.get(BITES);

            // Создаём кусочек пиццы и даём игроку
            ItemStack sliceStack = new ItemStack(ModItems.PIZZA_SLICE);
            if (!player.getInventory().insertStack(sliceStack)) {
                // Инвентарь полон — бросаем на землю
                player.dropItem(sliceStack, false);
            }

            // Звук поедания
            world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_EAT.value(),
                    SoundCategory.BLOCKS, 1.0f, 1.0f);

            if (bites < MAX_BITES) {
                // Ещё есть кусочки — обновляем состояние блока.
                // Minecraft увидит новое значение BITES и загрузит другую модель.
                world.setBlockState(pos, state.with(BITES, bites + 1));
            } else {
                // Последний кусочек забрали — удаляем блок
                world.removeBlock(pos, false);
                // GameEvent нужен для Sculk-сенсоров (Warden) и наблюдателей
                world.emitGameEvent(player, GameEvent.BLOCK_DESTROY, pos);
            }
        }
        return ActionResult.SUCCESS;
    }

    // ==========================================
    //  Размещение и физика
    // ==========================================

    /**
     * canPlaceAt — можно ли поставить блок в эту позицию?
     * Пиццу можно ставить только на твёрдую поверхность.
     * pos.down() — блок прямо под нашим блоком.
     */
    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP);
    }

    /**
     * getStateForNeighborUpdate — вызывается, когда сосед изменился.
     *
     * Если блок СНИЗУ (Direction.DOWN) изменился и пицца больше не может
     * стоять → возвращаем воздух (блок удаляется).
     *
     * Это защита от ситуации, когда игрок ломает блок под пиццей.
     */
    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, net.minecraft.world.tick.ScheduledTickView tickView, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, net.minecraft.util.math.random.Random random) {
        if (direction == Direction.DOWN && !canPlaceAt(state, world, pos)) {
            return net.minecraft.block.Blocks.AIR.getDefaultState();
        }
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    // ==========================================
    //  Регистрация свойств
    // ==========================================

    /**
     * appendProperties — регистрирует свойства блока.
     * БЕЗ этого метода Minecraft не будет знать о свойстве BITES,
     * и блок будет иметь только одно состояние.
     *
     * Вызывается один раз при инициализации блока.
     */
    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(BITES);
    }

    // ==========================================
    //  Разное
    // ==========================================

    /**
     * canPathfindThrough — могут ли мобы проходить через этот блок?
     * Нет — пицца блокирует путь (хотя она плоская, мобы не ходят по ней).
     */
    @Override
    protected boolean canPathfindThrough(BlockState state, NavigationType type) {
        return false;
    }
}
