package com.fedya.epstein.entity;

import com.fedya.epstein.EpsteinMod;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;

/**
 * ChildEntity — моб-ребёнок с 4 вариантами внешности.
 *
 * Наследует PathAwareEntity — базовый класс для мобов с ИИ-навигацией.
 * Иерархия: Entity → LivingEntity → MobEntity → PathAwareEntity → ChildEntity
 *
 * Особенности:
 * - 4 варианта внешности (через DataTracker — синхронизация клиент/сервер)
 * - Убегает от игрока (FleeEntityGoal)
 * - Не атакует
 * - HP = 20 (как у игрока)
 * - Скорость побега выше скорости игрока
 * - Дропает 1-3 алмаза (loot table)
 *
 * TODO: Звуки — сейчас используются звуки свинки. Замени на свои звуки,
 *       создав файлы в assets/epstein-mod/sounds/ и зарегистрировав в sounds.json.
 */
public class ChildEntity extends PathAwareEntity {

    // ==========================================
    //  Константы вариантов внешности
    // ==========================================

    /**
     * Количество доступных вариантов внешности.
     * Каждый вариант — своя текстура в textures/entity/.
     *
     * TODO: Если хочешь добавить больше вариантов, увеличь это число
     *       и создай соответствующие текстуры (child/child_variant_N.png).
     */
    public static final int VARIANT_COUNT = 4;

    /**
     * Описание вариантов:
     * 0 — мальчик-афроамериканец
     * 1 — девочка
     * 2 — белый мальчик
     * 3 — азиатский мальчик (четвёртый отличающийся вариант)
     *
     * Каждому варианту соответствует текстура:
     * textures/entity/child/child_variant_0.png ... child/child_variant_3.png
     */

    // ==========================================
    //  DataTracker — синхронизация данных клиент/сервер
    // ==========================================

    /**
     * TrackedData — «ключ» для синхронизируемого поля.
     *
     * DataTracker.registerData() создаёт уникальный ID для этого поля.
     * Когда сервер меняет значение через dataTracker.set(), изменение
     * автоматически отправляется всем клиентам поблизости.
     *
     * Аргументы:
     * - ChildEntity.class — к какому классу привязано поле
     * - TrackedDataHandlerRegistry.INTEGER — тип данных (int)
     */
    private static final TrackedData<Integer> VARIANT =
            DataTracker.registerData(ChildEntity.class, TrackedDataHandlerRegistry.INTEGER);

    // ==========================================
    //  Конструктор
    // ==========================================

