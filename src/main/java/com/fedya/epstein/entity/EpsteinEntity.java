package com.fedya.epstein.entity;

import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;

/**
 * EpsteinEntity — главный босс мода.
 *
 * Иерархия: Entity → LivingEntity → MobEntity → PathAwareEntity
 *           → MobEntity → HostileEntity → EpsteinEntity
 *
 * HostileEntity — базовый класс враждебных мобов.
 * Он автоматически добавляет поведение врага и
 * задаёт SPAWN_GROUP = MONSTER (спавнится в темноте).
 *
 * Особенности:
 * - ServerBossBar — полоска HP сверху экрана (как у Визера/Дракона)
 * - 200 HP (100 сердец), 8 урона (4 сердца), дальность цели 40 блоков
 * - Атакует ChildEntity и PlayerEntity
 * - Звуки-заглушки от Зомби (TODO: заменить на свои)
 */
public class EpsteinEntity extends HostileEntity {

    // ==========================================
    //  BossBar
    // ==========================================

    /**
     * ServerBossBar — серверная полоска HP.
     *
     * Показывается всем PlayerEntity, которые «отслеживают» этого моба
     * (т.е. находятся в зоне FOLLOW_RANGE).
     *
     * Пакет: net.minecraft.entity.boss.ServerBossBar
     * Пакет: net.minecraft.entity.boss.BossBar (Color и Style — вложенные интерфейсы)
     *
     * Параметры конструктора ServerBossBar:
     * - Text.translatable(...)  — название, берётся из lang-файла
     * - BossBar.Color.RED       — цвет полоски
     * - BossBar.Style.PROGRESS  — сплошная полоска (без насечек)
     *
     * ВАЖНО: ServerBossBar — серверный объект.
     * Не используй его на клиенте (ClientBossBar создаётся автоматически пакетом).
     */
    private final ServerBossBar bossBar = new ServerBossBar(
            Text.translatable("entity.epstein-mod.epstein_entity"),
            BossBar.Color.RED,
            BossBar.Style.PROGRESS
    );

    // ==========================================
    //  Конструктор
    // ==========================================

