package dev.mibson.vidraca.fabric;

import dev.mibson.vidraca.ModeloVidro;
import dev.mibson.vidraca.VidracaConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

final class ModeloVidroFabric extends ModeloVidro {
    ModeloVidroFabric(BlockStateModel original, BlockState estado, VidracaConfig config) {
        super(original, estado, config);
    }

    @Override
    public void emitQuads(QuadEmitter saida, BlockAndTintGetter mundo, BlockPos pos, BlockState estado,
                          RandomSource random, Predicate<Direction> faceEscondida) {
        List<BlockStateModelPart> partes = new ArrayList<>();
        conectar(vizinhos(mundo, pos, estado), partes);
        for (BlockStateModelPart parte : partes) parte.emitQuads(saida, faceEscondida);
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter mundo, BlockPos pos, BlockState estado, RandomSource random) {
        return new Chave(this, vizinhos(mundo, pos, estado));
    }
}