    /**
     * Конструктор моба.
     *
     * @param entityType Тип сущности (регистрируется в ModEntities)
     * @param world      Мир, в котором спавнится моб
     *
     * Minecraft требует именно такую сигнатуру конструктора —
     * EntityType.Builder использует её как фабрику (ChildEntity::new).
     */
    public ChildEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
    }

    // ==========================================
    //  Атрибуты (здоровье, скорость и т.д.)
    // ==========================================

    /**
     * Создаёт контейнер атрибутов для этого типа моба.
     * Вызывается один раз при регистрации EntityType.
     *
     * TODO: Настрой значения атрибутов под свои нужды:
     * - MAX_HEALTH: здоровье в полу-сердечках (20 = 10 сердец, как у игрока)
     * - MOVEMENT_SPEED: базовая скорость передвижения
     *   (игрок: 0.1, зомби: 0.23, курица: 0.25)
     *   При побеге от игрока используется множитель из FleeEntityGoal.
     */
    public static DefaultAttributeContainer.Builder createChildAttributes() {
        return PathAwareEntity.createMobAttributes()
                // 20 единиц здоровья = 10 полных сердец
                .add(EntityAttributes.MAX_HEALTH, 20.0D)
                // Базовая скорость 0.28 — чуть быстрее зомби.
                // FleeEntityGoal использует множитель 1.5, что даёт ~0.42 при побеге —
                // быстрее игрока (0.1 * 4.317 sprinting ≈ 0.43), поэтому догнать сложно.
                .add(EntityAttributes.MOVEMENT_SPEED, 0.28D)
                // Дальность обнаружения других сущностей (для ИИ)
                .add(EntityAttributes.FOLLOW_RANGE, 24.0D);
    }

    // ==========================================
    //  ИИ-цели (Goals)
    // ==========================================

    /**
     * Определяет поведение моба через систему Goals.
     *
     * Каждая цель (Goal) имеет приоритет (первый аргумент goalSelector.add()).
     * Чем меньше число — тем выше приоритет.
     * Моб выполняет цель с наивысшим приоритетом, условие которой выполнено.
     *
     * Наши цели (по приоритету):
     * 1. SwimGoal — не тонуть в воде
     * 2. FleeEntityGoal — УБЕГАТЬ от игрока (основное поведение!)
     * 3. WanderAroundFarGoal — случайно бродить по миру
     * 4. LookAtEntityGoal — смотреть на ближайшего игрока
     * 5. LookAroundGoal — оглядываться по сторонам
     */
    @Override
    protected void initGoals() {
        // Приоритет 1: плавать, чтобы не тонуть
        this.goalSelector.add(1, new SwimGoal(this));

        // Приоритет 2: УБЕГАТЬ ОТ ЭПШТЕЙНА — самая опасная угроза!
        // Тот же FleeEntityGoal, но от EpsteinEntity (моб нашего мода).
        // Радиус обнаружения 24 блока — немного больше, чем от игрока,
        // потому что Эпштейн активно преследует ребёнка.
        this.goalSelector.add(2, new FleeEntityGoal<>(this, EpsteinEntity.class, 24.0f, 1.2D, 1.5D));

        // Приоритет 3: УБЕГАТЬ от игрока!
        // Аргументы FleeEntityGoal:
        //   this          — моб, который убегает
        //   PlayerEntity  — от кого убегать (класс сущности)
        //   16.0f         — радиус обнаружения (в блоках) — видит игрока за 16 блоков
        //   1.2D          — скорость ходьбы при побеге (множитель к MOVEMENT_SPEED)
        //   1.5D          — скорость бега при побеге (множитель к MOVEMENT_SPEED)
        //                   0.28 * 1.5 = 0.42 — почти как спринт игрока!
        //
        // TODO: Если хочешь изменить скорость побега, меняй последние два параметра.
        //       Чтобы моб убегал медленнее игрока — поставь множитель < 1.3.
        //       Чтобы убегал быстрее — > 1.5.
        this.goalSelector.add(3, new FleeEntityGoal<>(this, PlayerEntity.class, 16.0f, 1.2D, 1.5D));

        // Приоритет 4: случайно бродить (если не убегает)
        // 0.8D — скорость бродяжничества (спокойная)
        this.goalSelector.add(4, new WanderAroundFarGoal(this, 0.8D));

        // Приоритет 5: смотреть на ближайшего игрока
        // 8.0f — расстояние, на котором смотрит
        this.goalSelector.add(5, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));

        // Приоритет 6: оглядываться по сторонам (фоновая анимация)
        this.goalSelector.add(6, new LookAroundGoal(this));
    }

    // ==========================================
    //  DataTracker — инициализация отслеживаемых данных
    // ==========================================

    /**
     * Регистрирует все синхронизируемые поля для этого моба.
     *
     * DataTracker.Builder.add() привязывает значение по умолчанию к TrackedData-ключу.
     * Это значение будет у моба до первого вызова dataTracker.set().
     *
     * ВАЖНО: Нужно вызывать super.initDataTracker() — родительский класс
     * тоже регистрирует свои поля (например, флаги MobEntity).
     */
    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        // Регистрируем поле VARIANT с дефолтным значением 0
        builder.add(VARIANT, 0);
    }

    // ==========================================
    //  Геттер/Сеттер для варианта
    // ==========================================

    /**
     * Получить текущий вариант внешности (0-3).
     * Используется рендерером для выбора текстуры.
     */
    public int getVariant() {
        return this.dataTracker.get(VARIANT);
    }

    /**
     * Установить вариант внешности.
     * dataTracker.set() автоматически синхронизирует значение с клиентами.
     */
    public void setVariant(int variant) {
        this.dataTracker.set(VARIANT, variant);
    }

    // ==========================================
    //  Спавн — выбор случайного варианта
    // ==========================================

    /**
     * Вызывается при спавне моба в мире.
     * Здесь задаём случайный вариант внешности.
     *
     * SpawnReason показывает, КАК моб появился:
     * - SPAWN_EGG — из яйца призыва
     * - NATURAL — естественный спавн
     * - COMMAND — через /summon
     * и т.д.
     */
    @Override
    public EntityData initialize(
            ServerWorldAccess world,
            LocalDifficulty difficulty,
            SpawnReason spawnReason,
            EntityData entityData
    ) {
        entityData = super.initialize(world, difficulty, spawnReason, entityData);
        // Случайный вариант от 0 до VARIANT_COUNT-1
        this.setVariant(this.random.nextInt(VARIANT_COUNT));
        return entityData;
    }

    // ==========================================
    //  Сохранение / Загрузка NBT
    // ==========================================

    /**
     * Сохраняет данные моба при выгрузке чанка или сохранении мира.
     *
     * В 1.21.11 используется WriteView (вместо старого NbtCompound).
     * WriteView.putInt(key, value) — сохраняет int по строковому ключу.
     */
    @Override
    protected void writeCustomData(WriteView writeView) {
        super.writeCustomData(writeView);
        writeView.putInt("Variant", this.getVariant());
    }

    /**
     * Загружает данные моба при загрузке чанка.
     *
     * ReadView.getInt(key, defaultValue) — читает int, возвращает default, если нет.
     */
    @Override
    protected void readCustomData(ReadView readView) {
        super.readCustomData(readView);
        this.setVariant(readView.getInt("Variant", 0));
    }

    // ==========================================
    //  Звуки
    // ==========================================

    /**
     * Звук в состоянии покоя (случайно проигрывается).
     *
     * TODO: Замени SoundEvents.ENTITY_PIG_AMBIENT на свой звук.
     *       Для этого:
     *       1. Создай файлы .ogg в assets/epstein-mod/sounds/child/
     *       2. Создай assets/epstein-mod/sounds.json с описанием звуков
     *       3. Зарегистрируй SoundEvent в отдельном классе (например, ModSounds)
     *       4. Замени SoundEvents.ENTITY_PIG_* на свои зарегистрированные звуки
     */
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_PIG_AMBIENT;
    }

    /**
     * Звук при получении урона.
     * TODO: Замени на свой звук (см. инструкцию выше).
     */
    @Override
    protected SoundEvent getHurtSound(net.minecraft.entity.damage.DamageSource source) {
        return SoundEvents.ENTITY_PIG_HURT;
    }

    /**
     * Звук при смерти.
     * TODO: Замени на свой звук (см. инструкцию выше).
     */
    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_PIG_DEATH;
    }
}
