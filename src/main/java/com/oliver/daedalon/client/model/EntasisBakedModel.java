package com.oliver.daedalon.client.model;

import com.oliver.daedalon.Daedalon;
import com.oliver.daedalon.block.EntasisColumnBlock;
import com.oliver.daedalon.block.EntasisProfile;
import com.oliver.daedalon.client.model.obj.DecorSurfaceLighting;
import com.oliver.daedalon.client.model.obj.ObjMeshModelLoadingPlugin;
import com.oliver.daedalon.client.model.obj.ShaderTerrainNormalBridge;
import com.oliver.daedalon.registry.DecorMaterial;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadTransform;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.function.Supplier;

public final class EntasisBakedModel extends WrapperBlockStateModel {
    private static final int ITEM_SLICE = EntasisProfile.slice(1, 0);
    private static final int VARIANTS = 2 * (EntasisProfile.MAX_SLICE + 1);
    private static final int NORMAL_TAG = ShaderTerrainNormalBridge.encodeObjTag(0);
    private static final int REPEAT = 6;
    private static final int SHEET_COLUMNS = 2 * REPEAT;
    private static final int WHITE = 0xFFFFFFFF;

    private final ModelCache cache;

    private EntasisBakedModel(BlockStateModel metadata, ModelCache cache) {
        super(metadata);
        this.cache = cache;
    }

    public static void register() {
        ModelLoadingPlugin.register(plugin -> {
            var variants = new AtomicReferenceArray<Variant>(VARIANTS);
            var textures = new HashMap<String, Material>();
            var caches = new java.util.concurrent.ConcurrentHashMap<Material, ModelCache>();
            for (DecorMaterial material : DecorMaterial.values()) {
                addTexture(textures, material.id(), false);
                addTexture(textures, material.id(), true);
            }
            plugin.modifyItemModelAfterBake().register((original, info) -> {
                Identifier id = info.itemId();
                if (!id.getNamespace().equals(Daedalon.MOD_ID)) return original;
                Material texture = textures.get(id.getPath());
                if (texture == null) return original;
                var baker = info.bakingContext().blockModelBaker();
                var displayModel = baker.getModel(id.withPrefix("item/"));
                var transforms = displayModel.getTopTransforms();
                var material = baker.materials().get(texture, displayModel);
                var cache = caches.computeIfAbsent(texture, key -> new ModelCache(material.sprite(), variants));
                return (state, stack, resolver, display, level, owner, seed) -> {
                    state.appendModelIdentityElement(cache);
                    var layer = state.newLayer();
                    layer.setParticleMaterial(material);
                    layer.setItemTransform(transforms.getTransform(display));
                    layer.setUsesBlockLight(true);
                    var output = ((net.fabricmc.fabric.api.client.renderer.v1.render.FabricLayerRenderState) layer).emitter();
                    cache.emit(cache.variant(ITEM_SLICE, true), 0, 0, output);
                };
            });
            plugin.modifyBlockModelAfterBake().register((model, context) -> {
                Identifier id = BuiltInRegistries.BLOCK.getKey(context.state().getBlock());
                if (id == null || !id.getNamespace().equals(Daedalon.MOD_ID)) return model;
                Material texture = textures.get(id.getPath());
                if (texture == null) return model;
                var cache = caches.computeIfAbsent(texture, sprite -> new ModelCache(context.baker().materials().get(sprite, id::toString).sprite(), variants));
                return new EntasisBakedModel(model, cache);
            });
        });
    }

