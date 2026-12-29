package com.oliver.daedalon.client.glaux.model;

import com.oliver.daedalon.client.model.obj.DecorSurfaceLighting;
import com.oliver.daedalon.client.model.obj.GlauxObjBridge;
import com.oliver.daedalon.client.model.obj.MonopterosRenderBounds;
import com.oliver.daedalon.glaux.GlauxBlock;
import com.oliver.daedalon.glaux.GlauxShape;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadTransform;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.model.FabricBlockStateModel;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import com.oliver.daedalon.client.model.obj.ObjMeshBakedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;

import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Function;
import java.util.function.Supplier;

public final class GlauxModelLoadingPlugin {
    private static final Identifier DISPLAY=Identifier.fromNamespaceAndPath("daedalon","block/mesh/glaux_display");
    private static final Identifier UPPER_BODY = Identifier.fromNamespaceAndPath("daedalon", "block/glaux/glaux_body_upper");
    private GlauxModelLoadingPlugin() { }
    public static void register() {
        PreparableModelLoadingPlugin.register((shared, executor) -> CompletableFuture.supplyAsync(() -> {
            try {
                return GlauxObjBridge.prepare(shared.resourceManager());
            } catch (Exception exception) {
                throw new CompletionException(exception);
            }
        }, executor), (prepared, context) -> {
            var models = new java.util.concurrent.ConcurrentHashMap<String, ObjMeshBakedModel>();
            context.modifyBlockModelAfterBake().register((original, info) -> {
                if (!(info.state().getBlock() instanceof GlauxBlock)) return original;
                var baker = info.baker();
                var display = baker.getModel(DISPLAY);
                Function<Material,TextureAtlasSprite> getter = material -> baker.materials().get(material, display).sprite();
                GlauxHeadMeshes.current = prepared.heads(getter);
                var upper = models.computeIfAbsent("body_upper", name ->
                        prepared.staticModel(name, display.getTopTransforms(), getter, UPPER_BODY));
                if (info.state().getValue(GlauxBlock.HALF) == DoubleBlockHalf.UPPER) return new Facing(upper, null);
                var lower = models.computeIfAbsent("body_lower", name ->
                        prepared.staticModel(name, display.getTopTransforms(), getter, DISPLAY));
                return new Facing(lower, upper);
            });
            context.modifyItemModelAfterBake().register((original, info) -> {
                if (!info.itemId().equals(com.oliver.daedalon.glaux.GlauxRegistry.ID)) return original;
                var baker = info.bakingContext().blockModelBaker();
                var display = baker.getModel(DISPLAY);
                return prepared.staticModel("item", display.getTopTransforms(),
                        material -> baker.materials().get(material, display).sprite(), DISPLAY).itemModel();
            });
        });
    }
    private static final class Facing extends WrapperBlockStateModel {
        private final ObjMeshBakedModel upper;
        private static final QuadTransform RAISE = quad -> {
            for (int i = 0; i < 4; i++) quad.pos(i, quad.x(i), quad.y(i) + 1, quad.z(i));
            return true;
        };
        private Facing(ObjMeshBakedModel delegate, ObjMeshBakedModel upper) {
            super(delegate);
            this.upper = upper;
        }
        @Override public Object createGeometryKey(BlockAndTintGetter world, BlockPos pos, BlockState state, RandomSource random) { return null; }
        @Override public void emitQuads(QuadEmitter context, BlockAndTintGetter world, BlockPos pos, BlockState state,
                                        RandomSource random, java.util.function.Predicate<Direction> cullTest) {
            BlockPos upperPos = upper != null && world != null ? pos.above() : null;
            BlockState upperState = state.getValue(GlauxBlock.HALF) == DoubleBlockHalf.LOWER
                    ? state.setValue(GlauxBlock.HALF, DoubleBlockHalf.UPPER) : state;
            boolean sharedCell = upperPos != null && world.getBlockState(upperPos) != upperState;
            MonopterosRenderBounds.mark(pos, sharedCell ? GlauxShape.bounds(state.getValue(GlauxBlock.FACING))
                    : state.getShape(world, pos).bounds());
            emitBody((ObjMeshBakedModel) wrapped, world, state, pos, random, context);
            if (sharedCell) {
                context.pushTransform(RAISE);
                try {
                    emitBody(upper, world, upperState, upperPos, random, context);
                } finally {
                    context.popTransform();
                }
            }
        }
        private void emitBody(ObjMeshBakedModel delegate, BlockAndTintGetter world, BlockState state, BlockPos pos, RandomSource random,
                              QuadEmitter context) {
            DecorSurfaceLighting.emit(world, pos, context, () -> {
                context.pushTransform(Turn.CACHE[state.getValue(GlauxBlock.FACING).get2DDataValue()]);
                try {
                    delegate.emitQuads(context, world, pos, state, random, direction -> false);
                } finally {
                    context.popTransform();
                }
            });
        }
    }
    private static final class Turn implements QuadTransform {
        private static final Turn[] CACHE=new Turn[4];
        static{for(Direction d:Direction.Plane.HORIZONTAL)CACHE[d.get2DDataValue()]=new Turn(GlauxBlock.rotationDegrees(d));}
        private final float c,s;
        private Turn(float degrees){double a=Math.toRadians(degrees);c=(float)Math.rint(Math.cos(a));s=(float)Math.rint(Math.sin(a));}
        @Override public boolean transform(MutableQuadView q){for(int v=0;v<4;v++){float x=q.x(v)-.5F,z=q.z(v)-.5F;q.pos(v,.5F+c*x+s*z,q.y(v),.5F+c*z-s*x);if(q.hasNormal(v)){float nx=q.normalX(v),nz=q.normalZ(v);q.normal(v,c*nx+s*nz,q.normalY(v),c*nz-s*nx);}}q.cullFace(null);Direction f=q.nominalFace();if(f!=null)q.nominalFace(Direction.getApproximateNearest(c*f.getStepX()+s*f.getStepZ(),f.getStepY(),c*f.getStepZ()-s*f.getStepX()));return true;}
    }
}
