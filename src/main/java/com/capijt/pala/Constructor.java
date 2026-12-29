package com.capijt.pala;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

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
        PalaBoss jefe = PalaMod.PALA.get().create(l);
        if (jefe != null) {
            jefe.moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0, 0);
            l.addFreshEntity(jefe);
        }
    }

    static void dungeon(ServerLevel l, BlockPos inicio) {
        arena(l, inicio.offset(0, 0, 161));
        for (int n = 0; n < 6; n++) {
            BlockPos c = inicio.offset(0, 0, 11 + 20 * n);
            for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) for (int y = -1; y <= 7; y++) {
                boolean borde = Math.abs(x) == 10 || Math.abs(z) == 10 || y == -1 || y == 7;
                Block b = !borde ? Blocks.AIR : y == -1 ? Blocks.DEEPSLATE_TILES : Blocks.DEEPSLATE_BRICKS;
                if (y == 7 && x % 4 == 0 && z % 4 == 0) b = Blocks.SHROOMLIGHT;
                if (Math.abs(z) == 10 && Math.abs(x) <= 1 && y >= 0 && y <= 3) b = Blocks.AIR;
                poner(l, c.offset(x, y, z), b);
            }
            for (int x = -6; x <= 6; x += 12) for (int z = -6; z <= 6; z += 12)
                for (int y = 0; y < 7; y++) poner(l, c.offset(x, y, z), Blocks.POLISHED_BLACKSTONE_BRICKS);
            Sala sala = PalaMod.SALA.get().create(l);
            if (sala != null) {
                sala.numero = n;
                sala.moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0, 0);
                l.addFreshEntity(sala);
            }
        }
        for (int z = 122; z <= 123; z++) for (int x = -1; x <= 1; x++) for (int y = 0; y <= 3; y++)
            poner(l, inicio.offset(x, y, z), Blocks.AIR);
    }
}
