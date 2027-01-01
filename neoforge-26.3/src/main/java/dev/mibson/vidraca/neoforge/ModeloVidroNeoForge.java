package dev.mibson.vidraca.neoforge;

import dev.mibson.vidraca.ModeloVidro;
import dev.mibson.vidraca.VidracaConfig;
import java.util.List;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

final class ModeloVidroNeoForge extends ModeloVidro {
    ModeloVidroNeoForge(BlockStateModel original, BlockState estado, VidracaConfig config) {
        super(original, estado, config);
    }

    @Override
    public void collectParts(BlockAndTintGetter mundo, BlockPos pos, BlockState estado, RandomSource random,
                             List<BlockStateModelPart> saida) {
        conectar(vizinhos(mundo, pos, estado), saida);
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter mundo, BlockPos pos, BlockState estado, RandomSource random) {
        return new Chave(this, vizinhos(mundo, pos, estado));
    }
}
