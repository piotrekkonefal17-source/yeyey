package com.hollow.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

// A small 3D island built from real game blocks, seen by a slowly turning camera.
public class MenuWorld {
    private record Placed(int x, int y, int z, BlockState state) {}
    private static final int LENGTH = 128;
    private static List<Placed> overworld, nether;

    private static int height(int x) {          // repeats every LENGTH blocks, so the scroll loops
        double a = x * Math.PI * 2 / LENGTH;
        return (int) Math.round(Math.sin(a * 3) * 2 + Math.sin(a * 7) * 1.5);
    }

    private static List<Placed> build(boolean hell) {
        List<Placed> list = new ArrayList<>();
        Random random = new Random(7);
        for (int x = 0; x < LENGTH; x++) {
            int top = height(x);
            for (int z = 0; z < 4; z++) {
                int bottom = z == 0 ? -13 : Math.min(height((x + 1) % LENGTH), height((x + LENGTH - 1) % LENGTH)) - 1;
                for (int y = Math.min(bottom, top); y <= top; y++) {
                    Block block = hell ? (random.nextInt(14) == 0 ? Blocks.MAGMA_BLOCK : Blocks.NETHERRACK)
                        : y == top ? Blocks.GRASS_BLOCK : y > top - 3 ? Blocks.DIRT : Blocks.STONE;
                    list.add(new Placed(x, y, -z, block.defaultBlockState()));
                }
            }
            if (x % 13 == 5) tree(list, x, top + 1, -2, hell);
            else if (!hell && random.nextInt(6) == 0) {
                Block plant = random.nextBoolean() ? Blocks.POPPY : Blocks.SHORT_GRASS;
                list.add(new Placed(x, top + 1, 0, plant.defaultBlockState()));
            }
        }
        return list;
    }

    private static void tree(List<Placed> list, int x, int y, int z, boolean hell) {
        Block trunk = hell ? Blocks.OBSIDIAN : Blocks.OAK_LOG;
        for (int i = 0; i < 4; i++) list.add(new Placed(x, y + i, z, trunk.defaultBlockState()));
        if (hell) {
            list.add(new Placed(x, y + 4, z, Blocks.GLOWSTONE.defaultBlockState()));
            return;
        }
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -1; dz <= 1; dz++)
                for (int dy = 3; dy <= 5; dy++)
                    if (Math.abs(dx) + Math.abs(dz) + Math.abs(dy - 4) <= 3 && !(dx == 0 && dz == 0 && dy == 3))
                        list.add(new Placed((x + dx + LENGTH) % LENGTH, y + dy, z + dz, Blocks.OAK_LEAVES.defaultBlockState()));
    }

    private static final int MAP = 96;
    private static List<Placed> map;

    private static int ground(int x, int z) {     // repeats, so the flight never ends
        double a = x * Math.PI * 2 / MAP, b = z * Math.PI * 2 / MAP;
        return (int) Math.round(Math.sin(a * 2) * 2.5 + Math.cos(b * 3) * 2 + Math.sin(a * 5 + b * 4) * 1.5);
    }

    private static List<Placed> buildMap() {
        List<Placed> list = new ArrayList<>();
        Random random = new Random(11);
        for (int x = 0; x < MAP; x++) {
            for (int z = 0; z < MAP; z++) {
                int top = ground(x, z);
                if (top < -2) {
                    list.add(new Placed(x, -2, z, Blocks.BLUE_CONCRETE.defaultBlockState()));
                    continue;
                }
                list.add(new Placed(x, top, z, (top == -2 ? Blocks.SAND : Blocks.GRASS_BLOCK).defaultBlockState()));
                if (ground((x + 1) % MAP, z) < top - 1 || ground(x, (z + 1) % MAP) < top - 1) {
                    list.add(new Placed(x, top - 1, z, Blocks.DIRT.defaultBlockState()));
                }
                if (top > -2 && random.nextInt(45) == 0) {
                    list.add(new Placed(x, top + 1, z, Blocks.OAK_LOG.defaultBlockState()));
                    for (int dx = -1; dx <= 1; dx++)
                        for (int dz = -1; dz <= 1; dz++)
                            list.add(new Placed((x + dx + MAP) % MAP, top + 2, (z + dz + MAP) % MAP, Blocks.OAK_LEAVES.defaultBlockState()));
                    list.add(new Placed(x, top + 3, z, Blocks.OAK_LEAVES.defaultBlockState()));
                }
            }
        }
        return list;
    }

    static void render(GuiGraphics g, float time, boolean settings) {
        if (map == null) map = buildMap();
        if (overworld == null) { overworld = build(false); nether = build(true); }
        Minecraft mc = Minecraft.getInstance();
        g.flush();
        RenderSystem.clear(256, Minecraft.ON_OSX);
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f().setPerspective((float) Math.toRadians(70),
            (float) g.guiWidth() / g.guiHeight(), 0.1F, 300F), VertexSorting.DISTANCE_TO_ORIGIN);
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableDepthTest();
        Lighting.setupFor3DItems();

        PoseStack pose = new PoseStack();
        float scroll = (time * (settings ? 0.8F : 2.5F)) % (settings ? LENGTH : MAP);
        if (settings) {
            pose.translate(0, -3, -22);
            pose.mulPose(Axis.XP.rotationDegrees(7));
        } else {                                       // high in the sky, looking down
            pose.translate(0, 0, -34);
            pose.mulPose(Axis.XP.rotationDegrees(38));
            pose.translate(0, -6, 0);
        }

        var buffers = mc.renderBuffers().bufferSource();
        for (Placed block : settings ? nether : map) {
            float x, z = block.z();
            if (settings) {
                x = (block.x() - scroll + LENGTH) % LENGTH;
                if (x > LENGTH / 2F) x -= LENGTH;
                if (Math.abs(x) > 36) continue;
            } else {
                x = block.x() - MAP / 2F;
                z = (block.z() + scroll) % MAP - MAP * 0.7F;
                if (z > 16 || Math.abs(x) > 16 + (16 - z) * 0.8F) continue;
            }
            pose.pushPose();
            pose.translate(x, block.y(), z);
            mc.getBlockRenderer().renderSingleBlock(block.state(), pose, buffers, 0xF000F0, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        buffers.endBatch();

        RenderSystem.restoreProjectionMatrix();
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.clear(256, Minecraft.ON_OSX);
    }
}
