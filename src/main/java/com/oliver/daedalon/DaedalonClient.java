package com.oliver.daedalon;

import com.oliver.daedalon.client.CollectionResourcePackNotice;
import com.oliver.daedalon.client.fountain.FountainParticles;
import com.oliver.daedalon.client.model.EntasisBakedModel;
import com.oliver.daedalon.client.model.obj.ObjMeshModelLoadingPlugin;
import com.oliver.daedalon.client.model.obj.MonopterosRenderBounds;
import com.oliver.daedalon.block.FinialRaycast;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.api.ClientModInitializer;
import com.oliver.daedalon.block.DecorOutlineShapes;
import com.oliver.daedalon.block.DecorOverhangs;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.core.registries.BuiltInRegistries;

public final class DaedalonClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        com.oliver.daedalon.client.FountainParticleOption.register();
        CollectionResourcePackNotice.register();
        ObjMeshModelLoadingPlugin.register();
        EntasisBakedModel.register();
        MonopterosRenderBounds.register();
        ClientChunkEvents.CHUNK_LOAD.register(FinialRaycast::loadChunk);
        ClientChunkEvents.CHUNK_UNLOAD.register(FinialRaycast::unloadChunk);
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client) -> FinialRaycast.clearWorld(client.level));
        FountainParticles.register();
        LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION.register((context, hit) -> {
            var level = context.levelState();
            var outline = level.blockOutlineRenderState;
            if (outline == null) return;
            var pos = outline.pos();
            var block = context.level().getBlockState(pos).getBlock();
            if (!Daedalon.MOD_ID.equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace())) return;
            var shape = hit instanceof DecorOverhangs.PartHit part && part.getBlockPos().equals(pos)
                    ? part.outline(context.level(), DecorOutlineShapes::compact)
                    : DecorOutlineShapes.compact(outline.shape());
            if (shape != outline.shape()) {
                level.blockOutlineRenderState = new BlockOutlineRenderState(pos, outline.isTranslucent(),
                        outline.highContrast(), shape, outline.collisionShape(), outline.occlusionShape(), outline.interactionShape());
            }
        });
    }
}
