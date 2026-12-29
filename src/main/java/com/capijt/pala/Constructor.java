package com.capijt.pala;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;

/** Construye la arena y la dungeon. */
final class Constructor {
    private static void poner(ServerLevel l, BlockPos p, Block b) { l.setBlock(p, b.defaultBlockState(), 2); }

    static void arena(ServerLevel l, BlockPos c) {
        for (int x = -40; x <= 40; x++) for (int z = -40; z <= 40; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 40) continue;
            Block suelo = d < 4 ? Blocks.GILDED_BLACKSTONE : ((int) d) % 9 == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS
                    : (x * 7 + z * 13) % 6 == 0 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.DEEPSLATE_TILES;
            if (d > 35 && d < 37) suelo = PalaMod.RUNA.get();
            poner(l, c.offset(x, -1, z), suelo);
            for (int y = 0; y < 20; y++) {
                boolean muro = d > 38.5 && y < 12;
                Block b = !muro ? Blocks.AIR : y == 11 || y == 5 ? Blocks.POLISHED_BLACKSTONE : Blocks.DEEPSLATE_BRICKS;
                if (muro && y == 3 && (x + z) % 7 == 0) b = Blocks.SHROOMLIGHT;
                poner(l, c.offset(x, y, z), b);
            }
        }
        for (int i = 0; i < 8; i++) { // pilares de runas
            double a = i * Math.PI / 4 + Math.PI / 8;
            BlockPos p = c.offset((int) Math.round(Math.cos(a) * 24), 0, (int) Math.round(Math.sin(a) * 24));
            for (int y = 0; y < 8; y++) poner(l, p.above(y), y == 7 ? Blocks.SHROOMLIGHT : PalaMod.RUNA.get());
        }
        for (int x = -1; x <= 1; x++) for (int z = 30; z <= 32; z++) // punto de reaparición
            poner(l, c.offset(x, -1, z), x == 0 && z == 31 ? Blocks.LODESTONE : Blocks.CRYING_OBSIDIAN);
        PalaBoss jefe = PalaMod.PALA.get().create(l);
        if (jefe != null) {
            jefe.moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0, 0);
            l.addFreshEntity(jefe);
        }
    }

    // Temas: {muro, detalle, suelo, suelo2, columna, luz}
    private static final Block[][] TEMAS = {
            {Blocks.MUD_BRICKS, Blocks.ROOTED_DIRT, Blocks.PACKED_MUD, Blocks.ROOTED_DIRT, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SHROOMLIGHT},
            {Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.POLISHED_BASALT, Blocks.VERDANT_FROGLIGHT},
            {Blocks.CALCITE, Blocks.AMETHYST_BLOCK, Blocks.SMOOTH_BASALT, Blocks.CALCITE, Blocks.QUARTZ_BRICKS, Blocks.PEARLESCENT_FROGLIGHT},
            {Blocks.DEEPSLATE_BRICKS, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_LOG, Blocks.OCHRE_FROGLIGHT},
            {Blocks.TUFF_BRICKS, Blocks.WAXED_OXIDIZED_COPPER, Blocks.POLISHED_TUFF, Blocks.WAXED_CUT_COPPER, Blocks.CHISELED_TUFF_BRICKS, Blocks.SEA_LANTERN},
            {Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.GILDED_BLACKSTONE, Blocks.DEEPSLATE_TILES, Blocks.BLACKSTONE, Blocks.POLISHED_BASALT, Blocks.SHROOMLIGHT}};

    static void dungeon(ServerLevel l, BlockPos inicio) {
        arena(l, inicio.offset(0, 0, 273));
        for (int n = 0; n < 6; n++) {
            BlockPos c = inicio.offset(0, 0, 22 + 38 * n);
            sala(l, c, TEMAS[n], n);
            pasillo(l, inicio.offset(0, 0, n == 0 ? 0 : 38 * n), TEMAS[n]);
            Sala sala = PalaMod.SALA.get().create(l);
            if (sala != null) {
                sala.numero = n;
                sala.moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0, 0);
                l.addFreshEntity(sala);
            }
        }
        pasillo(l, inicio.offset(0, 0, 228), TEMAS[5]);
        for (int z = 233; z <= 235; z++) for (int x = -2; x <= 2; x++) for (int y = 0; y <= 4; y++)
            poner(l, inicio.offset(x, y, z), Blocks.AIR);
    }

    // Pasillo de 7 bloques con arcos y faroles
    private static void pasillo(ServerLevel l, BlockPos p, Block[] t) {
        for (int z = 0; z <= 6; z++) for (int x = -4; x <= 4; x++) for (int y = -1; y <= 7; y++) {
            boolean borde = Math.abs(x) == 4 || y == -1 || y == 7;
            boolean arco = z % 3 == 0 && !borde && (Math.abs(x) == 3 || y == 6 || y == 5 && Math.abs(x) == 2);
            Block b = arco ? t[4] : !borde ? Blocks.AIR : y == -1 ? (x == 0 ? t[1] : t[2]) : t[0];
            poner(l, p.offset(x, y, z), b);
        }
        farol(l, p.offset(0, 6, 1), 1);
        farol(l, p.offset(0, 6, 5), 1);
    }

    private static void sala(ServerLevel l, BlockPos c, Block[] t, int n) {
        for (int x = -15; x <= 15; x++) for (int z = -15; z <= 15; z++) for (int y = -1; y <= 15; y++) {
            int ax = Math.abs(x), az = Math.abs(z), m = Math.max(ax, az);
            int techo = m > 12 ? 11 : m > 8 ? 13 : 15; // techo escalonado
            Block b = Blocks.AIR;
            if (y == -1) b = m == 6 || m == 12 || x == 0 ? t[1] : (x / 2 + z / 2) % 2 == 0 ? t[2] : t[3];
            else if (m == 15 || y >= techo) {
                b = y == 4 || y == 10 ? t[1] : t[0];
                if (y >= techo && (x % 5 == 0 && z % 5 == 0)) b = t[5];
                if (m == 15 && (x + z) % 5 == 0 && y < 10) b = t[4]; // contrafuertes
                if (m == 15 && y == 7 && (x + z) % 5 == 2) b = t[5];
            } else if (m == 14 && (x + z) % 5 == 0) b = y == 0 || y == 9 ? t[1] : t[4];
            if (az == 15 && ax <= 2 && y >= 0 && y <= 4) b = Blocks.AIR;
            poner(l, c.offset(x, y, z), b);
        }
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) for (int y = 0; y < 13; y++)
                poner(l, c.offset(sx * (8 + x), y, sz * (8 + z)), y == 4 || y == 9 ? t[5] : t[4]);
            for (int x = -1; x < 3; x++) for (int z = -1; z < 3; z++) { // base y capitel
                if (x >= 0 && x < 2 && z >= 0 && z < 2) continue;
                poner(l, c.offset(sx * (8 + x), 0, sz * (8 + z)), t[1]);
                poner(l, c.offset(sx * (8 + x), 12, sz * (8 + z)), t[1]);
            }
            farol(l, c.offset(sx * 4, 14, sz * 4), 4);
            decorar(l, c.offset(sx * 12, 0, sz * 12), n);
        }
        farol(l, c.offset(0, 14, 0), 5);
    }

    private static void farol(ServerLevel l, BlockPos arriba, int largo) {
        for (int i = 0; i < largo - 1; i++) poner(l, arriba.below(i), Blocks.CHAIN);
        l.setBlock(arriba.below(largo - 1), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), 2);
    }

    // Un rincón temático por sala
    private static void decorar(ServerLevel l, BlockPos p, int n) {
        Block grande = new Block[]{Blocks.ROOTED_DIRT, Blocks.BONE_BLOCK, Blocks.AMETHYST_BLOCK,
                Blocks.BARREL, Blocks.WAXED_OXIDIZED_COPPER, Blocks.RAW_GOLD_BLOCK}[n];
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            int alto = x == 0 && z == 0 ? 3 : (x + z) % 2 == 0 ? 1 : 2;
            for (int y = 0; y < alto; y++) poner(l, p.offset(x, y, z), grande);
            if (n == 2) poner(l, p.offset(x, alto, z), Blocks.AMETHYST_CLUSTER);
        }
        poner(l, p.above(3), n == 2 ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.LANTERN);
        for (int y = 8; y < 11; y++) poner(l, p.offset(p.getX() % 2 == 0 ? 1 : -1, y, 0), Blocks.COBWEB);
    }
}
