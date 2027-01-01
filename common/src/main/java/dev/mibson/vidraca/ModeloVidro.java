package dev.mibson.vidraca;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Modelo de um estado de vidro. Guarda as faces já preparadas e, para cada bloco
 * no mundo, entrega só os quads certos para aquela combinação de vizinhos.
 * Cada loader herda daqui e liga {@link #conectar} ao seu próprio gancho.
 */
public abstract class ModeloVidro implements BlockStateModel {
    private final BlockStateModel original;
    private final boolean removerBrilhos;
    private final boolean painel;
    private final List<Parte> partes = new ArrayList<>();

    protected ModeloVidro(BlockStateModel original, BlockState estado, VidracaConfig config) {
        this.original = original;
        this.removerBrilhos = config.removerBrilhos();
        this.painel = Vidraca.ehPainel(estado.getBlock());
        List<BlockStateModelPart> base = new ArrayList<>();
        original.collectParts(RandomSource.create(42L), base);
        for (BlockStateModelPart parte : base) partes.add(new Parte(parte, painel));
    }

    /** Vizinhos relevantes para este bloco. Mesmo valor = mesma geometria. */
    protected final long vizinhos(BlockAndTintGetter mundo, BlockPos pos, BlockState estado) {
        Block bloco = estado.getBlock();
        return painel ? Vizinhanca.dePainel(mundo, pos, bloco) : Vizinhanca.deVidro(mundo, pos, bloco);
    }

    protected final void conectar(long vizinhos, List<BlockStateModelPart> saida) {
        for (Parte parte : partes) saida.add(new ParteConectada(parte, vizinhos, removerBrilhos));
    }

    public record Chave(ModeloVidro modelo, long vizinhos) {
    }

    /** Sem mundo (item na mão, pistão etc.): desenha o vidro normal. */
    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> saida) {
        original.collectParts(random, saida);
    }

    @Override
    public Material.Baked particleMaterial() {
        return original.particleMaterial();
    }

    @Override
    public int materialFlags() {
        return original.materialFlags();
    }

    /** Um quad original: {@code face} é null quando ele deve passar sem alteração. */
    private record Peca(BakedQuad quad, @Nullable FaceConectada face, @Nullable Direction tampa, @Nullable Direction braco) {
        static Peca de(BakedQuad quad, BlockStateModelPart parte, boolean painel) {
            if (!painel) return new Peca(quad, FaceConectada.criar(quad, false), null, null);
            // As bordas finas do painel usam outra textura e não têm moldura para esconder.
            boolean principal = quad.materialInfo().sprite() == parte.particleMaterial().sprite();
            FaceConectada face = principal && quad.direction().getAxis().isHorizontal() ? FaceConectada.criar(quad, true) : null;
            Direction tampa = quad.direction().getAxis().isVertical() ? quad.direction() : null;
            return new Peca(quad, face, tampa, FaceConectada.bracoDoQuad(quad));
        }

        /** Tampa de cima/baixo encostada em outro painel: fica no meio do vidro, não deve aparecer. */
        boolean escondida(long vizinhos) {
            if (tampa == null) return false;
            int dy = tampa.getStepY();
            return braco == null ? Vizinhanca.tem(vizinhos, 0, dy, 0) : Vizinhanca.temBraco(vizinhos, dy, braco);
        }
    }

    private static final class Parte {
        final BlockStateModelPart base;
        /** Índices 0 a 5: faces com cullface; 6: sem cullface. */
        final List<List<Peca>> porFace = new ArrayList<>(7);

        Parte(BlockStateModelPart base, boolean painel) {
            this.base = base;
            for (int i = 0; i < 7; i++) {
                List<Peca> pecas = new ArrayList<>();
                for (BakedQuad quad : base.getQuads(i == 6 ? null : Direction.from3DDataValue(i))) {
                    pecas.add(Peca.de(quad, base, painel));
                }
                porFace.add(List.copyOf(pecas));
            }
        }
    }

    private record ParteConectada(Parte parte, long vizinhos, boolean removerBrilhos) implements BlockStateModelPart {
        @Override
        public List<BakedQuad> getQuads(@Nullable Direction direcao) {
            List<Peca> pecas = parte.porFace.get(direcao == null ? 6 : direcao.get3DDataValue());
            if (pecas.isEmpty()) return List.of();
            if (pecas.size() == 1) return quads(pecas.getFirst());
            List<BakedQuad> todos = new ArrayList<>();
            for (Peca peca : pecas) todos.addAll(quads(peca));
            return todos;
        }

        private List<BakedQuad> quads(Peca peca) {
            if (peca.escondida(vizinhos)) return List.of();
            return peca.face() == null ? List.of(peca.quad()) : peca.face().quads(vizinhos, removerBrilhos);
        }

        @Override
        public boolean useAmbientOcclusion() {
            return parte.base.useAmbientOcclusion();
        }

        @Override
        public Material.Baked particleMaterial() {
            return parte.base.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return parte.base.materialFlags();
        }
    }
}
