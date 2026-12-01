package com.example.examplemod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerCapeModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.vertex.PoseStack;

/** Renders the equipped Black Night Cloak behind the local player's back. */
public final class FogBlackNightCloakLayer
        extends RenderLayer<AvatarRenderState, PlayerModel> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            ExampleMod.MODID,
            "textures/entity/black_night_cloak.png"
    );

    private final PlayerCapeModel cloakModel;

    /** Updated whenever the server sends the character equipment snapshot. */
    public static volatile boolean equipped;

    public FogBlackNightCloakLayer(
            RenderLayerParent<AvatarRenderState, PlayerModel> renderer,
            EntityModelSet modelSet
    ) {
        super(renderer);
        this.cloakModel = new PlayerCapeModel(
                modelSet.bakeLayer(ModelLayers.PLAYER_CAPE)
        );
    }

    @Override
    public void submit(
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int lightCoords,
            AvatarRenderState state,
            float yRot,
            float xRot
    ) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!equipped || minecraft.player == null
                || state.id != minecraft.player.getId()
                || state.isSpectator) {
            return;
        }

        renderColoredCutoutModel(
                cloakModel,
                TEXTURE,
                poseStack,
                collector,
                lightCoords,
                state,
                0xFFFFFFFF,
                0
        );
    }
}
