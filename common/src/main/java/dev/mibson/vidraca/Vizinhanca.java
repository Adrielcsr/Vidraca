package dev.mibson.vidraca;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Quais vizinhos são o mesmo vidro, compactado num long.
 * Bits 0 a 26: cubo 3x3x3 em volta do bloco. Bits 27 a 34 (só painéis): em qual
 * direção o painel de cima/baixo também tem braço.
 */
final class Vizinhanca {
    private static final int BRACOS = 27;

    private Vizinhanca() {
    }

    static int indice(int dx, int dy, int dz) {
        return (dx + 1) + (dy + 1) * 3 + (dz + 1) * 9;
    }

    static boolean tem(long bits, int dx, int dy, int dz) {
        return (bits >>> indice(dx, dy, dz) & 1L) != 0;
    }

    static boolean temBraco(long bits, int dy, Direction braco) {
        return (bits >>> bitBraco(dy, braco) & 1L) != 0;
    }

    private static int bitBraco(int dy, Direction braco) {
        return BRACOS + (dy > 0 ? 4 : 0) + braco.get2DDataValue();
    }

    static long deVidro(BlockGetter mundo, BlockPos pos, Block bloco) {
        long bits = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int eixos = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                    // Uma face só olha vizinhos do próprio plano: as 8 quinas do cubo não importam.
                    if (eixos == 0 || eixos == 3) continue;
                    if (mundo.getBlockState(p.setWithOffset(pos, dx, dy, dz)).is(bloco)) {
                        bits |= 1L << indice(dx, dy, dz);
                    }
                }
            }
        }
        return bits;
    }

    static long dePainel(BlockGetter mundo, BlockPos pos, Block bloco) {
        long bits = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dy = -1; dy <= 1; dy++) {
            if (dy != 0) {
                BlockState vertical = mundo.getBlockState(p.setWithOffset(pos, 0, dy, 0));
                if (vertical.is(bloco)) {
                    bits |= 1L << indice(0, dy, 0);
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        if (vertical.getValue(braco(d))) bits |= 1L << bitBraco(dy, d);
                    }
                }
            }
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockState lado = mundo.getBlockState(p.setWithOffset(pos, d.getStepX(), dy, d.getStepZ()));
                if (lado.is(bloco) && lado.getValue(braco(d.getOpposite()))) {
                    bits |= 1L << indice(d.getStepX(), dy, d.getStepZ());
                }
            }
        }
        return bits;
    }

    static BooleanProperty braco(Direction d) {
        return switch (d) {
            case NORTH -> BlockStateProperties.NORTH;
            case SOUTH -> BlockStateProperties.SOUTH;
            case WEST -> BlockStateProperties.WEST;
            case EAST -> BlockStateProperties.EAST;
            default -> throw new IllegalArgumentException("Painel não tem braço para " + d);
        };
    }
}
