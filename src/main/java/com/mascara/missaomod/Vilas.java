package com.mascara.missaomod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.util.*;

/** Uma vila por região de 768 blocos, construída quando alguém chega perto. */
public class Vilas {
    static final int REGIAO = 768;

    static class Feitas extends SavedData {
        final Set<Long> regioes = new HashSet<>();
        static Feitas ler(CompoundTag t) {
            Feitas f = new Feitas();
            for (long l : t.getLongArray("r")) f.regioes.add(l);
            return f;
        }
        @Override public CompoundTag save(CompoundTag t) {
            t.putLongArray("r", regioes.stream().mapToLong(Long::longValue).toArray());
            return t;
        }
    }

    static BlockPos centro(ServerLevel m, int rx, int rz) {
        Random r = new Random(m.getSeed() ^ (rx * 341873128712L + rz * 132897987541L));
        return new BlockPos(rx * REGIAO + 200 + r.nextInt(368), 64, rz * REGIAO + 200 + r.nextInt(368));
    }

    static BlockPos maisProxima(ServerLevel m, BlockPos p) {
        BlockPos melhor = null;
        int rx = Math.floorDiv(p.getX(), REGIAO), rz = Math.floorDiv(p.getZ(), REGIAO);
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            BlockPos c = centro(m, rx + i, rz + j);
            if (melhor == null || c.distSqr(p) < melhor.distSqr(p)) melhor = c;
        }
        return melhor;
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 40 != 0
                || p.level().dimension() != Level.OVERWORLD) return;
        ServerLevel m = p.serverLevel();
        BlockPos c = maisProxima(m, p.blockPosition());
        if (Math.abs(p.getX() - c.getX()) > 110 || Math.abs(p.getZ() - c.getZ()) > 110) return;
        Feitas f = m.getDataStorage().computeIfAbsent(Feitas::ler, Feitas::new, "missaomod_vilas");
        long chave = (long) Math.floorDiv(c.getX(), REGIAO) << 32 | (Math.floorDiv(c.getZ(), REGIAO) & 0xFFFFFFFFL);
        if (!f.regioes.add(chave)) return;
        f.setDirty();
        // não constrói por cima de um lugar onde alguém já passou muito tempo (sua base)
        if (m.getChunk(c.getX() >> 4, c.getZ() >> 4).getInhabitedTime() > 24000) return;
        construir(m, c.getX(), c.getZ());
        Missoes.falar(p, "§eVocê encontrou uma vila de aventureiros!");
    }

    private static void por(ServerLevel m, int x, int y, int z, BlockState s) {
        m.setBlock(new BlockPos(x, y, z), s, 18);
    }
    private static void encher(ServerLevel m, int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
        for (int x = x1; x <= x2; x++) for (int y = y1; y <= y2; y++) for (int z = z1; z <= z2; z++)
            por(m, x, y, z, b.defaultBlockState());
    }

    static void construir(ServerLevel m, int cx, int cz) {
        m.getChunk(cx >> 4, cz >> 4);
        int y = Math.max(m.getSeaLevel(), m.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz)) - 1;
        // terreno plano de 57 x 57
        for (int x = cx - 28; x <= cx + 28; x++) for (int z = cz - 28; z <= cz + 28; z++) {
            for (int k = 8; k >= 1; k--) por(m, x, y - k, z, Blocks.DIRT.defaultBlockState());
            boolean rua = Math.abs(x - cx) <= 2 || Math.abs(z - cz) <= 2;
            por(m, x, y, z, (rua ? Blocks.DIRT_PATH : Blocks.GRASS_BLOCK).defaultBlockState());
            for (int k = 1; k <= 18; k++) por(m, x, y + k, z, Blocks.AIR.defaultBlockState());
        }
        // praça e fonte
        encher(m, cx - 6, y, cz - 6, cx + 6, y, cz + 6, Blocks.STONE_BRICKS);
        encher(m, cx - 2, y + 1, cz - 2, cx + 2, y + 1, cz + 2, Blocks.STONE_BRICKS);
        encher(m, cx - 1, y + 1, cz - 1, cx + 1, y + 1, cz + 1, Blocks.WATER);
        encher(m, cx, y + 1, cz, cx, y + 3, cz, Blocks.CHISELED_STONE_BRICKS);
        por(m, cx, y + 4, cz, Blocks.GLOWSTONE.defaultBlockState());

        // 8 casas, portas viradas para a rua do meio
        Block[][] estilos = {{Blocks.OAK_PLANKS, Blocks.OAK_LOG, Blocks.DARK_OAK_PLANKS},
                {Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_LOG, Blocks.BRICKS},
                {Blocks.BIRCH_PLANKS, Blocks.OAK_LOG, Blocks.SPRUCE_PLANKS}};
        int i = 0;
        for (int dx : new int[]{-21, -11, 11, 21}) for (int dz : new int[]{-12, 12})
            casa(m, cx + dx, y, cz + dz, dz < 0 ? 1 : -1, estilos[i++ % 3]);

        // barracas dos vendedores (comida, armas, roupas) e mestre de missões
        barraca(m, cx - 9, y, cz - 4, Blocks.RED_WOOL, 3);
        barraca(m, cx + 9, y, cz - 4, Blocks.BLUE_WOOL, 4);
        barraca(m, cx - 9, y, cz + 4, Blocks.PURPLE_WOOL, 5);
        barraca(m, cx + 9, y, cz + 4, Blocks.YELLOW_WOOL, 6);

        // salão de uma guilda ao norte
        int guilda = Math.floorMod(cx / REGIAO + cz / REGIAO, 3);
        casa(m, cx - 9, y, cz - 23, 1, estilos[1]);
        for (int k = 0; k < 4; k++) npc(m, guilda, k == 0, cx - 9 + (k == 0 ? 0 : (k - 2) * 2), y + 1, cz - 18);

        // estábulo ao sul com cavalos
        for (int x = cx + 5; x <= cx + 19; x++) for (int z = cz + 19; z <= cz + 27; z++)
            if (x == cx + 5 || x == cx + 19 || z == cz + 19 || z == cz + 27)
                por(m, x, y + 1, z, Blocks.OAK_FENCE.defaultBlockState()
                        .setValue(FenceBlock.NORTH, x == cx + 5 || x == cx + 19).setValue(FenceBlock.SOUTH, x == cx + 5 || x == cx + 19)
                        .setValue(FenceBlock.EAST, (z == cz + 19 || z == cz + 27) && x < cx + 19)
                        .setValue(FenceBlock.WEST, (z == cz + 19 || z == cz + 27) && x > cx + 5));
        por(m, cx + 12, y + 1, cz + 19, Blocks.OAK_FENCE_GATE.defaultBlockState());
        for (int k = 0; k < 3; k++) {
            Horse h = EntityType.HORSE.create(m);
            if (h == null) continue;
            h.moveTo(cx + 8 + k * 4, y + 1, cz + 23, 0, 0);
            h.setPersistenceRequired();
            m.addFreshEntity(h);
        }
        // postes de luz
        for (int dx : new int[]{-26, -16, 16, 26}) for (int dz : new int[]{-3, 3}) {
            encher(m, cx + dx, y + 1, cz + dz, cx + dx, y + 3, cz + dz, Blocks.COBBLESTONE_WALL);
            por(m, cx + dx, y + 4, cz + dz, Blocks.SEA_LANTERN.defaultBlockState());
        }
    }

    /** Casa 7x7 com porta no lado "frente" (+1 = sul, -1 = norte). */
    private static void casa(ServerLevel m, int cx, int y, int cz, int frente, Block[] e) {
        encher(m, cx - 3, y, cz - 3, cx + 3, y, cz + 3, Blocks.COBBLESTONE);
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int h = 1; h <= 4; h++) {
            boolean bx = Math.abs(x) == 3, bz = Math.abs(z) == 3;
            if (!bx && !bz) continue;
            boolean janela = h == 2 && (bx && Math.abs(z) <= 1 || bz && Math.abs(x) == 2);
            Block b = bx && bz ? e[1] : janela ? Blocks.GLASS : h == 1 ? Blocks.COBBLESTONE : e[0];
            por(m, cx + x, y + h, cz + z, b.defaultBlockState());
        }
        for (int n = 0; n <= 4; n++) encher(m, cx - 4 + n, y + 5 + n, cz - 4 + n, cx + 4 - n, y + 5 + n, cz + 4 - n, e[2]);
        BlockState porta = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, frente > 0 ? Direction.NORTH : Direction.SOUTH);
        por(m, cx, y + 1, cz + 3 * frente, porta);
        por(m, cx, y + 2, cz + 3 * frente, porta.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        por(m, cx - 2, y + 1, cz - 2, Blocks.CRAFTING_TABLE.defaultBlockState());
        por(m, cx + 2, y + 1, cz - 2, Blocks.BARREL.defaultBlockState());
        por(m, cx, y + 4, cz, Blocks.GLOWSTONE.defaultBlockState());
    }

    private static void barraca(ServerLevel m, int x, int y, int z, Block la, int papel) {
        for (int dx : new int[]{-2, 2}) for (int dz : new int[]{-1, 1})
            encher(m, x + dx, y + 1, z + dz, x + dx, y + 3, z + dz, Blocks.OAK_LOG);
        encher(m, x - 2, y + 4, z - 1, x + 2, y + 4, z + 1, la);
        npc(m, papel, false, x, y + 1, z);
    }

    private static void npc(ServerLevel m, int papel, boolean chefe, int x, int y, int z) {
        NpcGuilda n = new NpcGuilda(MissaoMod.NPC.get(), m);
        n.definir(papel, chefe);
        n.moveTo(x + 0.5, y, z + 0.5, 0, 0);
        n.restrictTo(new BlockPos(x, y, z), 5);
        m.addFreshEntity(n);
    }
}