    /**
     * @param entityType Тип сущности (регистрируется в ModEntities)
     * @param world      Мир, в котором спавнится моб
     *
     * Minecraft требует именно такую сигнатуру конструктора —
     * EntityType.Builder использует её как фабрику (EpsteinEntity::new).
     */
    public EpsteinEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
    }

    // ==========================================
    //  Атрибуты
    // ==========================================

    /**
     * Создаёт контейнер атрибутов для этого типа моба.
     * Вызывается ОДИН РАЗ при регистрации EntityType.
     *
     * Атрибуты босса:
     * - MAX_HEALTH 200       = 100 полных сердец (Дракон — 200, Визер — 300)
     * - ATTACK_DAMAGE 8      = 4 сердца за удар (Зомби — 3, Визер — 15)
     * - MOVEMENT_SPEED 0.28  = немного быстрее зомби (0.23), чуть медленнее игрока
     * - FOLLOW_RANGE 40      = видит цель за 40 блоков (Зомби — 35)
     * - ARMOR 4              = немного брони (как кожаный нагрудник)
     * - KNOCKBACK_RESISTANCE 0.5 = устойчив к отбрасыванию (50%)
     */
    public static DefaultAttributeContainer.Builder createEpsteinAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 200.0D)
                .add(EntityAttributes.ATTACK_DAMAGE, 8.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.28D)
                .add(EntityAttributes.FOLLOW_RANGE, 40.0D)
                .add(EntityAttributes.ARMOR, 4.0D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.5D);
    }

    // ==========================================
    //  ИИ-цели (Goals)
    // ==========================================

    /**
     * Определяет поведение моба через систему Goals.
     *
     * Чем меньше число приоритета — тем выше приоритет цели.
     * Моб выполняет задачу с наивысшим приоритетом, условие которой выполнено.
     *
     * goalSelector   — что ДЕЛАТЬ (бродить, атаковать, плыть)
     * targetSelector — КОГО атаковать (выбор цели)
     */
    @Override
    protected void initGoals() {

        // ====== ЗАДАЧИ (goalSelector) ======

        // Приоритет 1: плавать, чтобы не тонуть (иначе утопится)
        this.goalSelector.add(1, new SwimGoal(this));

        // Приоритет 2: ближний бой с выбранной целью.
        // MeleeAttackGoal — стандартная цель для атаки в ближнем бою.
        // Аргументы:
        //   this   — атакующий моб
        //   1.0D   — скорость атаки (множитель к MOVEMENT_SPEED)
        //   false  — не запоминать цель после потери видимости (line of sight)
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.0D, false));

        // Приоритет 3: случайно бродить по миру (если нет цели)
        this.goalSelector.add(3, new WanderAroundFarGoal(this, 0.8D));

        // Приоритет 4: смотреть на ближайшего игрока
        this.goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));

        // Приоритет 5: оглядываться по сторонам (фоновая анимация)
        this.goalSelector.add(5, new LookAroundGoal(this));

        // ====== ВЫБОР ЦЕЛИ (targetSelector) ======

        // Приоритет 1: АТАКОВАТЬ ДЕТЕЙ (ChildEntity) — главная задача Эпштейна!
        // ActiveTargetGoal — активно ищет цель указанного класса в радиусе FOLLOW_RANGE.
        // Аргументы:
        //   this        — атакующий
        //   ChildEntity — класс жертвы
        //   true        — учитывать видимость (line of sight)
        this.targetSelector.add(1, new ActiveTargetGoal<>(this, ChildEntity.class, true));

        // Приоритет 2: атаковать игроков
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));

        // Приоритет 3: отомстить тому, кто ударил (даже если это не игрок/ребёнок)
        // RevengeGoal — при получении урона переключается на атакующего.
        this.targetSelector.add(3, new RevengeGoal(this));
    }

    // ==========================================
    //  BossBar — подписка игроков
    // ==========================================

    /**
     * Вызывается, когда ServerPlayerEntity начинает «отслеживать» этого моба
     * (т.е. вошёл в зону рендеринга/трекинга).
     *
     * Добавляем игрока в bossBar — он увидит полоску HP.
     *
     * Имя метода в Yarn-маппинге MC 1.21.11: onStartedTrackingBy
     * (onStartedTracking — неверное имя!)
     *
     * @param player Игрок, который начал видеть моба
     */
    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        this.bossBar.addPlayer(player);
    }

    /**
     * Вызывается, когда игрок перестаёт «отслеживать» моба
     * (вышел из зоны, или моб умер, или игрок вышел из игры).
     *
     * Убираем игрока из bossBar — полоска HP исчезнет.
     *
     * Имя метода в Yarn-маппинге MC 1.21.11: onStoppedTrackingBy
     *
     * @param player Игрок, который перестал видеть моба
     */
    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        this.bossBar.removePlayer(player);
    }

    /**
     * Вызывается каждый тик на сервере.
     * Обновляем процент HP в полоске босса.
     *
     * bossBar.setPercent():
     * - 1.0f = полная полоска
     * - 0.0f = пустая
     *
     * getHealth() / getMaxHealth() = текущий процент жизней.
     */
    @Override
    public void tickMovement() {
        super.tickMovement();
        // Обновляем полоску здоровья каждый тик
        this.bossBar.setPercent(this.getHealth() / this.getMaxHealth());
    }

    // ==========================================
    //  Спавн
    // ==========================================

    /**
     * Вызывается при спавне моба в мире.
     * Для Эпштейна дополнительная инициализация не нужна,
     * но переопределяем для явности.
     */
    @Override
    public EntityData initialize(
            ServerWorldAccess world,
            LocalDifficulty difficulty,
            SpawnReason spawnReason,
            EntityData entityData
    ) {
        return super.initialize(world, difficulty, spawnReason, entityData);
    }

    // ==========================================
    //  Звуки (заглушки от Зомби)
    // ==========================================

    /**
     * Звук в состоянии покоя.
     * TODO: Замени на свой звук — создай assets/epstein-mod/sounds/epstein/ambient.ogg,
     *       добавь в sounds.json, зарегистрируй в ModSounds.
     */
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_ZOMBIE_AMBIENT;
    }

    /**
     * Звук при получении урона.
     * TODO: Замени на свой звук.
     */
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_ZOMBIE_HURT;
    }

    /**
     * Звук при смерти.
     * TODO: Замени на свой звук.
     */
    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_ZOMBIE_DEATH;
    }
}
