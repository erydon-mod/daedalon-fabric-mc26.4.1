package com.oliver.daedalon.client.model.obj;

import com.oliver.daedalon.block.AnthophorosFillProfile;
import com.oliver.daedalon.block.BenchBlock;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadTransform;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Small meshes shared by all finishes, indexed by facing and placement phase. */
final class PlanterContentsSurface {
    private final Mesh[][] earth = new Mesh[4][ContentsTexturePhase.COUNT];

    PlanterContentsSurface(AnthophorosFillProfile profile, TextureAtlasSprite sprite) {
        var renderer = java.util.Objects.requireNonNull(Renderer.get());

        for (int turn = 0; turn < 4; turn++) {
            for (int phase = 0; phase < ContentsTexturePhase.COUNT; phase++) {
                var builder = renderer.mutableMesh();
                emitEarthQuads(profile, sprite, turn, phase, builder.emitter());
                earth[turn][phase] = builder.immutableCopy();
            }
        }
    }

    static void emitEarthQuads(AnthophorosFillProfile profile, TextureAtlasSprite sprite,
                              int turn, int phase, QuadEmitter emitter) {
        float relative = ContentsTexturePhase.relative(phase);
        for (int tile = profile.firstTileIndex(relative); tile <= profile.lastTileIndex(relative); tile++) {
            emitStrip(profile, sprite, turn, tile, relative, emitter);
        }
    }

    private static void emitStrip(AnthophorosFillProfile profile, TextureAtlasSprite sprite,
                                  int turn, int tile, float relative, QuadEmitter emitter) {
        for (int vertex = 0; vertex < 4; vertex++) {
            float v = vertex == 1 || vertex == 2 ? 1 : 0;
            float x = vertex >= 2 ? profile.tileMaxX(tile, relative) : profile.tileMinX(tile, relative);
            float z = (2 * v - 1) * profile.halfDepth();
            // One seamless 64x64 tile repeats every metre. Clip the geometry at
            // each repeat boundary instead of wrapping UVs outside the sprite.
            float textureU = profile.textureU(x, tile, relative);
            float textureV = profile.textureV(z);
            for (int step = 0; step < turn; step++) {
                float oldX = x;
                x = -z;
                z = oldX;
            }
            emitter.pos(vertex, .5F + x, profile.surfaceY(), .5F + z);
            emitter.normal(vertex, 0, 1, 0);
            emitter.uv(vertex, textureU, textureV);
        }
        emitter.color(-1, -1, -1, -1);
        emitter.chunkLayer(net.minecraft.client.renderer.chunk.ChunkSectionLayer.SOLID);
        emitter.cullFace(null);
        emitter.nominalFace(Direction.UP);
        emitter.tag(ShaderTerrainNormalBridge.encodeObjTag(0));
        // Exact repeat edges keep density and phase continuous across strips.
        // The tile and its companions are periodic; no padding or second inset.
        emitter.materialBake(new net.minecraft.client.resources.model.sprite.Material.Baked(sprite, false), MutableQuadView.BAKE_NORMALIZED);
        emitter.emit();
    }

    void emitEarth(Direction facing, BlockPos pos, QuadEmitter context) {
        earth[BenchBlock.rotationStepsFromSouth(facing)][ContentsTexturePhase.at(pos)].outputTo(context);
    }
}