    private static void addTexture(Map<String, Material> textures, String material, boolean aged) {
        String finish = aged ? "_aged" : "";
        String path = material + finish + "_entasis_column";
        if (!(BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(Daedalon.MOD_ID, path)) instanceof EntasisColumnBlock)) return;
        var texture = Identifier.fromNamespaceAndPath(Daedalon.MOD_ID, "block/" + ObjMeshModelLoadingPlugin.SPARTAN_BLOCK_PREFIX + material + finish);
        textures.put(path, new Material( texture));
    }

    @Override public Object createGeometryKey(BlockAndTintGetter world, BlockPos pos, BlockState state, RandomSource random) {
        return null;
    }

    @Override
    public void emitQuads(QuadEmitter context, BlockAndTintGetter world, BlockPos pos, BlockState state,
                          RandomSource random, java.util.function.Predicate<Direction> cullTest) {
        Variant variant = cache.variant(state.getValue(EntasisColumnBlock.SLICE), state.getValue(EntasisColumnBlock.BASE));
        if (world == null) {
            cache.emit(variant, 0, 0, context);
            return;
        }
        int column = Math.floorMod(pos.getX() + pos.getZ(), REPEAT);
        int row = Math.floorMod(-pos.getY(), REPEAT);
        try (var lighting = DecorSurfaceLighting.acquirePreservingBlockLight(world, pos)) {
            context.pushTransform(lighting);
            try {
                cache.emit(variant, column, row, context);
            } finally {
                context.popTransform();
            }
        }
    }

    /** Shares geometry across materials and binds the atlas sprite for each finish. */
    private static final class ModelCache {
        private final TextureAtlasSprite sprite;
        private final AtomicReferenceArray<Variant> variants;
        private final QuadTransform[][] textures = new QuadTransform[REPEAT][REPEAT];

        private ModelCache(TextureAtlasSprite sprite, AtomicReferenceArray<Variant> variants) {
            this.sprite = sprite;
            this.variants = variants;
            float minU = sprite.getU0();
            float minV = sprite.getV0();
            float uScale = (sprite.getU1() - minU) / SHEET_COLUMNS;
            float vScale = (sprite.getV1() - minV) / REPEAT;
            for (int column = 0; column < REPEAT; column++) {
                for (int row = 0; row < REPEAT; row++) {
                    float uOffset = column;
                    float vOffset = row;
                    textures[column][row] = quad -> {
                        for (int vertex = 0; vertex < 4; vertex++) {
                            quad.uv(vertex, minU + (uOffset + quad.u(vertex)) * uScale,
                                    minV + (vOffset + quad.v(vertex)) * vScale);
                        }
                        return true;
                    };
                }
            }
        }

        private Variant variant(int slice, boolean base) {
            int index = variantIndex(slice, base);
            Variant variant = variants.get(index);
            if (variant == null) {
                var created = new Variant(EntasisGeometry.build(slice, base));
                variant = variants.compareAndExchange(index, null, created);
                if (variant == null) variant = created;
            }
            return variant;
        }

        private static int variantIndex(int slice, boolean base) {
            return slice * 2 + (base ? 1 : 0);
        }

        private void emit(Variant variant, int column, int row, QuadEmitter context) {
            context.pushTransform(textures[column][row]);
            try {
                variant.mesh().outputTo(context);
            } finally {
                context.popTransform();
            }
        }
    }

    private static final class Variant {
        private final List<EntasisGeometry.Face> geometry;
        private volatile Mesh mesh;

        private Variant(List<EntasisGeometry.Face> geometry) {
            this.geometry = geometry;
        }

        private Mesh mesh() {
            Mesh value = mesh;
            return value == null ? prepareMesh() : value;
        }

        private synchronized Mesh prepareMesh() {
            if (mesh != null) return mesh;
            var builder = Renderer.get().mutableMesh();
            QuadEmitter quad = builder.emitter();
            for (var face : geometry) {
                quad.nominalFace(face.direction()).tag(NORMAL_TAG);
                emitVertex(quad, 0, face.a());
                emitVertex(quad, 1, face.b());
                emitVertex(quad, 2, face.c());
                emitVertex(quad, 3, face.d());
                quad.emit();
            }
            mesh = builder.immutableCopy();
            return mesh;
        }

        private static void emitVertex(QuadEmitter quad, int index, EntasisGeometry.Vertex vertex) {
            quad.pos(index, vertex.x(), vertex.y(), vertex.z());
            quad.normal(index, vertex.nx(), vertex.ny(), vertex.nz());
            quad.color(index, WHITE);
            quad.uv(index, vertex.u(), vertex.v());
        }

    }
}
