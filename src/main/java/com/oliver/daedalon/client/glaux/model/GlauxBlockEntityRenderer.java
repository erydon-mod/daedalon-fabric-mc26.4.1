package com.oliver.daedalon.client.glaux.model;

import com.oliver.daedalon.client.glaux.GlauxVisuals;
import com.oliver.daedalon.client.model.obj.DecorSurfaceLighting;
import com.oliver.daedalon.glaux.GlauxBlock;
import com.oliver.daedalon.glaux.GlauxBlockEntity;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.rendertype.RenderType;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Optional;

/** Static body is chunk geometry. Only the cached head is emitted each frame. */
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.phys.Vec3;

public final class GlauxBlockEntityRenderer implements BlockEntityRenderer<GlauxBlockEntity, GlauxBlockEntityRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        GlauxHeadMeshes meshes;
        GlauxRig rig;
        DecorSurfaceLighting lighting;
        double distance;
        float facing, yaw, pitch, roll;
    }

    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(GlauxBlockEntity entity, State state, float tickDelta, Vec3 camera,
                                             ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(entity, state, tickDelta, camera, overlay);
        state.meshes = GlauxHeadMeshes.current;
        state.rig = GlauxRig.current;
        state.distance = Vec3.atCenterOf(entity.getBlockPos()).distanceToSqr(camera);
        state.facing = (float)Math.toRadians(GlauxBlock.rotationDegrees(entity.getBlockState().getValue(GlauxBlock.FACING)));
        GlauxVisuals.Pose pose = state.distance < 400 && !GlauxVisuals.reducedMotion() ? GlauxVisuals.pose(state.blockPos) : null;
        double time = entity.getLevel().getGameTime() + tickDelta;
        state.yaw = pose == null ? 0 : pose.yaw(tickDelta);
        state.pitch = pose == null ? 0 : pose.pitch(tickDelta, time);
        state.roll = pose == null ? 0 : pose.roll(time);
        try (var lighting = DecorSurfaceLighting.acquire((net.minecraft.client.multiplayer.ClientLevel) entity.getLevel(), state.blockPos)) {
            var bounds = GlauxBlockEntity.HEAD_RENDER_BOUNDS.inflate(.5);
            int headLight = lighting.uniformLight(bounds);
            state.lighting = headLight < 0 ? lighting.snapshot(bounds) : null;
            if (headLight >= 0) state.lightCoords = DecorSurfaceLighting.withLocalBlockLight(state.lightCoords, headLight);
        }
    }

    @Override public void submit(State state, PoseStack matrices, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.meshes == null || state.rig == null) return;
        collector.submitCustomGeometry(matrices, net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(
                net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS),
                (pose, consumer) -> render(state, pose, consumer));
    }

    private final Matrix4f headPose = new Matrix4f();
    private final Matrix4f partPose = new Matrix4f();
    private final Matrix4f renderMatrix = new Matrix4f();
    private final Vector3f localVertex = new Vector3f();
    private final Vector3f localNormal = new Vector3f();
    private final Matrix3f headNormal=new Matrix3f(),partNormal=new Matrix3f();
    public GlauxBlockEntityRenderer(BlockEntityRendererProvider.Context context) { }
    private void render(State state, PoseStack.Pose matrices, VertexConsumer consumer) {
        var rig = state.rig;
        float facing = state.facing, yaw = state.yaw, pitch = state.pitch, roll = state.roll;
        double distance = state.distance;
        Vector3f pivot=rig.pivot;
        headPose.translation(.5F, 0, .5F).rotateY(facing).translate(pivot).rotateY(yaw).rotateX(pitch).rotateZ(roll);
        headNormal.set(matrices.normal()).rotateY(facing).rotateY(yaw).rotateX(pitch).rotateZ(roll);
        for (GlauxHeadMeshes.Part part : state.meshes.atDistance(distance)) {
                partPose.set(headPose);
                partNormal.set(headNormal);
                int index = part.hingeIndex();
                if (index >= 0 && index < rig.hinges.length && distance < 400) {
                    GlauxRig.Hinge hinge = rig.hinges[index];
                    float angle = rig.featherAngle(index, yaw);
                    Vector3f root = hinge.root();
                    Vector3f axis = hinge.axis();
                    partPose.translate(root).rotate(angle, axis).translate(-root.x, -root.y, -root.z);
                    partNormal.rotate(angle, axis);
                }
                renderMatrix.set(matrices.pose()).mul(partPose);
                emit(consumer, part.vertices(), state.lighting, state.lightCoords, false);
        }
    }
    void emit(VertexConsumer out, float[] data, DecorSurfaceLighting lighting, int nativeLight, boolean triangles) {
        float previousX = Float.NaN, previousY = Float.NaN, previousZ = Float.NaN;
        int light = nativeLight;
        for (int i = 0; i < data.length; i += 8) {
            if (triangles && (i & 31) == 24) continue;
            float x = data[i], y = data[i + 1], z = data[i + 2];
            float nx = data[i + 3], ny = data[i + 4], nz = data[i + 5];
            // In quad mode each OBJ triangle emits its final corner twice. Reuse that light sample.
            if (lighting != null && (x != previousX || y != previousY || z != previousZ)) {
                partPose.transformPosition(x, y, z, localVertex);
                partPose.transformDirection(nx, ny, nz, localNormal);
                light = DecorSurfaceLighting.withLocalBlockLight(nativeLight, lighting.surfaceLightAt(
                        localVertex.x, localVertex.y, localVertex.z, localNormal.x, localNormal.y, localNormal.z));
                previousX = x;
                previousY = y;
                previousZ = z;
            }
            float px = renderMatrix.m00() * x + renderMatrix.m10() * y + renderMatrix.m20() * z + renderMatrix.m30();
            float py = renderMatrix.m01() * x + renderMatrix.m11() * y + renderMatrix.m21() * z + renderMatrix.m31();
            float pz = renderMatrix.m02() * x + renderMatrix.m12() * y + renderMatrix.m22() * z + renderMatrix.m32();
            float a = partNormal.m00() * nx + partNormal.m10() * ny + partNormal.m20() * nz;
            float b = partNormal.m01() * nx + partNormal.m11() * ny + partNormal.m21() * nz;
            float c = partNormal.m02() * nx + partNormal.m12() * ny + partNormal.m22() * nz;
            out.addVertex(px, py, pz).setColor(255, 255, 255, 255)
                    .setUv(data[i + 6], data[i + 7]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light).setNormal(a, b, c);
        }
    }
    @Override public boolean shouldRenderOffScreen(){return true;}
    @Override public int getViewDistance(){return 512;}
}
