package com.example.examplemod;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Tiến hóa riêng cho từng sinh vật. Cấp và kinh nghiệm được lưu trong
 * FogDomainAbilityData bằng UUID của sinh vật nên không bị mất khi tải lại.
 */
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
        if (creature == null || owner == null || creature.level().isClientSide()) return;
        FogDomainAbilityData data = FogDomainAbilityData.get(owner.level().getServer());
        int level = Math.max(1, (int) data.getPower(creature.getUUID(), LEVEL));
        apply(creature, level);
    }

    /** Gọi khi sinh vật đánh trúng mục tiêu. */
    public static void onSuccessfulAttack(Mob creature, ServerPlayer owner,
                                          boolean killedTarget, float damage) {
        if (creature == null || owner == null) return;
        FogDomainAbilityData data = FogDomainAbilityData.get(owner.level().getServer());

        int playerLevel = data.getCharacterLevel(owner.getUUID());
        // Cấp người chơi càng cao, sinh vật nhận kinh nghiệm càng nhanh.
        double multiplier = 1.0D + Math.max(0, playerLevel - 1) * 0.15D;
        double gained = Math.max(1.0D, 6.0D + damage * 0.5D) * multiplier;
        if (killedTarget) gained += 30.0D * multiplier;

        double xp = data.getPower(creature.getUUID(), XP) + gained;
        int level = Math.max(1, (int) data.getPower(creature.getUUID(), LEVEL));
        while (xp >= level * 100.0D) {
            xp -= level * 100.0D;
            level++;
        }
        data.setPower(creature.getUUID(), LEVEL, level);
        data.setPower(creature.getUUID(), XP, xp);
        apply(creature, level);
    }

    private static void apply(Mob creature, int level) {
        // Mỗi cấp tăng 8% máu tối đa, sát thương, tốc độ và giáp.
        double bonus = Math.max(0, level - 1) * 0.08D;
        setModifier(creature.getAttribute(Attributes.MAX_HEALTH), HEALTH_ID, bonus);
        setModifier(creature.getAttribute(Attributes.ATTACK_DAMAGE), DAMAGE_ID, bonus);
        setModifier(creature.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_ID, bonus * 0.5D);
        setModifier(creature.getAttribute(Attributes.ARMOR), ARMOR_ID, bonus * 0.5D);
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
