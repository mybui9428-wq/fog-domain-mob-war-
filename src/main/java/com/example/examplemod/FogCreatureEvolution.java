package com.example.examplemod;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Tiến hóa riêng cho từng sinh vật. Cấp và kinh nghiệm được lưu trong
 * FogDomainAbilityData bằng UUID của sinh vật nên không bị mất khi tải lại.
 */
@EventBusSubscriber(modid = ExampleMod.MODID)
public final class FogCreatureEvolution {
    private static final String LEVEL = "evolution_level";
    private static final String XP = "evolution_xp";

    private static final Identifier HEALTH_ID =
            Identifier.fromNamespaceAndPath(ExampleMod.MODID, "creature_evolution_health");
    private static final Identifier DAMAGE_ID =
            Identifier.fromNamespaceAndPath(ExampleMod.MODID, "creature_evolution_damage");
    private static final Identifier SPEED_ID =
            Identifier.fromNamespaceAndPath(ExampleMod.MODID, "creature_evolution_speed");
    private static final Identifier ARMOR_ID =
            Identifier.fromNamespaceAndPath(ExampleMod.MODID, "creature_evolution_armor");

    private FogCreatureEvolution() {}

    public static void tick(Mob creature, ServerPlayer owner) {
        if (creature == null || creature.level().isClientSide()) return;
        if (!(creature.level() instanceof ServerLevel level)) return;
        FogDomainAbilityData data = FogDomainAbilityData.get(level.getServer());
        int evolutionLevel = Math.max(1, (int) data.getPower(creature.getUUID(), LEVEL));
        apply(creature, evolutionLevel);
    }

    /** Khôi phục modifier cho cả Mob tự nhiên khi xuất hiện/tải lại. */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || event.getLevel().isClientSide()) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        FogDomainAbilityData data = FogDomainAbilityData.get(level.getServer());
        int evolutionLevel = Math.max(1, (int) data.getPower(mob.getUUID(), LEVEL));
        apply(mob, evolutionLevel);
    }
    
    /** Nhận EXP khi Mob gây sát thương; dùng Pre để tương thích API 26.2. */
    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Pre event) {
        if (!(event.getSource().getEntity() instanceof Mob attacker)) return;
        if (!(attacker.level() instanceof ServerLevel level)) return;

        Player nearbyPlayer = level.getNearestPlayer(attacker, 64.0D);

        if (nearbyPlayer instanceof ServerPlayer serverPlayer) {
            awardExperience(attacker, serverPlayer,
                    Math.max(1.0F, event.getNewDamage()), false);
        }
    }

    /** Thưởng thêm khi Mob trực tiếp hạ gục mục tiêu. */
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof Mob attacker)) return;
        if (!(attacker.level() instanceof ServerLevel level)) return;

        Player nearbyPlayer = level.getNearestPlayer(attacker, 64.0D);

        if (nearbyPlayer instanceof ServerPlayer serverPlayer) {
            awardExperience(attacker, serverPlayer, 0.0F, true);
        }
    }

    public static void onSuccessfulAttack(Mob creature, ServerPlayer owner,
                                          boolean killedTarget, float damage) {
        awardExperience(creature, owner, damage, killedTarget);
    }

    private static void awardExperience(Mob creature, ServerPlayer owner,
                                        float damage, boolean killedTarget) {
        if (creature == null || creature.level().isClientSide()) return;
        if (!(creature.level() instanceof ServerLevel level)) return;
        FogDomainAbilityData data = FogDomainAbilityData.get(level.getServer());
        int playerLevel = owner == null ? 1 : data.getCharacterLevel(owner.getUUID());
        double multiplier = 1.0D + Math.max(0, playerLevel - 1) * 0.15D;
        double gained = Math.max(1.0D, 6.0D + damage * 0.5D) * multiplier;
        if (killedTarget) gained += 30.0D * multiplier;

        double xp = data.getPower(creature.getUUID(), XP) + gained;
        int evolutionLevel = Math.max(1, (int) data.getPower(creature.getUUID(), LEVEL));
        while (xp >= evolutionLevel * 100.0D && evolutionLevel < 100) {
            xp -= evolutionLevel * 100.0D;
            evolutionLevel++;
        }
        data.setPower(creature.getUUID(), LEVEL, evolutionLevel);
        data.setPower(creature.getUUID(), XP, xp);
        apply(creature, evolutionLevel);
    }

    private static void apply(Mob creature, int level) {
        // Mỗi cấp: +10% máu tối đa, +10% sát thương, +5% tốc độ.
        double oldMaxHealth = creature.getMaxHealth();
        float healthRatio = oldMaxHealth <= 0.0D ? 1.0F
                : (float) (creature.getHealth() / oldMaxHealth);
        double steps = Math.max(0, level - 1);
        setModifier(creature.getAttribute(Attributes.MAX_HEALTH), HEALTH_ID, steps * 0.10D);
        double newMaxHealth = creature.getMaxHealth();
        if (newMaxHealth > oldMaxHealth && creature.isAlive()) {
            creature.setHealth((float) Math.min(newMaxHealth, newMaxHealth * healthRatio
                    + (newMaxHealth - oldMaxHealth)));
        }
        setModifier(creature.getAttribute(Attributes.ATTACK_DAMAGE), DAMAGE_ID, steps * 0.10D);
        setModifier(creature.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_ID, steps * 0.05D);
        setModifier(creature.getAttribute(Attributes.ARMOR), ARMOR_ID, 0.0D);
    }

    private static void setModifier(AttributeInstance instance, Identifier id, double amount) {
        if (instance == null) return;
        if (amount <= 0.0D) {
            instance.removeModifier(id);
            return;
        }
        instance.addOrUpdateTransientModifier(new AttributeModifier(
                id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }
}
